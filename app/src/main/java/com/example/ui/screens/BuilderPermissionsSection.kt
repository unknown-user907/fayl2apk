package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.apk.ApkPermissionsConfig
import com.example.apk.SourceMode
import com.example.ui.BuilderDraftState

@Composable
fun PermissionsAndFeaturesPanel(
    draft: BuilderDraftState,
    onUpdatePermissions: ((ApkPermissionsConfig) -> ApkPermissionsConfig) -> Unit,
    onUpdateFeatures: ((BuilderDraftState) -> BuilderDraftState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Real Android Manifest Permissions Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Android Ruxsatlari",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = "${draft.permissions.enabledCount()} / 6",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Faqat yoqilgan ruxsatlar APK AndroidManifest.xml ichiga yoziladi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                PermissionRow(
                    icon = Icons.Filled.Wifi,
                    accent = Color(0xFF0EA5E9),
                    title = "Internet",
                    desc = "API, shrift va onlayn resurslar uchun",
                    code = "INTERNET",
                    checked = draft.permissions.internet,
                    testTag = "perm_internet",
                    onCheckedChange = { v -> onUpdatePermissions { it.copy(internet = v) } },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    icon = Icons.Filled.CameraAlt,
                    accent = Color(0xFFF97316),
                    title = "Kamera",
                    desc = "Foto, QR skaner va WebRTC uchun",
                    code = "CAMERA",
                    checked = draft.permissions.camera,
                    testTag = "perm_camera",
                    onCheckedChange = { v -> onUpdatePermissions { it.copy(camera = v) } },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    icon = Icons.Filled.Mic,
                    accent = Color(0xFFEC4899),
                    title = "Mikrofon",
                    desc = "Ovoz yozish va audio qo'ng'iroqlar uchun",
                    code = "RECORD_AUDIO",
                    checked = draft.permissions.audio,
                    testTag = "perm_audio",
                    onCheckedChange = { v -> onUpdatePermissions { it.copy(audio = v) } },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    icon = Icons.Filled.LocationOn,
                    accent = Color(0xFF10B981),
                    title = "Geolokatsiya (GPS)",
                    desc = "Xarita va joylashuv aniqlash uchun",
                    code = "ACCESS_FINE_LOCATION",
                    checked = draft.permissions.location,
                    testTag = "perm_location",
                    onCheckedChange = { v -> onUpdatePermissions { it.copy(location = v) } },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    icon = Icons.Filled.Vibration,
                    accent = Color(0xFF8B5CF6),
                    title = "Vibratsiya",
                    desc = "O'yinlar va navigator.vibrate() uchun",
                    code = "VIBRATE",
                    checked = draft.permissions.vibrate,
                    testTag = "perm_vibrate",
                    onCheckedChange = { v -> onUpdatePermissions { it.copy(vibrate = v) } },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    icon = Icons.Filled.Notifications,
                    accent = Color(0xFFF59E0B),
                    title = "Bildirishnomalar",
                    desc = "Android 13+ xabarnomalar ruxsati",
                    code = "POST_NOTIFICATIONS",
                    checked = draft.permissions.notifications,
                    testTag = "perm_notifications",
                    onCheckedChange = { v -> onUpdatePermissions { it.copy(notifications = v) } },
                )
            }
        }

        // AppMint-style Functional Toggles Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Ilova funksiyalari",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                FeatureSwitchRow(
                    label = "Splash ekran (Kirish oynasi)",
                    checked = draft.splashEnabled,
                    testTag = "feat_splash",
                    onCheckedChange = { v -> onUpdateFeatures { it.copy(splashEnabled = v) } },
                )
                FeatureSwitchRow(
                    label = "To'liq ekran (Fullscreen)",
                    checked = draft.fullscreen,
                    testTag = "feat_fullscreen",
                    onCheckedChange = { v -> onUpdateFeatures { it.copy(fullscreen = v) } },
                )
                FeatureSwitchRow(
                    label = "Yaqinlashtirish (Pinch Zoom)",
                    checked = draft.zoomEnabled,
                    testTag = "feat_zoom",
                    onCheckedChange = { v -> onUpdateFeatures { it.copy(zoomEnabled = v) } },
                )
                FeatureSwitchRow(
                    label = "Ekranni o'chirmaslik",
                    checked = draft.keepScreenOn,
                    testTag = "feat_keep_on",
                    onCheckedChange = { v -> onUpdateFeatures { it.copy(keepScreenOn = v) } },
                )
                FeatureSwitchRow(
                    label = "Skrinshotni bloklash (FLAG_SECURE)",
                    checked = draft.blockScreenshots,
                    testTag = "feat_secure",
                    onCheckedChange = { v -> onUpdateFeatures { it.copy(blockScreenshots = v) } },
                )
                FeatureSwitchRow(
                    label = "Chiqishni tasdiqlash dialogi",
                    checked = draft.exitConfirm,
                    testTag = "feat_exit_confirm",
                    onCheckedChange = { v -> onUpdateFeatures { it.copy(exitConfirm = v) } },
                )

                if (draft.sourceMode != SourceMode.PDF) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    Text(
                        text = "Veb-ilova (HTML / ZIP) sozlamalari",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    FeatureSwitchRow(
                        label = "JavaScript yoqilgan",
                        checked = draft.jsEnabled,
                        testTag = "feat_js",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(jsEnabled = v) } },
                    )
                    FeatureSwitchRow(
                        label = "Yuklanish chizig'i (Progress Bar)",
                        checked = draft.showProgressBar,
                        testTag = "feat_progress",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(showProgressBar = v) } },
                    )
                    FeatureSwitchRow(
                        label = "Tortib yangilash (Pull-to-Refresh)",
                        checked = draft.pullToRefresh,
                        testTag = "feat_refresh",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(pullToRefresh = v) } },
                    )
                    FeatureSwitchRow(
                        label = "Fayl yuklash (File Upload)",
                        checked = draft.enableUploads,
                        testTag = "feat_uploads",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(enableUploads = v) } },
                    )
                    FeatureSwitchRow(
                        label = "Fayl yuklab olish (Downloads)",
                        checked = draft.enableDownloads,
                        testTag = "feat_downloads",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(enableDownloads = v) } },
                    )
                    FeatureSwitchRow(
                        label = "Tashqi havolalarni ochish",
                        checked = draft.allowExternalLinks,
                        testTag = "feat_external",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(allowExternalLinks = v) } },
                    )
                    FeatureSwitchRow(
                        label = "Kompyuter (Desktop) rejimi",
                        checked = draft.desktopMode,
                        testTag = "feat_desktop",
                        onCheckedChange = { v -> onUpdateFeatures { it.copy(desktopMode = v) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    desc: String,
    code: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = code,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun FeatureSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
