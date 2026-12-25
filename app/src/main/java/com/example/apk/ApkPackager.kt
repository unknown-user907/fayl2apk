package com.example.apk

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Orchestrates 100% offline, unlimited, real Android APK generation directly on-device:
 *  - Supports HTML (either picked .html file OR pasted/written HTML code directly)
 *  - Supports ZIP (multi-file site/game) and PDF (native PdfRenderer viewer)
 *  - Patches binary AndroidManifest.xml with package name, label, version, orientation,
 *    and ONLY the Android permissions enabled by the user
 *  - Wires AppMint-style runtime features via app_config.json
 *  - Zipaligns uncompressed entries & signs with v1 + v2 APK Signature Scheme
 */
class ApkPackager(private val context: Context) {

    suspend fun buildApk(
        config: ApkBuildConfig,
        onProgress: (BuildProgress) -> Unit = {},
    ): BuiltApkInfo = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        onProgress(BuildProgress(0.08f, "Shablon yuklanmoqda…"))

        val templateBytes = context.assets.open("shell_template.apk").use { it.readBytes() }
        val entries = ArrayList<ApkV2Signer.ZipEntryData>()
        var rawManifest: ByteArray? = null

        ZipInputStream(templateBytes.inputStream()).use { zis ->
            while (true) {
                val ze = zis.nextEntry ?: break
                if (ze.isDirectory) continue
                val data = readStreamBytes(zis)
                when {
                    ze.name == "AndroidManifest.xml" -> rawManifest = data
                    ze.name == "assets/app_config.json" -> Unit
                    ze.name.startsWith("assets/content/") -> Unit
                    ze.name.startsWith("res/mipmap-") -> Unit
                    else -> {
                        val storeRaw = ze.name == "resources.arsc" || ze.name.endsWith(".png")
                        entries.add(ApkV2Signer.ZipEntryData(ze.name, data, storeUncompressed = storeRaw))
                    }
                }
            }
        }

        val manifestBytes = requireNotNull(rawManifest) { "Shell template AndroidManifest.xml topilmadi" }

        onProgress(BuildProgress(0.24f, "Manifest, ruxsatlar va ekran yo'nalishi sozlanmoqda…"))
        val safePackage = sanitizePackageName(config.packageName)
        val safeLabel = config.appName.trim().ifEmpty { "Fayl2APK App" }
        val safeVersionName = config.versionName.trim().ifEmpty { "1.0.0" }
        val safeVersionCode = config.versionCode.coerceAtLeast(1)
        val manifestPerms = config.permissions.toManifestSet()

        val patchedManifest = AxmlPatcher.patch(
            rawAxml = manifestBytes,
            newPackageName = safePackage,
            newAppLabel = safeLabel,
            newVersionName = safeVersionName,
            newVersionCode = safeVersionCode,
            screenOrientation = config.orientation.manifestValue,
            enabledPermissions = manifestPerms,
        )
        entries.add(ApkV2Signer.ZipEntryData("AndroidManifest.xml", patchedManifest, storeUncompressed = false))

        onProgress(BuildProgress(0.42f, "Ikonka barcha o'lchamlarga tayyorlanmoqda…"))
        val iconEntries = IconGenerator.buildIconEntries(
            context = context,
            iconUri = config.iconUri,
            appName = safeLabel,
            accentHex = config.iconAccentHex,
        )
        for ((path, pngBytes) in iconEntries) {
            entries.add(ApkV2Signer.ZipEntryData(path, pngBytes, storeUncompressed = true))
        }

        onProgress(BuildProgress(0.60f, "Fayl tarkibi APK ichiga joylanmoqda…"))
        val (contentEntries, entryFile) = loadPayloadEntries(config)
        require(contentEntries.isNotEmpty()) { "Tanlangan fayl yoki kod bo'sh" }
        entries.addAll(contentEntries)

        val configJson = JSONObject().apply {
            put("title", safeLabel)
            put("mode", config.sourceMode.id)
            put("entry", entryFile)
            put("orientation", config.orientation.id)
            put("fullscreen", config.fullscreen)
            put("zoom", config.zoomEnabled)
            put("jsEnabled", config.jsEnabled)
            put("allowExternalLinks", config.allowExternalLinks)
            put("keepScreenOn", config.keepScreenOn)
            put("showProgressBar", config.showProgressBar)
            put("exitConfirm", config.exitConfirm)
            put("pullToRefresh", config.pullToRefresh)
            put("enableDownloads", config.enableDownloads)
            put("enableUploads", config.enableUploads)
            put("splashEnabled", config.splashEnabled)
            put("blockScreenshots", config.blockScreenshots)
            put("desktopMode", config.desktopMode)
            put("permCamera", config.permissions.camera)
            put("permAudio", config.permissions.audio)
            put("permLocation", config.permissions.location)
            put("bgColor", config.bgColorHex)
            put("statusBarColor", config.bgColorHex)
        }.toString()
        entries.add(
            ApkV2Signer.ZipEntryData(
                "assets/app_config.json",
                configJson.toByteArray(Charsets.UTF_8),
                storeUncompressed = false,
            ),
        )

        onProgress(BuildProgress(0.80f, "RSA-2048 kalit bilan imzolanmoqda…"))
        val identity = DerSigner.loadOrCreateIdentity(context.filesDir)

        val apkDir = File(context.filesDir, "apks").apply { mkdirs() }
        val slug = slugify(safeLabel)
        val outFile = File(
            apkDir,
            "${slug}_v${safeVersionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}_${System.currentTimeMillis() % 10000}.apk",
        )

        ApkV2Signer.writeSignedApk(
            entries = entries,
            identity = identity,
            outputFile = outFile,
        )

