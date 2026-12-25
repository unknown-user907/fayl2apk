package com.example.apk

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.Signature
import java.util.LinkedHashMap
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Writes a 4-byte zipaligned APK containing BOTH:
 *  - v1 JAR signature (META-INF/MANIFEST.MF, CERT.SF, CERT.RSA) for Android 7.0+ compatibility
 *  - v2 APK Signature Scheme block (ID 0x7109871a) required by Android 11+ (targetSdk >= 30)
 */
object ApkV2Signer {
    private const val CHUNK_SIZE = 1024 * 1024 // 1 MB per APK v2 spec
    private const val SIG_BLOCK_PAIR_ID_V2 = 0x7109871A
    private const val SIG_ALG_RSA_PKCS1_V1_5_SHA256 = 0x0103
    private val APK_SIG_BLOCK_MAGIC = "APK Sig Block 42".toByteArray(Charsets.US_ASCII)

    private const val LFH_SIG = 0x04034B50
    private const val CDH_SIG = 0x02014B50
    private const val EOCD_SIG = 0x06054B50

    data class ZipEntryData(
        val name: String,
        val bytes: ByteArray,
        val storeUncompressed: Boolean = false,
    )

    fun writeSignedApk(
        entries: List<ZipEntryData>,
        identity: DerSigner.SigningIdentity,
        outputFile: File,
    ) {
        // Build v1 JAR signature entries over all non-META-INF entries
        val contentMap = LinkedHashMap<String, ByteArray>()
        for (e in entries) {
            if (!e.name.startsWith("META-INF/")) {
                contentMap[e.name] = e.bytes
            }
        }
        val (manifestMf, certSf, certRsa) = buildV1SignatureFiles(contentMap, identity)

        val allEntries = ArrayList<ZipEntryData>(entries.size + 3)
        allEntries.addAll(entries.filter { !it.name.startsWith("META-INF/") })
        allEntries.add(ZipEntryData("META-INF/MANIFEST.MF", manifestMf, storeUncompressed = false))
        allEntries.add(ZipEntryData("META-INF/CERT.SF", certSf, storeUncompressed = false))
        allEntries.add(ZipEntryData("META-INF/CERT.RSA", certRsa, storeUncompressed = false))

        // 1. Write ZIP Local File Headers + data (with 4-byte alignment on STORED entries)
        val contentsOut = ByteArrayOutputStream()
        val cdOut = ByteArrayOutputStream()

        for (entry in allEntries) {
            val nameBytes = entry.name.toByteArray(Charsets.UTF_8)
            val crc = CRC32().apply { update(entry.bytes) }.value.toInt()
            val uncompressedSize = entry.bytes.size

            val method: Int
            val compressedBytes: ByteArray
            if (entry.storeUncompressed) {
                method = 0 // STORED
                compressedBytes = entry.bytes
            } else {
                method = 8 // DEFLATED
                compressedBytes = deflateRaw(entry.bytes)
            }
            val compressedSize = compressedBytes.size
            val localHeaderOffset = contentsOut.size()

            // Align uncompressed entries (resources.arsc, mipmap PNGs) to 4-byte boundary
            val extraBytes = if (entry.storeUncompressed) {
                val dataOffset = localHeaderOffset + 30 + nameBytes.size
                val rem = dataOffset % 4
                if (rem == 0) ByteArray(0) else ByteArray(4 - rem)
            } else {
                ByteArray(0)
            }

            // Local File Header (30 bytes + name + extra)
            val lfh = ByteBuffer.allocate(30 + nameBytes.size + extraBytes.size)
                .order(ByteOrder.LITTLE_ENDIAN)
            lfh.putInt(LFH_SIG)
            lfh.putShort(20.toShort()) // version needed
            lfh.putShort(0x0800.toShort()) // UTF-8 filename flag
            lfh.putShort(method.toShort())
            lfh.putShort(0.toShort()) // mod time
            lfh.putShort(0.toShort()) // mod date
            lfh.putInt(crc)
            lfh.putInt(compressedSize)
            lfh.putInt(uncompressedSize)
            lfh.putShort(nameBytes.size.toShort())
            lfh.putShort(extraBytes.size.toShort())
            lfh.put(nameBytes)
            lfh.put(extraBytes)

            contentsOut.write(lfh.array())
            contentsOut.write(compressedBytes)

            // Central Directory Header (46 bytes + name)
            val cdh = ByteBuffer.allocate(46 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            cdh.putInt(CDH_SIG)
            cdh.putShort(20.toShort()) // version made by
            cdh.putShort(20.toShort()) // version needed
            cdh.putShort(0x0800.toShort()) // UTF-8 flag
            cdh.putShort(method.toShort())
            cdh.putShort(0.toShort())
            cdh.putShort(0.toShort())
            cdh.putInt(crc)
            cdh.putInt(compressedSize)
            cdh.putInt(uncompressedSize)
            cdh.putShort(nameBytes.size.toShort())
            cdh.putShort(0.toShort()) // extra length
            cdh.putShort(0.toShort()) // comment length
            cdh.putShort(0.toShort()) // disk start
            cdh.putShort(0.toShort()) // internal attrs
            cdh.putInt(0) // external attrs
            cdh.putInt(localHeaderOffset)
            cdh.put(nameBytes)
            cdOut.write(cdh.array())
        }

        val section1Contents = contentsOut.toByteArray()
        val section3CentralDir = cdOut.toByteArray()

        // 2. Build unsigned EOCD with CD offset pointing to section1Contents.size (for digest calc)
        val eocdForDigest = buildEocd(
            entryCount = allEntries.size,
            cdSize = section3CentralDir.size,
            cdOffset = section1Contents.size,
        )

        // 3. Compute APK Signature Scheme v2 SHA-256 content digest across sections 1, 3, and 4
        val contentDigest = computeV2ContentDigest(section1Contents, section3CentralDir, eocdForDigest)

        // 4. Construct v2 Signer block & APK Signing Block
        val apkSigningBlock = buildApkSigningBlockV2(contentDigest, identity)

        // 5. Final EOCD with CD offset shifted by apkSigningBlock.size
        val finalEocd = buildEocd(
            entryCount = allEntries.size,
            cdSize = section3CentralDir.size,
            cdOffset = section1Contents.size + apkSigningBlock.size,
        )

        // 6. Write final signed APK atomically
        outputFile.parentFile?.mkdirs()
        outputFile.outputStream().buffered().use { out ->
            out.write(section1Contents)
            out.write(apkSigningBlock)
            out.write(section3CentralDir)
            out.write(finalEocd)
        }
    }

    private fun buildEocd(entryCount: Int, cdSize: Int, cdOffset: Int): ByteArray {
        val eocd = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
        eocd.putInt(EOCD_SIG)
        eocd.putShort(0.toShort()) // disk number
        eocd.putShort(0.toShort()) // disk with CD
        eocd.putShort(entryCount.toShort())
        eocd.putShort(entryCount.toShort())
        eocd.putInt(cdSize)
        eocd.putInt(cdOffset)
        eocd.putShort(0.toShort()) // comment length
        return eocd.array()
    }

    private fun computeV2ContentDigest(
        section1: ByteArray,
        section3: ByteArray,
        section4Eocd: ByteArray,
    ): ByteArray {
        val chunkDigests = ArrayList<ByteArray>()
        val sha256 = MessageDigest.getInstance("SHA-256")
        val prefix = ByteBuffer.allocate(5).order(ByteOrder.LITTLE_ENDIAN)

        for (section in arrayOf(section1, section3, section4Eocd)) {
            var offset = 0
            while (offset < section.size) {
                val len = minOf(CHUNK_SIZE, section.size - offset)
                sha256.reset()
                prefix.clear()
                prefix.put(0xA5.toByte())
                prefix.putInt(len)
                sha256.update(prefix.array())
                sha256.update(section, offset, len)
                chunkDigests.add(sha256.digest())
                offset += len
            }
        }

        sha256.reset()
        prefix.clear()
        prefix.put(0x5A.toByte())
        prefix.putInt(chunkDigests.size)
        sha256.update(prefix.array())
        for (cd in chunkDigests) {
            sha256.update(cd)
        }
        return sha256.digest()
    }

    private fun buildApkSigningBlockV2(
        contentDigest: ByteArray,
        identity: DerSigner.SigningIdentity,
    ): ByteArray {
        // digest entry = (uint32 algId, length-prefixed digest bytes)
        val digestEntry = lenPrefixed(
            concat(u32(SIG_ALG_RSA_PKCS1_V1_5_SHA256), lenPrefixed(contentDigest)),
        )
        val digestsSeq = lenPrefixed(digestEntry)
        val certsSeq = lenPrefixed(lenPrefixed(identity.certificateDer))
        val additionalAttrs = lenPrefixed(ByteArray(0))

        val signedData = concat(digestsSeq, certsSeq, additionalAttrs)

        // Sign signedData with RSASSA-PKCS1-v1_5 SHA-256
        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(identity.privateKey)
        signer.update(signedData)
        val rawSignature = signer.sign()

        val sigEntry = lenPrefixed(
            concat(u32(SIG_ALG_RSA_PKCS1_V1_5_SHA256), lenPrefixed(rawSignature)),
        )
        val signaturesSeq = lenPrefixed(sigEntry)
        val pubKeySpki = lenPrefixed(identity.publicKey.encoded)

        val signerBlock = concat(
            lenPrefixed(signedData),
            signaturesSeq,
            pubKeySpki,
        )
        val v2Value = lenPrefixed(lenPrefixed(signerBlock))

        // Pair: uint64 (4 + value.size) | uint32 ID | value bytes
        val pairSize = (4 + v2Value.size).toLong()
        val pairBytes = concat(
            u64(pairSize),
            u32(SIG_BLOCK_PAIR_ID_V2),
            v2Value,
        )

        // APK Signing Block = uint64 sizeOfBlock | pairs | uint64 sizeOfBlock | 16-byte magic
        // sizeOfBlock = pairs.size + 8 (second sizeOfBlock) + 16 (magic)
        val sizeOfBlock = (pairBytes.size + 8 + 16).toLong()
        return concat(
            u64(sizeOfBlock),
            pairBytes,
            u64(sizeOfBlock),
            APK_SIG_BLOCK_MAGIC,
        )
    }

    private fun buildV1SignatureFiles(
        entries: Map<String, ByteArray>,
        identity: DerSigner.SigningIdentity,
    ): Triple<ByteArray, ByteArray, ByteArray> {
        val sha256 = MessageDigest.getInstance("SHA-256")

        val manifestSb = StringBuilder()
        manifestSb.append("Manifest-Version: 1.0\r\n")
        manifestSb.append("Created-By: Fayl2APK Studio\r\n\r\n")

        val sectionMap = LinkedHashMap<String, String>()
        for ((name, bytes) in entries) {
            val digestB64 = encodeBase64(sha256.digest(bytes))
            val sec = "Name: $name\r\nSHA-256-Digest: $digestB64\r\n\r\n"
            manifestSb.append(sec)
            sectionMap[name] = sec
        }
        val manifestBytes = manifestSb.toString().toByteArray(Charsets.UTF_8)

        val sfSb = StringBuilder()
        sfSb.append("Signature-Version: 1.0\r\n")
        sfSb.append("Created-By: Fayl2APK Studio\r\n")
        sfSb.append("SHA-256-Digest-Manifest: ${encodeBase64(sha256.digest(manifestBytes))}\r\n")
        sfSb.append("X-Android-APK-Signed: 2\r\n\r\n")

        for ((name, sec) in sectionMap) {
            val secDigest = encodeBase64(sha256.digest(sec.toByteArray(Charsets.UTF_8)))
            sfSb.append("Name: $name\r\n")
            sfSb.append("SHA-256-Digest: $secDigest\r\n\r\n")
        }
        val certSfBytes = sfSb.toString().toByteArray(Charsets.UTF_8)
        val certRsaBytes = DerSigner.buildPkcs7DetachedSignature(identity, certSfBytes)

        return Triple(manifestBytes, certSfBytes, certRsaBytes)
    }

    private fun encodeBase64(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(alphabet[(triple ushr 18) and 0x3F])
            sb.append(alphabet[(triple ushr 12) and 0x3F])
            sb.append(if (i + 1 < bytes.size) alphabet[(triple ushr 6) and 0x3F] else '=')
            sb.append(if (i + 2 < bytes.size) alphabet[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun deflateRaw(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true) // nowrap = raw DEFLATE
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size.coerceAtLeast(32))
        val buf = ByteArray(8192)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            if (count > 0) out.write(buf, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun lenPrefixed(bytes: ByteArray): ByteArray = concat(u32(bytes.size), bytes)

    private fun u32(v: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()

    private fun u64(v: Long): ByteArray =
        ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(v).array()

    private fun concat(vararg arrays: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        for (a in arrays) out.write(a)
        return out.toByteArray()
    }
}
