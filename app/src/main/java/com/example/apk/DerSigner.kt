package com.example.apk

import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure-Kotlin ASN.1 DER encoder + self-signed RSA-2048 X.509 v3 certificate generator
 * and PKCS#7 SignedData builder (for APK v1 JAR signature).
 * Generates a unique local signing key per device — zero hardcoded keys or external libs.
 */
object DerSigner {

    data class SigningIdentity(
        val privateKey: PrivateKey,
        val publicKey: PublicKey,
        val certificateDer: ByteArray,
        val sha256FingerprintShort: String,
    )

    // Well-known OIDs
    private val OID_RSA_ENCRYPTION = oid(1, 2, 840, 113549, 1, 1, 1)
    private val OID_SHA256_WITH_RSA = oid(1, 2, 840, 113549, 1, 1, 11)
    private val OID_SHA256 = oid(2, 16, 840, 1, 101, 3, 4, 2, 1)
    private val OID_PKCS7_DATA = oid(1, 2, 840, 113549, 1, 7, 1)
    private val OID_PKCS7_SIGNED_DATA = oid(1, 2, 840, 113549, 1, 7, 2)
    private val OID_CN = oid(2, 5, 4, 3)
    private val OID_ORG = oid(2, 5, 4, 10)
    private val OID_BASIC_CONSTRAINTS = oid(2, 5, 29, 19)

    private val SERIAL_NUMBER = BigInteger.valueOf(0x4641594C3241504BL) // "FAYL2APK"
    private const val SUBJECT_CN = "Fayl2APK Local Signer"
    private const val SUBJECT_ORG = "Fayl2APK Studio"