        onProgress(BuildProgress(1.0f, "Tayyor!"))

        BuiltApkInfo(
            apkPath = outFile.absolutePath,
            apkSizeBytes = outFile.length(),
            entryFile = entryFile,
            bundledFileCount = contentEntries.size,
            enabledPermissionsCount = config.permissions.enabledCount(),
            certFingerprintShort = identity.sha256FingerprintShort,
            durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
        )
    }

    private fun loadPayloadEntries(config: ApkBuildConfig): Pair<List<ApkV2Signer.ZipEntryData>, String> {
        val resolver = context.contentResolver
        return when (config.sourceMode) {
            SourceMode.HTML -> {
                val htmlCode = config.rawHtmlCode
                val bytes = if (htmlCode != null) {
                    require(htmlCode.isNotBlank()) { "HTML kod bo'sh" }
                    htmlCode.toByteArray(Charsets.UTF_8)
                } else {
                    val uri = requireNotNull(config.sourceUri) { "HTML fayli tanlanmagan" }
                    resolver.openInputStream(uri)?.use { readStreamBytes(it) }
                        ?: error("HTML faylini ochib bo'lmadi")
                }
                listOf(
                    ApkV2Signer.ZipEntryData("assets/content/index.html", bytes, storeUncompressed = false),
                ) to "index.html"
            }

            SourceMode.PDF -> {
                val uri = requireNotNull(config.sourceUri) { "PDF fayli tanlanmagan" }
                val bytes = resolver.openInputStream(uri)?.use { readStreamBytes(it) }
                    ?: error("PDF faylini ochib bo'lmadi")
                listOf(
                    ApkV2Signer.ZipEntryData("assets/content/document.pdf", bytes, storeUncompressed = true),
                ) to "document.pdf"
            }

            SourceMode.ZIP -> {
                val uri = requireNotNull(config.sourceUri) { "ZIP fayli tanlanmagan" }
                val rawFiles = LinkedHashMap<String, ByteArray>()
                resolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(input).use { zis ->
                        while (true) {
                            val ze = zis.nextEntry ?: break
                            if (ze.isDirectory) continue
                            val cleanPath = sanitizeZipPath(ze.name) ?: continue
                            if (cleanPath.startsWith("__MACOSX/") || cleanPath.endsWith(".DS_Store")) continue
                            rawFiles[cleanPath] = readStreamBytes(zis)
                        }
                    }
                } ?: error("ZIP arxivini ochib bo'lmadi")

                require(rawFiles.isNotEmpty()) { "ZIP arxivida fayllar topilmadi" }

                val commonPrefix = findSingleRootFolder(rawFiles.keys)
                val normalized = LinkedHashMap<String, ByteArray>()
                for ((path, data) in rawFiles) {
                    val finalRel = if (commonPrefix != null && path.startsWith(commonPrefix)) {
                        path.removePrefix(commonPrefix)
                    } else {
                        path
                    }
                    if (finalRel.isNotEmpty()) {
                        normalized[finalRel] = data
                    }
                }

                val entry = normalized.keys.firstOrNull { it.equals("index.html", ignoreCase = true) }
                    ?: normalized.keys.firstOrNull { it.equals("index.htm", ignoreCase = true) }
                    ?: normalized.keys.sortedBy { it.count { c -> c == '/' } }
                        .firstOrNull { it.endsWith(".html", ignoreCase = true) || it.endsWith(".htm", ignoreCase = true) }
                    ?: normalized.keys.first()

                val zipData = normalized.map { (rel, bytes) ->
                    val storeRaw = rel.lowercase(Locale.US).let {
                        it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") ||
                            it.endsWith(".webp") || it.endsWith(".mp3") || it.endsWith(".mp4") ||
                            it.endsWith(".pdf")
                    }
                    ApkV2Signer.ZipEntryData("assets/content/$rel", bytes, storeUncompressed = storeRaw)
                }
                zipData to entry
            }
        }
    }

    private fun findSingleRootFolder(paths: Set<String>): String? {
        if (paths.any { !it.contains('/') }) return null
        val firstSegments = paths.map { it.substringBefore('/') }.toSet()
        return if (firstSegments.size == 1) "${firstSegments.first()}/" else null
    }

    private fun sanitizeZipPath(rawName: String): String? {
        val normalized = rawName.replace('\\', '/').trimStart('/')
        if (normalized.isEmpty()) return null
        val segments = normalized.split('/')
        if (segments.any { it == ".." || it.isEmpty() }) return null
        return segments.joinToString("/")
    }

    private fun readStreamBytes(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16384)
        var n: Int
        while (input.read(buf).also { n = it } != -1) {
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    companion object {
        fun sanitizePackageName(raw: String): String {
            val cleaned = raw.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9._]"), "")
                .trim('.')
            val parts = cleaned.split('.').map { seg ->
                val safe = seg.replace(Regex("^[^a-z]+"), "")
                safe.ifEmpty { "app" }
            }.filter { it.isNotEmpty() }
            return when {
                parts.size >= 2 -> parts.joinToString(".")
                parts.size == 1 -> "com.fayl2apk.${parts[0]}"
                else -> "com.fayl2apk.myapp"
            }
        }

        fun suggestPackageName(appName: String): String {
            val slug = slugify(appName).ifEmpty { "myapp" }
            val safe = if (slug.first().isDigit()) "app$slug" else slug
            return "com.fayl2apk.$safe"
        }

        fun slugify(input: String): String =
            input.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "")
                .take(24)
                .ifEmpty { "ilova" }

        fun isValidPackageName(pkg: String): Boolean =
            Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$").matches(pkg)
    }
}
