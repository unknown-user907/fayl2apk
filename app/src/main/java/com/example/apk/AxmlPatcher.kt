package com.example.apk

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Binary AndroidManifest.xml (AXML) patcher tailored for the bundled shell_template.apk.
 * Rebuilds the UTF-16LE string pool safely so arbitrary lengths work for app label,
 * package name, and version name, patches versionCode and screenOrientation directly,
 * and dynamically strips disabled <uses-permission> tags from the compiled XML tree.
 */
object AxmlPatcher {
    private const val CHUNK_AXML_FILE = 0x0003
    private const val CHUNK_STRING_POOL = 0x0001
    private const val CHUNK_START_ELEMENT = 0x0102
    private const val CHUNK_END_ELEMENT = 0x0103
    private const val FLAG_UTF8 = 1 shl 8

    private const val PLACEHOLDER_PACKAGE = "com.packify.shell.template"
    private const val PLACEHOLDER_LABEL = "Fayl2APK Template"
    private const val PLACEHOLDER_VERSION_NAME = "1.0.0"

    fun patch(
        rawAxml: ByteArray,
        newPackageName: String,
        newAppLabel: String,
        newVersionName: String,
        newVersionCode: Int,
        screenOrientation: Int,
        enabledPermissions: Set<String> = setOf("android.permission.INTERNET"),
    ): ByteArray {
        val buf = ByteBuffer.wrap(rawAxml).order(ByteOrder.LITTLE_ENDIAN)
        val fileType = buf.short.toInt() and 0xFFFF
        val fileHeaderSize = buf.short.toInt() and 0xFFFF
        require(fileType == CHUNK_AXML_FILE) { "Invalid AXML header: 0x${fileType.toString(16)}" }

        val spOffset = fileHeaderSize
        val spType = buf.getShort(spOffset).toInt() and 0xFFFF
        val spHeaderSize = buf.getShort(spOffset + 2).toInt() and 0xFFFF
        val spChunkSize = buf.getInt(spOffset + 4)
        require(spType == CHUNK_STRING_POOL) { "Expected StringPool chunk at $spOffset" }

        val stringCount = buf.getInt(spOffset + 8)
        val styleCount = buf.getInt(spOffset + 12)
        val flags = buf.getInt(spOffset + 16)
        val stringsStart = buf.getInt(spOffset + 20)
        val isUtf8 = (flags and FLAG_UTF8) != 0
        require(!isUtf8 && styleCount == 0) { "Template StringPool must be unstyled UTF-16LE" }

        val strings = ArrayList<String>(stringCount)
        for (i in 0 until stringCount) {
            val relOff = buf.getInt(spOffset + spHeaderSize + i * 4)
            val pos = spOffset + stringsStart + relOff
            val charLen = buf.getShort(pos).toInt() and 0xFFFF
            val bytes = ByteArray(charLen * 2)
            System.arraycopy(rawAxml, pos + 2, bytes, 0, bytes.size)
            strings.add(String(bytes, Charsets.UTF_16LE))
        }

        val patchedStrings = strings.map { s ->
            when (s) {
                PLACEHOLDER_PACKAGE -> newPackageName
                PLACEHOLDER_LABEL -> newAppLabel
                PLACEHOLDER_VERSION_NAME -> newVersionName
                else -> s
            }
        }

        val manifestNameIdx = patchedStrings.indexOf("manifest")
        val activityNameIdx = patchedStrings.indexOf("activity")
        val usesPermNameIdx = patchedStrings.indexOf("uses-permission")
        val attrNameIdx = patchedStrings.indexOf("name")
        val versionCodeNameIdx = patchedStrings.indexOf("versionCode")
        val screenOrientationNameIdx = patchedStrings.indexOf("screenOrientation")

        val newStringPool = buildUtf16StringPool(patchedStrings, flags)

        // Walk tail chunks: patch manifest/activity ints and drop disabled <uses-permission> blocks
        val tailStart = spOffset + spChunkSize
        val tailOut = ByteArrayOutputStream(rawAxml.size - tailStart)
        var off = tailStart
        var skipNextUsesPermEnd = false

        while (off + 8 <= rawAxml.size) {
            val cType = buf.getShort(off).toInt() and 0xFFFF
            val cSize = buf.getInt(off + 4)
            if (cSize < 8 || off + cSize > rawAxml.size) break

            val chunkBytes = ByteArray(cSize)
            System.arraycopy(rawAxml, off, chunkBytes, 0, cSize)
            val cBuf = ByteBuffer.wrap(chunkBytes).order(ByteOrder.LITTLE_ENDIAN)

            if (cType == CHUNK_START_ELEMENT && cSize >= 36) {
                val elemNameIdx = cBuf.getInt(20)
                val attrStart = cBuf.getShort(24).toInt() and 0xFFFF
                val attrSize = cBuf.getShort(26).toInt() and 0xFFFF
                val attrCount = cBuf.getShort(28).toInt() and 0xFFFF

                // Filter disabled <uses-permission> nodes cleanly
                if (elemNameIdx == usesPermNameIdx) {
                    var permName: String? = null
                    for (i in 0 until attrCount) {
                        val ao = 16 + attrStart + i * attrSize
                        if (ao + 20 > cSize) break
                        val aNameIdx = cBuf.getInt(ao + 4)
                        val aDataIdx = cBuf.getInt(ao + 16)
                        if (aNameIdx == attrNameIdx && aDataIdx in patchedStrings.indices) {
                            permName = patchedStrings[aDataIdx]
                        }
                    }
                    if (permName != null && permName !in enabledPermissions) {
                        skipNextUsesPermEnd = true
                        off += cSize
                        continue
                    }
                }

                // Patch integer attributes
                for (i in 0 until attrCount) {
                    val ao = 16 + attrStart + i * attrSize
                    if (ao + 20 > cSize) break
                    val aNameIdx = cBuf.getInt(ao + 4)
                    if (elemNameIdx == manifestNameIdx && aNameIdx == versionCodeNameIdx) {
                        cBuf.put(ao + 15, 0x10.toByte()) // TYPE_INT_DEC
                        cBuf.putInt(ao + 16, newVersionCode.coerceAtLeast(1))
                    } else if (elemNameIdx == activityNameIdx && aNameIdx == screenOrientationNameIdx) {
                        cBuf.put(ao + 15, 0x10.toByte()) // TYPE_INT_DEC
                        cBuf.putInt(ao + 16, screenOrientation)
                    }
                }
            } else if (cType == CHUNK_END_ELEMENT && cSize >= 24 && skipNextUsesPermEnd) {
                val elemNameIdx = cBuf.getInt(20)
                if (elemNameIdx == usesPermNameIdx) {
                    skipNextUsesPermEnd = false
                    off += cSize
                    continue
                }
            }

            tailOut.write(chunkBytes)
            off += cSize
        }

        val finalTail = tailOut.toByteArray()
        val totalSize = 8 + newStringPool.size + finalTail.size
        val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        out.putShort(CHUNK_AXML_FILE.toShort())
        out.putShort(8.toShort())
        out.putInt(totalSize)
        out.put(newStringPool)
        out.put(finalTail)
        return out.array()
    }