    fun loadOrCreateIdentity(storageDir: File): SigningIdentity {
        val privFile = File(storageDir, "apk_signer_key.pk8")
        val pubFile = File(storageDir, "apk_signer_pub.der")
        val certFile = File(storageDir, "apk_signer_cert.der")

        if (privFile.exists() && pubFile.exists() && certFile.exists()) {
            return try {
                val kf = KeyFactory.getInstance("RSA")
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes()))
                val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes()))
                val cert = certFile.readBytes()
                SigningIdentity(priv, pub, cert, fingerprintShort(cert))
            } catch (_: Exception) {
                createAndPersist(privFile, pubFile, certFile)
            }
        }
        return createAndPersist(privFile, pubFile, certFile)
    }

    fun generateEphemeralIdentity(): SigningIdentity {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp = kpg.generateKeyPair()
        val cert = buildSelfSignedX509Cert(kp.private, kp.public)
        return SigningIdentity(kp.private, kp.public, cert, fingerprintShort(cert))
    }

    private fun createAndPersist(privFile: File, pubFile: File, certFile: File): SigningIdentity {
        val id = generateEphemeralIdentity()
        privFile.parentFile?.mkdirs()
        privFile.writeBytes(id.privateKey.encoded)
        pubFile.writeBytes(id.publicKey.encoded)
        certFile.writeBytes(id.certificateDer)
        return id
    }

    private fun fingerprintShort(certDer: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(certDer)
        return digest.take(4).joinToString(":") { "%02X".format(it) }
    }

    private fun buildSelfSignedX509Cert(privateKey: PrivateKey, publicKey: PublicKey): ByteArray {
        val now = System.currentTimeMillis()
        // Valid from 1 day ago to 25 years ahead
        val notBefore = Date(now - 86_400_000L)
        val notAfter = Date(now + 25L * 365L * 86_400_000L)

        val issuerName = buildDistinguishedName(SUBJECT_CN, SUBJECT_ORG)
        val sigAlgId = derSeq(OID_SHA256_WITH_RSA, derNull())
        val validity = derSeq(derUtcOrGenTime(notBefore), derUtcOrGenTime(notAfter))
        val spki = publicKey.encoded // already SubjectPublicKeyInfo DER

        val basicConstraintsExt = derSeq(
            OID_BASIC_CONSTRAINTS,
            derOctetString(derSeq()), // empty BasicConstraints (CA:FALSE) wrapped in OCTET STRING per X.509 v3
        )
        val extensions = derContext(3, derSeq(basicConstraintsExt))

        val tbsCert = derSeq(
            derContext(0, derInteger(BigInteger.valueOf(2))), // v3
            derInteger(SERIAL_NUMBER),
            sigAlgId,
            issuerName,
            validity,
            issuerName,
            spki,
            extensions,
        )

        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(privateKey)
        sig.update(tbsCert)
        val sigBytes = sig.sign()

        return derSeq(
            tbsCert,
            sigAlgId,
            derBitString(sigBytes),
        )
    }

    /**
     * Wraps a detached SHA256withRSA signature over CERT.SF in a minimal DER PKCS#7 SignedData
     * structure for META-INF/CERT.RSA (v1 JAR signing).
     */
    fun buildPkcs7DetachedSignature(
        identity: SigningIdentity,
        certSfBytes: ByteArray,
    ): ByteArray {
        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(identity.privateKey)
        signer.update(certSfBytes)
        val rawSig = signer.sign()

        val issuerName = buildDistinguishedName(SUBJECT_CN, SUBJECT_ORG)
        val issuerAndSerial = derSeq(issuerName, derInteger(SERIAL_NUMBER))

        val digestAlgId = derSeq(OID_SHA256, derNull())
        val sigAlgId = derSeq(OID_RSA_ENCRYPTION, derNull())

        val signerInfo = derSeq(
            derInteger(BigInteger.ONE), // version 1
            issuerAndSerial,
            digestAlgId,
            sigAlgId,
            derOctetString(rawSig),
        )

        val signedData = derSeq(
            derInteger(BigInteger.ONE), // version 1
            derSet(digestAlgId), // digestAlgorithms
            derSeq(OID_PKCS7_DATA), // contentInfo (detached)
            derContext(0, identity.certificateDer), // certificates [0] IMPLICIT
            derSet(signerInfo), // signerInfos
        )

        return derSeq(
            OID_PKCS7_SIGNED_DATA,
            derContext(0, signedData),
        )
    }

    private fun buildDistinguishedName(cn: String, org: String): ByteArray {
        val orgRdn = derSet(derSeq(OID_ORG, derUtf8String(org)))
        val cnRdn = derSet(derSeq(OID_CN, derUtf8String(cn)))
        return derSeq(orgRdn, cnRdn)
    }

    private fun derUtcOrGenTime(date: Date): ByteArray {
        val calYear = SimpleDateFormat("yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(date).toInt()
        return if (calYear < 2050) {
            val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTlv(0x17, fmt.format(date).toByteArray(Charsets.US_ASCII))
        } else {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTlv(0x18, fmt.format(date).toByteArray(Charsets.US_ASCII))
        }
    }

    private fun derSeq(vararg items: ByteArray): ByteArray = derTlv(0x30, concat(*items))
    private fun derSet(vararg items: ByteArray): ByteArray = derTlv(0x31, concat(*items))
    private fun derContext(tagNumber: Int, content: ByteArray): ByteArray =
        derTlv(0xA0 or tagNumber, content)

    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)
    private fun derOctetString(bytes: ByteArray): ByteArray = derTlv(0x04, bytes)
    private fun derUtf8String(s: String): ByteArray = derTlv(0x0C, s.toByteArray(Charsets.UTF_8))
    private fun derBitString(bytes: ByteArray): ByteArray {
        val out = ByteArray(bytes.size + 1)
        out[0] = 0 // zero unused bits
        System.arraycopy(bytes, 0, out, 1, bytes.size)
        return derTlv(0x03, out)
    }

    private fun derInteger(value: BigInteger): ByteArray = derTlv(0x02, value.toByteArray())

    private fun derTlv(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        if (len < 128) {
            out.write(len)
        } else {
            var tmp = len
            val lenBytes = ByteArrayOutputStream()
            while (tmp > 0) {
                lenBytes.write(tmp and 0xFF)
                tmp = tmp ushr 8
            }
            val lb = lenBytes.toByteArray().reversedArray()
            out.write(0x80 or lb.size)
            out.write(lb)
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun oid(vararg arcs: Int): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val stack = IntArray(5)
            var count = 0
            stack[count++] = v and 0x7F
            v = v ushr 7
            while (v > 0) {
                stack[count++] = (v and 0x7F) or 0x80
                v = v ushr 7
            }
            for (j in count - 1 downTo 0) {
                out.write(stack[j])
            }
        }
        return derTlv(0x06, out.toByteArray())
    }

    private fun concat(vararg arrays: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        for (a in arrays) out.write(a)
        return out.toByteArray()
    }
}
