package com.example.apk

import android.net.Uri

enum class SourceMode(
    val id: String,
    val label: String,
    val extLabel: String,
    val mimeTypes: Array<String>,
) {
    HTML(
        id = "html",
        label = "HTML",
        extLabel = ".html",
        mimeTypes = arrayOf("text/html", "application/xhtml+xml"),
    ),
    ZIP(
        id = "zip",
        label = "ZIP",
        extLabel = ".zip",
        mimeTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
    ),
    PDF(
        id = "pdf",
        label = "PDF",
        extLabel = ".pdf",
        mimeTypes = arrayOf("application/pdf"),
    );

    companion object {
        fun fromId(id: String): SourceMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: HTML
    }
}

enum class HtmlInputMode {
    FILE,
    CODE,
}

enum class ScreenOrientationMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val manifestValue: Int,
) {
    AUTO(
        id = "auto",
        title = "Avto",
        subtitle = "Ekranga qarab",
        manifestValue = -1,
    ),
    PORTRAIT(
        id = "portrait",
        title = "9:16",
        subtitle = "Tik ekran",
        manifestValue = 1,
    ),
    LANDSCAPE(
        id = "landscape",
        title = "16:9",
        subtitle = "Yotiq ekran",
        manifestValue = 6,
    );

    companion object {
        fun fromId(id: String): ScreenOrientationMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

data class ApkPermissionsConfig(
    val internet: Boolean = true,
    val camera: Boolean = false,
    val audio: Boolean = false,
    val location: Boolean = false,
    val vibrate: Boolean = false,
    val notifications: Boolean = false,
) {
    fun toManifestSet(): Set<String> = buildSet {
        if (internet) add("android.permission.INTERNET")
        if (camera) add("android.permission.CAMERA")
        if (audio) add("android.permission.RECORD_AUDIO")
        if (location) {
            add("android.permission.ACCESS_FINE_LOCATION")
            add("android.permission.ACCESS_COARSE_LOCATION")
        }
        if (vibrate) add("android.permission.VIBRATE")
        if (notifications) add("android.permission.POST_NOTIFICATIONS")
    }

    fun enabledCount(): Int =
        listOf(internet, camera, audio, location, vibrate, notifications).count { it }
}

data class ApkBuildConfig(
    val sourceMode: SourceMode,
    val sourceUri: Uri? = null,
    val rawHtmlCode: String? = null,
    val sourceFileName: String,
    val appName: String,
    val packageName: String,
    val versionName: String = "1.0.0",
    val versionCode: Int = 1,
    val orientation: ScreenOrientationMode = ScreenOrientationMode.AUTO,
    val iconUri: Uri? = null,
    val iconAccentHex: String = "#0D9488",
    val bgColorHex: String = "#0F172A",
    val fullscreen: Boolean = false,
    val zoomEnabled: Boolean = true,
    val jsEnabled: Boolean = true,
    val allowExternalLinks: Boolean = true,
    val keepScreenOn: Boolean = false,
    val showProgressBar: Boolean = true,
    val exitConfirm: Boolean = false,
    val pullToRefresh: Boolean = false,
    val enableDownloads: Boolean = true,
    val enableUploads: Boolean = true,
    val splashEnabled: Boolean = true,
    val blockScreenshots: Boolean = false,
    val desktopMode: Boolean = false,
    val permissions: ApkPermissionsConfig = ApkPermissionsConfig(),
)

data class BuildProgress(
    val fraction: Float,
    val stageTitle: String,
)

data class BuiltApkInfo(
    val apkPath: String,
    val apkSizeBytes: Long,
    val entryFile: String,
    val bundledFileCount: Int,
    val enabledPermissionsCount: Int,
    val certFingerprintShort: String,
    val durationMs: Long,
)
