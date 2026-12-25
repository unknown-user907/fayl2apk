package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ModeApkSuccess
import com.example.ui.theme.ModeHtmlColor
import com.example.ui.theme.ModePdfColor
import com.example.ui.theme.ModeZipColor
import com.example.ui.theme.PolicyWarning

@Composable
fun GuideScreen(
    certFingerprint: String,
    totalBuilds: Int,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.guide_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Google Play qoidalari, xavfsizlik va APK yig'ish sirlari",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Direct answer card for Google Play question
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(ModeApkSuccess.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = ModeApkSuccess,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.guide_play_question),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Ha, bu ilovaning o'zi Google Play siyosatlariga moslab qurilgan. Biroq moderatsiyadan oson o'tish uchun quyidagilarni biling:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    PolicyPointRow(
                        icon = Icons.Filled.CheckCircle,
                        color = ModeApkSuccess,
                        text = "Keng xotira ruxsatlari (READ/WRITE_EXTERNAL_STORAGE, READ_MEDIA_*) yo'q — faqat xavfsiz SAF va Photo Picker ishlatiladi.",
                    )
                    PolicyPointRow(
                        icon = Icons.Filled.CheckCircle,
                        color = ModeApkSuccess,
                        text = "REQUEST_INSTALL_PACKAGES ruxsati olinmagan — APK fayl saqlanadi yoki ulashiladi, yashirin o'rnatilmaydi.",
                    )
                    PolicyPointRow(
                        icon = Icons.Filled.CheckCircle,
                        color = ModeApkSuccess,
                        text = "Serverdan tashqi kod yuklash (Dynamic Code Loading) yo'q — hammasi oflayn va cheksiz ishlaydi.",
                    )
                    PolicyPointRow(
                        icon = Icons.Filled.WarningAmber,
                        color = PolicyWarning,
                        text = "Yaratilgan APK lar Google Play ga to'g'ridan-to'g'ri emas (Play .aab formatini talab qiladi), balki darslik, oflayn o'yin, test va do'stlar bilan ulashish uchun ideal.",
                    )
                    PolicyPointRow(
                        icon = Icons.Filled.Info,
                        color = MaterialTheme.colorScheme.secondary,
                        text = "Play Store tavsifida bu ilova ta'lim va dasturchilar uchun oflayn qadoqlash vositasi ekanini aniq ko'rsating.",
                    )
                }
            }
        }

        // Local Signing Certificate Info
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Qurilmadagi Imzo Kaliti (RSA-2048)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = "SHA-256 qisqa iz: $certFingerprint",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Imzo sxemasi: v1 (JAR) + v2 (APK Signature Scheme) • 4-baytli zipalign",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Yig'ilgan APK lar: $totalBuilds ta • Target SDK 36 • Min API 24 (Android 7.0+)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Tips per file format
        item {
            Text(
                text = "Fayl formatlari bo'yicha maslahatlar",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item {
            FormatTipCard(
                icon = Icons.Filled.Code,
                accent = ModeHtmlColor,
                title = "HTML fayllar (.html)",
                body = "CSS va JavaScript bitta fayl ichiga yozilgan bo'lsa eng yaxshi ishlaydi. Mobil ekranlar uchun <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"> tegini qo'shishni unutmang.",
            )
        }
        item {
            FormatTipCard(
                icon = Icons.Filled.Archive,
                accent = ModeZipColor,
                title = "ZIP arxivlar (.zip)",
                body = "Ildiz papkada index.html bo'lsa avtomatik ochiladi. Agar hamma fayllar bitta umumiy papka ichiga arxivlangan bo'lsa ham, Fayl2APK uni o'zi aniqlab to'g'rilaydi.",
            )
        }
        item {
            FormatTipCard(
                icon = Icons.Filled.PictureAsPdf,
                accent = ModePdfColor,
                title = "PDF hujjatlar (.pdf)",
                body = "Har qanday kitob yoki darslik native Android PdfRenderer orqali tiniq ko'rsatiladi. Gorizontal slaydlarga 16:9, kitoblar uchun 9:16 yoki Avto rejimni tanlang.",
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun PolicyPointRow(
    icon: ImageVector,
    color: Color,
    text: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FormatTipCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
