package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apk.ApkPackager
import com.example.ui.StudioViewModel
import com.example.ui.screens.BuilderWizardScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.ProjectsHistoryScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.Fayl2ApkTheme

private enum class StudioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    STUDIO(R.string.nav_studio, Icons.Filled.BuildCircle, Icons.Outlined.BuildCircle, "nav_studio"),
    HISTORY(R.string.nav_history, Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy, "nav_history"),
    GUIDE(R.string.nav_guide, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_guide"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Fayl2ApkTheme {
                Fayl2ApkApp()
            }
        }
    }
}

@Composable
private fun Fayl2ApkApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val totalBuilds by viewModel.totalBuildsCount.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val certFingerprint by viewModel.certFingerprint.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(StudioTab.STUDIO) }
    var showBuilder by remember { mutableStateOf(false) }
    var pendingExportPath by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
        onResult = { destUri ->
            val src = pendingExportPath
            pendingExportPath = null
            if (destUri != null && src != null) {
                viewModel.exportApkToUri(src, destUri)
            }
        },
    )

    val triggerSaveApk: (String, String) -> Unit = { apkPath, appName ->
        pendingExportPath = apkPath
        val fileName = "${ApkPackager.slugify(appName)}.apk"
        saveApkLauncher.launch(fileName)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!showBuilder && !useRail) {
                    NavigationBar {
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (!showBuilder && useRail) {
                    NavigationRail {
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentMod = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    if (showBuilder) {
                        BuilderWizardScreen(
                            draft = draft,
                            onClose = { showBuilder = false },
                            onModeChange = viewModel::setMode,
                            onHtmlInputModeChange = viewModel::setHtmlInputMode,
                            onHtmlCodeChange = viewModel::updateHtmlCode,
                            onInsertStarterHtmlCode = viewModel::insertStarterHtmlCode,
                            onSourceFilePicked = viewModel::onSourceFilePicked,
                            onGenerateStarter = viewModel::generateStarterSourceFile,
                            onStepChange = viewModel::setStep,
                            onAppNameChange = viewModel::updateAppName,
                            onPackageNameChange = viewModel::updatePackageName,
                            onVersionNameChange = viewModel::updateVersionName,
                            onVersionCodeChange = viewModel::updateVersionCode,
                            onIconPicked = viewModel::onIconPicked,
                            onAccentHexChange = viewModel::setIconAccentHex,
                            onBgColorHexChange = viewModel::setBgColorHex,
                            onOrientationChange = viewModel::setOrientation,
                            onUpdatePermissions = viewModel::updatePermissions,
                            onUpdateFeatures = viewModel::updateFeatures,
                            onBuildClick = viewModel::buildCurrentApk,
                            onSaveApk = triggerSaveApk,
                            onShareApk = viewModel::shareApkFile,
                            onResetBuildState = viewModel::resetBuildState,
                            modifier = contentMod,
                        )
                    } else {
                        Crossfade(targetState = activeTab, label = "tab_fade") { tab ->
                            when (tab) {
                                StudioTab.STUDIO -> StudioHomeScreen(
                                    recentProjects = projects,
                                    totalBuilds = totalBuilds,
                                    onStartMode = { mode ->
                                        viewModel.startNewBuilder(mode)
                                        showBuilder = true
                                    },
                                    onSeeAllProjects = { activeTab = StudioTab.HISTORY },
                                    onSaveProject = { p -> triggerSaveApk(p.apkPath, p.appName) },
                                    onShareProject = { p -> viewModel.shareApkFile(p.apkPath, p.appName) },
                                    onRebuildProject = { p ->
                                        viewModel.loadProjectIntoBuilder(p)
                                        showBuilder = true
                                    },
                                    modifier = contentMod,
                                )

                                StudioTab.HISTORY -> ProjectsHistoryScreen(
                                    projects = projects,
                                    onSaveProject = { p -> triggerSaveApk(p.apkPath, p.appName) },
                                    onShareProject = { p -> viewModel.shareApkFile(p.apkPath, p.appName) },
                                    onRebuildProject = { p ->
                                        viewModel.loadProjectIntoBuilder(p)
                                        showBuilder = true
                                    },
                                    onDeleteProject = viewModel::deleteProject,
                                    modifier = contentMod,
                                )

                                StudioTab.GUIDE -> GuideScreen(
                                    certFingerprint = certFingerprint,
                                    totalBuilds = totalBuilds,
                                    modifier = contentMod,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
