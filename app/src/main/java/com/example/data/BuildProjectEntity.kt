package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "build_projects")
data class BuildProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appName: String,
    val packageName: String,
    val sourceMode: String, // "html" | "zip" | "pdf"
    val sourceFileName: String,
    val versionName: String,
    val versionCode: Int,
    val orientation: String, // "auto" | "portrait" | "landscape"
    val accentHex: String,
    val bgColorHex: String,
    val fullscreen: Boolean,
    val zoomEnabled: Boolean,
    val jsEnabled: Boolean,
    val allowExternalLinks: Boolean,
    val keepScreenOn: Boolean,
    // v2 AppMint-style features & permissions
    val showProgressBar: Boolean = true,
    val exitConfirm: Boolean = false,
    val pullToRefresh: Boolean = false,
    val enableDownloads: Boolean = true,
    val enableUploads: Boolean = true,
    val splashEnabled: Boolean = true,
    val blockScreenshots: Boolean = false,
    val desktopMode: Boolean = false,
    val permInternet: Boolean = true,
    val permCamera: Boolean = false,
    val permAudio: Boolean = false,
    val permLocation: Boolean = false,
    val permVibrate: Boolean = false,
    val permNotifications: Boolean = false,
    val apkPath: String,
    val apkSizeBytes: Long,
    val entryFile: String,
    val bundledFileCount: Int,
    val certFingerprint: String,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis(),
)