    private fun buildUtf16StringPool(strings: List<String>, flags: Int): ByteArray {
        val offsets = IntArray(strings.size)
        val stringDataOut = ByteArrayOutputStream()
        for ((index, str) in strings.withIndex()) {
            offsets[index] = stringDataOut.size()
            val utf16 = str.toByteArray(Charsets.UTF_16LE)
            val charLen = utf16.size / 2
            val lenBuf = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN)
            lenBuf.putShort(charLen.toShort())
            stringDataOut.write(lenBuf.array())
            stringDataOut.write(utf16)
            stringDataOut.write(0)
            stringDataOut.write(0)
        }
        while (stringDataOut.size() % 4 != 0) {
            stringDataOut.write(0)
        }
        val stringData = stringDataOut.toByteArray()

        val headerSize = 28
        val stringsStart = headerSize + offsets.size * 4
        val chunkSize = stringsStart + stringData.size

        val chunk = ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN)
        chunk.putShort(CHUNK_STRING_POOL.toShort())
        chunk.putShort(headerSize.toShort())
        chunk.putInt(chunkSize)
        chunk.putInt(strings.size)
        chunk.putInt(0)
        chunk.putInt(flags)
        chunk.putInt(stringsStart)
        chunk.putInt(0)
        for (offset in offsets) {
            chunk.putInt(offset)
        }
        chunk.put(stringData)
        return chunk.array()
    }
}
