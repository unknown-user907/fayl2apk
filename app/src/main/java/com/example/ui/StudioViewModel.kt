package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.apk.ApkBuildConfig
import com.example.apk.ApkPackager
import com.example.apk.ApkPermissionsConfig
import com.example.apk.BuildProgress
import com.example.apk.BuiltApkInfo
import com.example.apk.DerSigner
import com.example.apk.HtmlInputMode
import com.example.apk.ScreenOrientationMode
import com.example.apk.SourceMode
import com.example.data.AppDatabase
import com.example.data.BuildProjectEntity
import com.example.data.FileShareHelper
import com.example.data.ProjectRepository
import com.example.data.StarterPayloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BuildScreenState {
    IDLE,
    BUILDING,
    SUCCESS,
    ERROR,
}

data class BuilderDraftState(
    val currentStep: Int = 0, // 0=File/Code, 1=Identity, 2=Screen & Permissions & Build
    val sourceMode: SourceMode = SourceMode.HTML,
    val htmlInputMode: HtmlInputMode = HtmlInputMode.FILE,
    val htmlCode: String = "",
    val sourceUri: Uri? = null,
    val sourceFileName: String = "",
    val sourceFileSizeBytes: Long = 0L,
    val appName: String = "",
    val packageName: String = "com.fayl2apk.ilova",
    val packageManuallyEdited: Boolean = false,
    val versionName: String = "1.0.0",
    val versionCodeText: String = "1",
    val iconUri: Uri? = null,
    val iconAccentHex: String = "#0D9488",
    val bgColorHex: String = "#0F172A",
    val orientation: ScreenOrientationMode = ScreenOrientationMode.AUTO,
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
    val buildState: BuildScreenState = BuildScreenState.IDLE,
    val progress: BuildProgress = BuildProgress(0f, ""),
    val builtInfo: BuiltApkInfo? = null,
    val errorMessage: String? = null,
) {
    val hasValidSource: Boolean
        get() = if (sourceMode == SourceMode.HTML && htmlInputMode == HtmlInputMode.CODE) {
            htmlCode.isNotBlank()
        } else {
            sourceUri != null
        }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProjectRepository(AppDatabase.getInstance(application).buildProjectDao())
    private val packager = ApkPackager(application)

    val projects: StateFlow<List<BuildProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalBuildsCount: StateFlow<Int> = repository.totalBuildsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _draft = MutableStateFlow(BuilderDraftState())
    val draft: StateFlow<BuilderDraftState> = _draft.asStateFlow()

    private val _certFingerprint = MutableStateFlow("Yuklanmoqda…")
    val certFingerprint: StateFlow<String> = _certFingerprint.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val fp = withContext(Dispatchers.IO) {
                DerSigner.loadOrCreateIdentity(getApplication<Application>().filesDir).sha256FingerprintShort
            }
            _certFingerprint.value = fp
        }
    }

    fun startNewBuilder(mode: SourceMode) {
        val defaultAccent = when (mode) {
            SourceMode.HTML -> "#EA580C"
            SourceMode.ZIP -> "#4F46E5"
            SourceMode.PDF -> "#E11D48"
        }
        _draft.value = BuilderDraftState(
            sourceMode = mode,
            iconAccentHex = defaultAccent,
        )
    }

    fun loadProjectIntoBuilder(project: BuildProjectEntity) {
        val mode = SourceMode.fromId(project.sourceMode)
        _draft.value = BuilderDraftState(
            currentStep = 0,
            sourceMode = mode,
            appName = project.appName,
            packageName = project.packageName,
            packageManuallyEdited = true,
            versionName = project.versionName,
            versionCodeText = (project.versionCode + 1).toString(),
            iconAccentHex = project.accentHex,
            bgColorHex = project.bgColorHex,
            orientation = ScreenOrientationMode.fromId(project.orientation),
            fullscreen = project.fullscreen,
            zoomEnabled = project.zoomEnabled,
            jsEnabled = project.jsEnabled,
            allowExternalLinks = project.allowExternalLinks,
            keepScreenOn = project.keepScreenOn,
            showProgressBar = project.showProgressBar,
            exitConfirm = project.exitConfirm,
            pullToRefresh = project.pullToRefresh,
            enableDownloads = project.enableDownloads,
            enableUploads = project.enableUploads,
            splashEnabled = project.splashEnabled,
            blockScreenshots = project.blockScreenshots,
            desktopMode = project.desktopMode,
            permissions = ApkPermissionsConfig(
                internet = project.permInternet,
                camera = project.permCamera,
                audio = project.permAudio,
                location = project.permLocation,
                vibrate = project.permVibrate,
                notifications = project.permNotifications,
            ),
        )
    }

    fun setMode(mode: SourceMode) {
        _draft.update { state ->
            val accent = if (state.iconUri == null && state.appName.isEmpty()) {
                when (mode) {
                    SourceMode.HTML -> "#EA580C"
                    SourceMode.ZIP -> "#4F46E5"
                    SourceMode.PDF -> "#E11D48"
                }
            } else {
                state.iconAccentHex
            }
            state.copy(
                sourceMode = mode,
                htmlInputMode = if (mode == SourceMode.HTML) state.htmlInputMode else HtmlInputMode.FILE,
                sourceUri = null,
                sourceFileName = "",
                sourceFileSizeBytes = 0L,
                iconAccentHex = accent,
                errorMessage = null,
            )
        }
    }

    fun setHtmlInputMode(inputMode: HtmlInputMode) {
        _draft.update { it.copy(htmlInputMode = inputMode, errorMessage = null) }
    }

    fun updateHtmlCode(code: String) {
        _draft.update { state ->
            val inferred = if (state.appName.isBlank() && code.contains("<title>", ignoreCase = true)) {
                Regex("<title>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(code)?.groupValues?.getOrNull(1)?.trim()?.take(28).orEmpty()
            } else {
                ""
            }
            val newAppName = state.appName.ifBlank { inferred }
            val newPkg = if (state.packageManuallyEdited || newAppName.isBlank()) {
                state.packageName
            } else {
                ApkPackager.suggestPackageName(newAppName)
            }
            state.copy(
                htmlCode = code,
                appName = newAppName,
                packageName = newPkg,
                errorMessage = null,
            )
        }
    }

    fun insertStarterHtmlCode() {
        val sample = """
            <!doctype html>
            <html lang="uz">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>Kod Ilovam</title>
              <style>
                body {
                  margin: 0; min-height: 100vh; display: grid; place-items: center;
                  background: #0f172a; color: #f8fafc; font-family: system-ui, sans-serif;
                  padding: 24px; box-sizing: border-box;
                }
                .box {
                  max-width: 360px; width: 100%; background: #1e293b; border-radius: 22px;
                  padding: 28px; text-align: center; border: 1px solid #334155;
                }
                button {
                  margin-top: 16px; width: 100%; padding: 14px; border: 0;
                  border-radius: 14px; background: #14b8a6; color: #042f2e;
                  font-weight: 700; font-size: 16px;
                }
              </style>
            </head>
            <body>
              <div class="box">
                <h1>Salom!</h1>
                <p>Bu ilova to'g'ridan-to'g'ri HTML kodidan yig'ildi.</p>
                <div id="cnt" style="font-size:48px;font-weight:800;color:#2dd4bf;">0</div>
                <button onclick="n++;document.getElementById('cnt').textContent=n;">+1 Bosish</button>
              </div>
              <script>let n = 0;</script>
            </body>
            </html>
        """.trimIndent()
        updateHtmlCode(sample)
        _snackbarMessage.value = "Shablon HTML kodi qo'yildi"
    }

    fun onSourceFilePicked(uri: Uri) {
        val meta = FileShareHelper.queryFileMeta(getApplication(), uri)
        val inferredName = FileShareHelper.inferAppNameFromFile(meta.displayName)
        _draft.update { state ->
            val newAppName = state.appName.ifBlank { inferredName }
            val newPkg = if (state.packageManuallyEdited) {
                state.packageName
            } else {
                ApkPackager.suggestPackageName(newAppName)
            }
            state.copy(
                sourceUri = meta.uri,
                sourceFileName = meta.displayName,
                sourceFileSizeBytes = meta.sizeBytes,
                appName = newAppName,
                packageName = newPkg,
                errorMessage = null,
            )
        }
    }

    fun generateStarterSourceFile() {
        val mode = _draft.value.sourceMode
        viewModelScope.launch {
            try {
                val meta = StarterPayloads.createStarterFile(getApplication(), mode)
                val inferredName = when (mode) {
                    SourceMode.HTML -> "Salom Ilova"
                    SourceMode.ZIP -> "Mini Sayt"
                    SourceMode.PDF -> "Qo'llanma PDF"
                }
                _draft.update { state ->
                    val newAppName = state.appName.ifBlank { inferredName }
                    val newPkg = if (state.packageManuallyEdited) {
                        state.packageName
                    } else {
                        ApkPackager.suggestPackageName(newAppName)
                    }
                    state.copy(
                        htmlInputMode = HtmlInputMode.FILE,
                        sourceUri = meta.uri,
                        sourceFileName = meta.displayName,
                        sourceFileSizeBytes = meta.sizeBytes,
                        appName = newAppName,
                        packageName = newPkg,
                        errorMessage = null,
                    )
                }
                _snackbarMessage.value = "${meta.displayName} tayyorlandi"
            } catch (e: Exception) {
                _snackbarMessage.value = "Shablon yaratishda xatolik: ${e.message}"
            }
        }
    }

    fun setStep(step: Int) {
        _draft.update { it.copy(currentStep = step.coerceIn(0, 2)) }
    }

    fun updateAppName(value: String) {
        _draft.update { state ->
            val pkg = if (state.packageManuallyEdited) {
                state.packageName
            } else {
                ApkPackager.suggestPackageName(value)
            }
            state.copy(appName = value.take(36), packageName = pkg)
        }
    }

    fun updatePackageName(value: String) {
        _draft.update {
            it.copy(
                packageName = value.replace(" ", ""),
                packageManuallyEdited = true,
            )
        }
    }

    fun updateVersionName(value: String) {
        _draft.update { it.copy(versionName = value.take(16)) }
    }

    fun updateVersionCode(value: String) {
        _draft.update { it.copy(versionCodeText = value.filter { c -> c.isDigit() }.take(6)) }
    }

    fun onIconPicked(uri: Uri?) {
        _draft.update { it.copy(iconUri = uri) }
    }

    fun setIconAccentHex(hex: String) {
        _draft.update { it.copy(iconAccentHex = hex) }
    }

    fun setBgColorHex(hex: String) {
        _draft.update { it.copy(bgColorHex = hex) }
    }

    fun setOrientation(mode: ScreenOrientationMode) {
        _draft.update { it.copy(orientation = mode) }
    }

    fun updateFeatures(transform: (BuilderDraftState) -> BuilderDraftState) {
        _draft.update(transform)
    }

    fun updatePermissions(transform: (ApkPermissionsConfig) -> ApkPermissionsConfig) {
        _draft.update { it.copy(permissions = transform(it.permissions)) }
    }

    fun buildCurrentApk() {
        val state = _draft.value
        val useHtmlCode = state.sourceMode == SourceMode.HTML && state.htmlInputMode == HtmlInputMode.CODE

        if (!state.hasValidSource) {
            _draft.update {
                it.copy(
                    currentStep = 0,
                    errorMessage = if (useHtmlCode) "Avval HTML kodini kiriting" else "Avval fayl tanlang",
                )
            }
            return
        }

        val cleanName = state.appName.trim().ifEmpty { "Fayl2APK Ilova" }
        val cleanPkg = ApkPackager.sanitizePackageName(state.packageName)
        val versionCode = state.versionCodeText.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val effectiveFileName = if (useHtmlCode) "index.html (kod)" else state.sourceFileName

        _draft.update {
            it.copy(
                buildState = BuildScreenState.BUILDING,
                progress = BuildProgress(0.05f, "Tayyorlanmoqda…"),
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val cfg = ApkBuildConfig(
                    sourceMode = state.sourceMode,
                    sourceUri = if (useHtmlCode) null else state.sourceUri,
                    rawHtmlCode = if (useHtmlCode) state.htmlCode else null,
                    sourceFileName = effectiveFileName,
                    appName = cleanName,
                    packageName = cleanPkg,
                    versionName = state.versionName.trim().ifEmpty { "1.0.0" },
                    versionCode = versionCode,
                    orientation = state.orientation,
                    iconUri = state.iconUri,
                    iconAccentHex = state.iconAccentHex,
                    bgColorHex = state.bgColorHex,
                    fullscreen = state.fullscreen,
                    zoomEnabled = state.zoomEnabled,
                    jsEnabled = state.jsEnabled,
                    allowExternalLinks = state.allowExternalLinks,
                    keepScreenOn = state.keepScreenOn,
                    showProgressBar = state.showProgressBar,
                    exitConfirm = state.exitConfirm,
                    pullToRefresh = state.pullToRefresh,
                    enableDownloads = state.enableDownloads,
                    enableUploads = state.enableUploads,
                    splashEnabled = state.splashEnabled,
                    blockScreenshots = state.blockScreenshots,
                    desktopMode = state.desktopMode,
                    permissions = state.permissions,
                )

                val info = packager.buildApk(cfg) { progress ->
                    _draft.update { it.copy(progress = progress) }
                }

                repository.insert(
                    BuildProjectEntity(
                        appName = cleanName,
                        packageName = cleanPkg,
                        sourceMode = state.sourceMode.id,
                        sourceFileName = effectiveFileName,
                        versionName = cfg.versionName,
                        versionCode = versionCode,
                        orientation = state.orientation.id,
                        accentHex = state.iconAccentHex,
                        bgColorHex = state.bgColorHex,
                        fullscreen = state.fullscreen,
                        zoomEnabled = state.zoomEnabled,
                        jsEnabled = state.jsEnabled,
                        allowExternalLinks = state.allowExternalLinks,
                        keepScreenOn = state.keepScreenOn,
                        showProgressBar = state.showProgressBar,
                        exitConfirm = state.exitConfirm,
                        pullToRefresh = state.pullToRefresh,
                        enableDownloads = state.enableDownloads,
                        enableUploads = state.enableUploads,
                        splashEnabled = state.splashEnabled,
                        blockScreenshots = state.blockScreenshots,
                        desktopMode = state.desktopMode,
                        permInternet = state.permissions.internet,
                        permCamera = state.permissions.camera,
                        permAudio = state.permissions.audio,
                        permLocation = state.permissions.location,
                        permVibrate = state.permissions.vibrate,
                        permNotifications = state.permissions.notifications,
                        apkPath = info.apkPath,
                        apkSizeBytes = info.apkSizeBytes,
                        entryFile = info.entryFile,
                        bundledFileCount = info.bundledFileCount,
                        certFingerprint = info.certFingerprintShort,
                        durationMs = info.durationMs,
                    ),
                )

                _draft.update {
                    it.copy(
                        buildState = BuildScreenState.SUCCESS,
                        builtInfo = info,
                        appName = cleanName,
                        packageName = cleanPkg,
                    )
                }
            } catch (e: Exception) {
                _draft.update {
                    it.copy(
                        buildState = BuildScreenState.ERROR,
                        errorMessage = e.message ?: "APK yig'ishda kutilmagan xatolik yuz berdi",
                    )
                }
            }
        }
    }

    fun resetBuildState() {
        _draft.update { it.copy(buildState = BuildScreenState.IDLE, errorMessage = null) }
    }

    fun exportApkToUri(apkPath: String, destUri: Uri) {
        viewModelScope.launch {
            val ok = FileShareHelper.copyApkToDestination(getApplication(), apkPath, destUri)
            _snackbarMessage.value = if (ok) {
                "APK muvaffaqiyatli saqlandi!"
            } else {
                "Faylni saqlashda xatolik yuz berdi"
            }
        }
    }

    fun shareApkFile(apkPath: String, appName: String) {
        val ok = FileShareHelper.shareApk(getApplication(), apkPath, appName)
        if (!ok) {
            _snackbarMessage.value = "APK fayli topilmadi"
        }
    }

    fun deleteProject(project: BuildProjectEntity) {
        viewModelScope.launch {
            repository.delete(project)
            _snackbarMessage.value = "${project.appName} o'chirildi"
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
