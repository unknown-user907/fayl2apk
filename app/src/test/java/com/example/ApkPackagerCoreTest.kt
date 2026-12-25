package com.example

import com.example.apk.ApkPackager
import com.example.apk.ApkPermissionsConfig
import com.example.apk.ApkV2Signer
import com.example.apk.AxmlPatcher
import com.example.apk.DerSigner
import com.example.apk.ScreenOrientationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

class ApkPackagerCoreTest {

    @Test
    fun packageNameSanitizationAndValidation() {
        assertEquals("com.fayl2apk.salomilova", ApkPackager.suggestPackageName("Salom Ilova!"))
        assertTrue(ApkPackager.isValidPackageName("com.fayl2apk.salomilova"))
        assertEquals("com.fayl2apk.myapp", ApkPackager.sanitizePackageName("MyApp"))
    }

    @Test
    fun patchPermissionsAndSignRealTemplateApk() {
        val templateFile = File("src/main/assets/shell_template.apk").let {
            if (it.exists()) it else File("app/src/main/assets/shell_template.apk")
        }
        assertTrue("shell_template.apk missing at ${templateFile.absolutePath}", templateFile.exists())

        val entries = ArrayList<ApkV2Signer.ZipEntryData>()
        var rawManifest: ByteArray? = null

        ZipInputStream(templateFile.inputStream()).use { zis ->
            while (true) {
                val ze = zis.nextEntry ?: break
                if (ze.isDirectory) continue
                val baos = ByteArrayOutputStream()
                zis.copyTo(baos)
                val data = baos.toByteArray()
                if (ze.name == "AndroidManifest.xml") {
                    rawManifest = data
                } else {
                    val storeRaw = ze.name == "resources.arsc" || ze.name.endsWith(".png")
                    entries.add(ApkV2Signer.ZipEntryData(ze.name, data, storeUncompressed = storeRaw))
                }
            }
        }

        val perms = ApkPermissionsConfig(
            internet = true,
            camera = true,
            audio = false,
            location = false,
            vibrate = true,
            notifications = false,
        )

        val patched = AxmlPatcher.patch(
            rawAxml = requireNotNull(rawManifest),
            newPackageName = "com.uz.permtest",
            newAppLabel = "Ruxsat Sinovi",
            newVersionName = "2.5.0",
            newVersionCode = 9,
            screenOrientation = ScreenOrientationMode.LANDSCAPE.manifestValue,
            enabledPermissions = perms.toManifestSet(),
        )
        entries.add(ApkV2Signer.ZipEntryData("AndroidManifest.xml", patched, storeUncompressed = false))

        val identity = DerSigner.generateEphemeralIdentity()
        val outApk = File("/tmp/fayl2apk_perm_test.apk")
        ApkV2Signer.writeSignedApk(entries, identity, outApk)
        assertTrue(outApk.exists() && outApk.length() > 20_000L)
    }
}
