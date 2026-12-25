package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import com.example.R
import com.example.apk.ApkPackager
import com.example.apk.ApkPermissionsConfig
import com.example.apk.HtmlInputMode
import com.example.apk.ScreenOrientationMode
import com.example.apk.SourceMode
import com.example.data.FileShareHelper
import com.example.ui.BuildScreenState
import com.example.ui.BuilderDraftState
import com.example.ui.components.MonogramIconBadge
import com.example.ui.components.OrientationPreviewDevice
import com.example.ui.components.orientationIcon
import com.example.ui.components.parseHexColor
import com.example.ui.components.sourceModeColor
import com.example.ui.components.sourceModeIcon
import com.example.ui.theme.ModeApkSuccess
import com.example.ui.theme.MonoFontFamily

private val ACCENT_SWATCHES = listOf(
    "#0D9488", "#4F46E5", "#EA580C", "#E11D48", "#0284C7", "#7C3AED",
)

private val BG_SWATCHES = listOf(
    "#0F172A", "#111827", "#042F2E", "#1E1B4B", "#FFFFFF",
)

@Composable
fun BuilderWizardScreen(
    draft: BuilderDraftState,
    onClose: () -> Unit,
    onModeChange: (SourceMode) -> Unit,
    onHtmlInputModeChange: (HtmlInputMode) -> Unit,
    onHtmlCodeChange: (String) -> Unit,
    onInsertStarterHtmlCode: () -> Unit,
    onSourceFilePicked: (android.net.Uri) -> Unit,
    onGenerateStarter: () -> Unit,
    onStepChange: (Int) -> Unit,
    onAppNameChange: (String) -> Unit,
    onPackageNameChange: (String) -> Unit,
    onVersionNameChange: (String) -> Unit,
    onVersionCodeChange: (String) -> Unit,
    onIconPicked: (android.net.Uri?) -> Unit,
    onAccentHexChange: (String) -> Unit,
    onBgColorHexChange: (String) -> Unit,
    onOrientationChange: (ScreenOrientationMode) -> Unit,
    onUpdatePermissions: ((ApkPermissionsConfig) -> ApkPermissionsConfig) -> Unit,
    onUpdateFeatures: ((BuilderDraftState) -> BuilderDraftState) -> Unit,
    onBuildClick: () -> Unit,
    onSaveApk: (String, String) -> Unit,
    onShareApk: (String, String) -> Unit,
    onResetBuildState: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        when {
            draft.buildState == BuildScreenState.SUCCESS || draft.buildState == BuildScreenState.ERROR -> onClose()
            draft.buildState == BuildScreenState.BUILDING -> Unit
            draft.currentStep > 0 -> onStepChange(draft.currentStep - 1)
            else -> onClose()
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) onSourceFilePicked(uri) },
    )
    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onIconPicked(uri) },
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    if (draft.buildState == BuildScreenState.IDLE && draft.currentStep > 0) {
                        onStepChange(draft.currentStep - 1)
                    } else if (draft.buildState != BuildScreenState.BUILDING) {
                        onClose()
                    }
                },
                modifier = Modifier.testTag("builder_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.builder_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "${draft.sourceMode.label} → Android APK",
                    style = MaterialTheme.typography.labelSmall,
                    color = sourceModeColor(draft.sourceMode),
                )
            }
        }

        when (draft.buildState) {
            BuildScreenState.BUILDING -> {
                BuildingProgressView(
                    progress = draft.progress.fraction,
                    stageTitle = draft.progress.stageTitle,
                    appName = draft.appName.ifBlank { "Ilova" },
                    accentHex = draft.iconAccentHex,
                    iconUri = draft.iconUri,
                )
            }

            BuildScreenState.SUCCESS -> {
                val info = draft.builtInfo
                if (info != null) {
                    BuildSuccessView(
                        draft = draft,
                        apkSizeBytes = info.apkSizeBytes,
                        entryFile = info.entryFile,
                        bundledCount = info.bundledFileCount,
                        permCount = info.enabledPermissionsCount,
                        fingerprint = info.certFingerprintShort,
                        durationMs = info.durationMs,
                        onSave = { onSaveApk(info.apkPath, draft.appName) },
                        onShare = { onShareApk(info.apkPath, draft.appName) },
                        onBuildAnother = onResetBuildState,
                        onDone = onClose,
                    )
                }
            }

            BuildScreenState.ERROR -> {
                BuildErrorView(
                    message = draft.errorMessage ?: "Noma'lum xatolik",
                    onRetry = onResetBuildState,
                    onClose = onClose,
                )
            }

            BuildScreenState.IDLE -> {
                StepIndicatorBar(
                    currentStep = draft.currentStep,
                    onStepTap = { target ->
                        if (target == 0 || draft.hasValidSource) {
                            onStepChange(target)
                        }
                    },
                )
                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = draft.currentStep,
                    modifier = Modifier.weight(1f),
                    label = "wizard_step",
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (step) {
                            0 -> StepSelectFileOrCodeContent(
                                draft = draft,
                                onModeChange = onModeChange,
                                onHtmlInputModeChange = onHtmlInputModeChange,
                                onHtmlCodeChange = onHtmlCodeChange,
                                onInsertStarterHtmlCode = onInsertStarterHtmlCode,
                                onPickFile = { filePicker.launch(draft.sourceMode.mimeTypes) },
                                onGenerateStarter = onGenerateStarter,
                            )

                            1 -> StepIdentityContent(
                                draft = draft,
                                onAppNameChange = onAppNameChange,
                                onPackageNameChange = onPackageNameChange,
                                onVersionNameChange = onVersionNameChange,
                                onVersionCodeChange = onVersionCodeChange,
                                onPickIcon = {
                                    iconPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onClearIcon = { onIconPicked(null) },
                                onAccentHexChange = onAccentHexChange,
                            )

                            2 -> StepScreenAndPermissionsContent(
                                draft = draft,
                                onOrientationChange = onOrientationChange,
                                onBgColorHexChange = onBgColorHexChange,
                                onUpdatePermissions = onUpdatePermissions,
                                onUpdateFeatures = onUpdateFeatures,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                // Bottom CTA Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (draft.currentStep > 0) {
                        OutlinedButton(
                            onClick = { onStepChange(draft.currentStep - 1) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("wizard_prev_button"),
                        ) {
                            Text(stringResource(R.string.prev_step))
                        }
                    }

                    if (draft.currentStep < 2) {
                        val canProceed = draft.currentStep != 0 || draft.hasValidSource
                        Button(
                            onClick = { onStepChange(draft.currentStep + 1) },
                            enabled = canProceed,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("wizard_next_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.next_step),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Button(
                            onClick = onBuildClick,
                            enabled = draft.hasValidSource,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModeApkSuccess,
                                contentColor = Color(0xFF022C22),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("build_apk_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.build_apk_btn),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicatorBar(
    currentStep: Int,
    onStepTap: (Int) -> Unit,
) {
    val steps = listOf(
        stringResource(R.string.step_file),
        stringResource(R.string.step_identity),
        "Ekran & Ruxsat",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        steps.forEachIndexed { idx, label ->
            val active = idx == currentStep
            val done = idx < currentStep
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onStepTap(idx) },
                shape = RoundedCornerShape(12.dp),
                color = when {
                    active -> MaterialTheme.colorScheme.primaryContainer
                    done -> ModeApkSuccess.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surfaceContainer
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (done) "✓" else "${idx + 1}.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            active -> MaterialTheme.colorScheme.onPrimaryContainer
                            done -> ModeApkSuccess
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = when {
                            active -> MaterialTheme.colorScheme.onPrimaryContainer
                            done -> ModeApkSuccess
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSelectFileOrCodeContent(
    draft: BuilderDraftState,
    onModeChange: (SourceMode) -> Unit,
    onHtmlInputModeChange: (HtmlInputMode) -> Unit,
    onHtmlCodeChange: (String) -> Unit,
    onInsertStarterHtmlCode: () -> Unit,
    onPickFile: () -> Unit,
    onGenerateStarter: () -> Unit,
) {
    val accent = sourceModeColor(draft.sourceMode)

    Text("Manba fayl turi", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SourceMode.entries.forEach { mode ->
            FilterChip(
                selected = draft.sourceMode == mode,
                onClick = { onModeChange(mode) },
                label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = sourceModeIcon(mode),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                modifier = Modifier.testTag("chip_mode_${mode.id}"),
            )
        }
    }

    // HTML supports BOTH File and direct Code paste/editor; ZIP and PDF are File-only
    if (draft.sourceMode == SourceMode.HTML) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InputModeSegment(
                label = "Fayl tanlash (.html)",
                icon = Icons.Filled.FolderOpen,
                selected = draft.htmlInputMode == HtmlInputMode.FILE,
                onClick = { onHtmlInputModeChange(HtmlInputMode.FILE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("html_mode_file"),
            )
            InputModeSegment(
                label = "HTML kod qo'yish",
                icon = Icons.Filled.Code,
                selected = draft.htmlInputMode == HtmlInputMode.CODE,
                onClick = { onHtmlInputModeChange(HtmlInputMode.CODE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("html_mode_code"),
            )
        }
    }

    if (draft.sourceMode == SourceMode.HTML && draft.htmlInputMode == HtmlInputMode.CODE) {
        HtmlCodeEditorSection(
            code = draft.htmlCode,
            onCodeChange = onHtmlCodeChange,
            onInsertStarter = onInsertStarterHtmlCode,
        )
    } else {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .clickable(onClick = onPickFile)
                .testTag("pick_source_file_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (draft.sourceUri != null) Icons.Filled.CheckCircle else Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = if (draft.sourceUri != null) ModeApkSuccess else accent,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                if (draft.sourceUri != null) {
                    Text(
                        text = draft.sourceFileName,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${draft.sourceMode.label} • ${FileShareHelper.formatBytes(draft.sourceFileSizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ModeApkSuccess,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onPickFile, shape = RoundedCornerShape(12.dp)) {
                        Text(stringResource(R.string.change_file_btn))
                    }
                } else {
                    Text(
                        text = "${draft.sourceMode.label} faylini tanlang (${draft.sourceMode.extLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ruxsatsiz va xavfsiz tizim fayl tanlagich (SAF) ochiladi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onPickFile,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("select_file_button"),
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.select_file_btn))
                    }
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hoziroq sinab ko'rmoqchimisiz?", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Tayyor ${draft.sourceMode.label} shablonini yaratib, darhol APK yig'ing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onGenerateStarter,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("create_starter_button"),
                ) {
                    Text("Yaratish")
                }
            }
        }
    }

    if (draft.errorMessage != null) {
        Text(
            text = draft.errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun InputModeSegment(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun HtmlCodeEditorSection(
    code: String,
    onCodeChange: (String) -> Unit,
    onInsertStarter: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val lines = if (code.isEmpty()) 0 else code.count { it == '\n' } + 1
    val byteLen = code.toByteArray(Charsets.UTF_8).size.toLong()

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("index.html kod muharriri", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "$lines qator • ${FileShareHelper.formatBytes(byteLen)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    TextButton(
                        onClick = {
                            clipboard.getText()?.text?.let { pasted ->
                                if (pasted.isNotBlank()) onCodeChange(pasted)
                            }
                        },
                        modifier = Modifier.testTag("html_paste_button"),
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Qo'yish")
                    }
                    if (code.isNotEmpty()) {
                        IconButton(
                            onClick = { onCodeChange("") },
                            modifier = Modifier.testTag("html_clear_button"),
                        ) {
                            Icon(
                                Icons.Filled.DeleteSweep,
                                contentDescription = "Kod tozalash",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = onCodeChange,
                placeholder = {
                    Text(
                        text = "<!doctype html>\n<html>\n  <body><h1>Salom!</h1></body>\n</html>",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                    )
                },
                textStyle = TextStyle(
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                ),
                minLines = 10,
                maxLines = 18,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("html_code_input"),
            )

            OutlinedButton(
                onClick = onInsertStarter,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("html_insert_starter_button"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tayyor shablon HTML kodini kiritish")
            }
        }
    }
}

@Composable
private fun StepIdentityContent(
    draft: BuilderDraftState,
    onAppNameChange: (String) -> Unit,
    onPackageNameChange: (String) -> Unit,
    onVersionNameChange: (String) -> Unit,
    onVersionCodeChange: (String) -> Unit,
    onPickIcon: () -> Unit,
    onClearIcon: () -> Unit,
    onAccentHexChange: (String) -> Unit,
) {
    val pkgValid = ApkPackager.isValidPackageName(draft.packageName)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.icon_label), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramIconBadge(
                    appName = draft.appName.ifBlank { "Ilova" },
                    accentHex = draft.iconAccentHex,
                    iconUri = draft.iconUri,
                    size = 76.dp,
                    cornerRadius = 20.dp,
                )
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPickIcon,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("pick_icon_button"),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.pick_icon_btn))
                    }
                    if (draft.iconUri != null) {
                        OutlinedButton(onClick = onClearIcon, shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(R.string.auto_icon_btn))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Avto-icon rangi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ACCENT_SWATCHES.forEach { hex ->
                    ColorSwatchCircle(
                        hex = hex,
                        selected = draft.iconAccentHex.equals(hex, ignoreCase = true),
                        onClick = {
                            onAccentHexChange(hex)
                            onClearIcon()
                        },
                    )
                }
            }
        }
    }

    OutlinedTextField(
        value = draft.appName,
        onValueChange = onAppNameChange,
        label = { Text(stringResource(R.string.app_name_label)) },
        placeholder = { Text("Masalan: Mening Kitobim") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_name_input"),
    )

    OutlinedTextField(
        value = draft.packageName,
        onValueChange = onPackageNameChange,
        label = { Text(stringResource(R.string.package_name_label)) },
        singleLine = true,
        isError = draft.packageName.isNotEmpty() && !pkgValid,
        supportingText = {
            Text(
                text = if (pkgValid) {
                    "Yaroqli paket nomi (avtomatik moslandi)"
                } else {
                    "Masalan: com.mening.ilovam (kamida 2 qism, kichik lotin harflar)"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("package_name_input"),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = draft.versionName,
            onValueChange = onVersionNameChange,
            label = { Text(stringResource(R.string.version_name_label)) },
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("version_name_input"),
        )
        OutlinedTextField(
            value = draft.versionCodeText,
            onValueChange = onVersionCodeChange,
            label = { Text(stringResource(R.string.version_code_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag("version_code_input"),
        )
    }
}

@Composable
private fun StepScreenAndPermissionsContent(
    draft: BuilderDraftState,
    onOrientationChange: (ScreenOrientationMode) -> Unit,
    onBgColorHexChange: (String) -> Unit,
    onUpdatePermissions: ((ApkPermissionsConfig) -> ApkPermissionsConfig) -> Unit,
    onUpdateFeatures: ((BuilderDraftState) -> BuilderDraftState) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OrientationPreviewDevice(
                orientation = draft.orientation,
                appName = draft.appName,
                mode = draft.sourceMode,
                accentHex = draft.iconAccentHex,
                bgColorHex = draft.bgColorHex,
                iconUri = draft.iconUri,
                fullscreen = draft.fullscreen,
            )
        }
    }

    Text(stringResource(R.string.orientation_label), style = MaterialTheme.typography.titleMedium)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenOrientationMode.entries.forEach { mode ->
            val selected = draft.orientation == mode
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onOrientationChange(mode) }
                    .testTag("orientation_${mode.id}"),
                shape = MaterialTheme.shapes.medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = orientationIcon(mode),
                        contentDescription = mode.title,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = mode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.bg_color_label), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BG_SWATCHES.forEach { hex ->
                    ColorSwatchCircle(
                        hex = hex,
                        selected = draft.bgColorHex.equals(hex, ignoreCase = true),
                        onClick = { onBgColorHexChange(hex) },
                    )
                }
            }
        }
    }

    PermissionsAndFeaturesPanel(
        draft = draft,
        onUpdatePermissions = onUpdatePermissions,
        onUpdateFeatures = onUpdateFeatures,
    )
}

@Composable
private fun ColorSwatchCircle(
    hex: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val swatchColor = parseHexColor(hex)
    val isWhite = hex.equals("#FFFFFF", ignoreCase = true)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (isWhite) Color(0xFF0F172A) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun BuildingProgressView(
    progress: Float,
    stageTitle: String,
    appName: String,
    accentHex: String,
    iconUri: android.net.Uri?,
) {
    val animProgress by animateFloatAsState(targetValue = progress, label = "build_progress")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { animProgress },
                modifier = Modifier.size(124.dp),
                strokeWidth = 6.dp,
                color = ModeApkSuccess,
            )
            MonogramIconBadge(
                appName = appName,
                accentHex = accentHex,
                iconUri = iconUri,
                size = 84.dp,
                cornerRadius = 22.dp,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.building_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = stageTitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { animProgress },
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = ModeApkSuccess,
        )
        Spacer(Modifier.height(8.dp))
        Text("${(animProgress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ModeApkSuccess)
    }
}

@Composable
private fun BuildSuccessView(
    draft: BuilderDraftState,
    apkSizeBytes: Long,
    entryFile: String,
    bundledCount: Int,
    permCount: Int,
    fingerprint: String,
    durationMs: Long,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onBuildAnother: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(ModeApkSuccess.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ModeApkSuccess, modifier = Modifier.size(44.dp))
        }
        Text(stringResource(R.string.build_success_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Haqiqiy v2 imzolangan Android APK yaratildi",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonogramIconBadge(
                        appName = draft.appName,
                        accentHex = draft.iconAccentHex,
                        iconUri = draft.iconUri,
                        size = 56.dp,
                        cornerRadius = 15.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(draft.appName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            draft.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SummaryRow("Hajmi", FileShareHelper.formatBytes(apkSizeBytes))
                SummaryRow("Ekran yo'nalishi", "${draft.orientation.title} (${draft.orientation.subtitle})")
                SummaryRow("Yoqilgan ruxsatlar", "$permCount ta")
                SummaryRow("Asosiy fayl", entryFile)
                SummaryRow("Ichki fayllar soni", "$bundledCount ta")
                SummaryRow("Imzo (SHA-256)", fingerprint)
                SummaryRow("Yig'ish vaqti", "$durationMs ms")
            }
        }

        Button(
            onClick = onSave,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ModeApkSuccess, contentColor = Color(0xFF022C22)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_built_apk_button"),
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.save_apk_btn), fontWeight = FontWeight.Bold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("share_built_apk_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.share_apk_btn))
            }
            OutlinedButton(
                onClick = onBuildAnother,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Qayta sozlash")
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("back_to_studio_button"),
        ) {
            Text(stringResource(R.string.back_to_studio))
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BuildErrorView(
    message: String,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text("Xatolik yuz berdi", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onClose, shape = RoundedCornerShape(12.dp)) { Text("Yopish") }
            Button(onClick = onRetry, shape = RoundedCornerShape(12.dp)) { Text("Qayta urinish") }
        }
    }
}
