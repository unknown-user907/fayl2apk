package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import coil.compose.AsyncImage
import com.example.apk.ScreenOrientationMode
import com.example.apk.SourceMode
import com.example.data.BuildProjectEntity
import com.example.data.FileShareHelper
import com.example.ui.theme.ModeHtmlColor
import com.example.ui.theme.ModePdfColor
import com.example.ui.theme.ModeZipColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun sourceModeColor(mode: SourceMode): Color = when (mode) {
    SourceMode.HTML -> ModeHtmlColor
    SourceMode.ZIP -> ModeZipColor
    SourceMode.PDF -> ModePdfColor
}

fun sourceModeIcon(mode: SourceMode): ImageVector = when (mode) {
    SourceMode.HTML -> Icons.Filled.Code
    SourceMode.ZIP -> Icons.Filled.Archive
    SourceMode.PDF -> Icons.Filled.PictureAsPdf
}

fun orientationIcon(mode: ScreenOrientationMode): ImageVector = when (mode) {
    ScreenOrientationMode.AUTO -> Icons.Filled.ScreenRotation
    ScreenOrientationMode.PORTRAIT -> Icons.Filled.StayCurrentPortrait
    ScreenOrientationMode.LANDSCAPE -> Icons.Filled.StayCurrentLandscape
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF0D9488)): Color =
    try {
        Color(hex.toColorInt())
    } catch (_: Exception) {
        fallback
    }

@Composable
fun MonogramIconBadge(
    appName: String,
    accentHex: String,
    modifier: Modifier = Modifier,
    iconUri: Uri? = null,
    size: Dp = 52.dp,
    cornerRadius: Dp = 14.dp,
) {
    val accent = parseHexColor(accentHex)
    val darkEnd = Color(
        red = accent.red * 0.42f + 0.04f,
        green = accent.green * 0.42f + 0.06f,
        blue = accent.blue * 0.42f + 0.12f,
    )
    val words = appName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val initials = when {
        words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
        words.isNotEmpty() -> words[0].take(2).uppercase()
        else -> "AP"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(listOf(accent, darkEnd)))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (iconUri != null) {
            AsyncImage(
                model = iconUri,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
fun InfoBadgePill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = accent.copy(alpha = 0.14f),
        contentColor = accent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Interactive animated device frame previewing 9:16 portrait, 16:9 landscape, or Auto orientation
 * with the user's real app icon, title, background color, and fullscreen toggle.
 */
@Composable
fun OrientationPreviewDevice(
    orientation: ScreenOrientationMode,
    appName: String,
    mode: SourceMode,
    accentHex: String,
    bgColorHex: String,
    iconUri: Uri?,
    fullscreen: Boolean,
    modifier: Modifier = Modifier,
) {
    val targetWidth = when (orientation) {
        ScreenOrientationMode.PORTRAIT -> 112.dp
        ScreenOrientationMode.LANDSCAPE -> 218.dp
        ScreenOrientationMode.AUTO -> 156.dp
    }
    val targetHeight = when (orientation) {
        ScreenOrientationMode.PORTRAIT -> 196.dp
        ScreenOrientationMode.LANDSCAPE -> 124.dp
        ScreenOrientationMode.AUTO -> 156.dp
    }

    val width by animateDpAsState(targetValue = targetWidth, animationSpec = spring(dampingRatio = 0.72f), label = "pw")
    val height by animateDpAsState(targetValue = targetHeight, animationSpec = spring(dampingRatio = 0.72f), label = "ph")
    val screenBg = parseHexColor(bgColorHex, Color(0xFF0F172A))
    val modeTint = sourceModeColor(mode)
    val isLightBg = (screenBg.red * 0.299f + screenBg.green * 0.587f + screenBg.blue * 0.114f) > 0.65f
    val fgText = if (isLightBg) Color(0xFF0F172A) else Color(0xFFF1F5F9)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF020617))
                .border(2.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .padding(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(17.dp))
                    .background(screenBg),
            ) {
                // Status bar indicator when not fullscreen
                if (!fullscreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(fgText.copy(alpha = 0.35f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(fgText.copy(alpha = 0.35f)),
                        )
                    }
                }

                // Centered mini app preview
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MonogramIconBadge(
                        appName = appName.ifBlank { "Ilova" },
                        accentHex = accentHex,
                        iconUri = iconUri,
                        size = if (orientation == ScreenOrientationMode.LANDSCAPE) 38.dp else 46.dp,
                        cornerRadius = 12.dp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = appName.ifBlank { "Mening Ilovam" },
                        color = fgText,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = modeTint.copy(alpha = 0.22f),
                    ) {
                        Text(
                            text = "${mode.label} • ${orientation.title}",
                            color = modeTint,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                // Gesture pill when not fullscreen
                if (!fullscreen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .width(34.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(fgText.copy(alpha = 0.3f)),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (orientation) {
                ScreenOrientationMode.PORTRAIT -> "Telefon uchun vertikal (9:16) ko'rinish"
                ScreenOrientationMode.LANDSCAPE -> "O'yin va taqdimot uchun gorizontal (16:9)"
                ScreenOrientationMode.AUTO -> "Qurilma burilishiga qarab avtomatik moslashadi"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ProjectBuildCard(
    project: BuildProjectEntity,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onRebuild: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val mode = SourceMode.fromId(project.sourceMode)
    val orientation = ScreenOrientationMode.fromId(project.orientation)
    val modeTint = sourceModeColor(mode)
    val locale = LocalLocale.current.platformLocale
    val dateText = SimpleDateFormat("dd MMM, HH:mm", locale).format(Date(project.createdAt))

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MonogramIconBadge(
                    appName = project.appName,
                    accentHex = project.accentHex,
                    size = 50.dp,
                    cornerRadius = 14.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.appName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = project.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InfoBadgePill(text = mode.label, accent = modeTint)
                        InfoBadgePill(
                            text = orientation.title,
                            accent = MaterialTheme.colorScheme.primary,
                            icon = orientationIcon(orientation),
                        )
                        Text(
                            text = FileShareHelper.formatBytes(project.apkSizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "v${project.versionName} • $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSave,
                        modifier = Modifier.testTag("project_save_${project.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Faylga saqlash",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("project_share_${project.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Ulashish",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onRebuild,
                        modifier = Modifier.testTag("project_rebuild_${project.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Qayta yig'ish",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("project_delete_${project.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "O'chirish",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
