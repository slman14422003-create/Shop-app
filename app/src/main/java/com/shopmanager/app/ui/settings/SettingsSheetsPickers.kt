package com.shopmanager.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Language
import com.shopmanager.app.ui.common.AppLanguage
import com.shopmanager.app.ui.common.Lang
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.shopmanager.app.data.performance.PerformanceMode
import com.shopmanager.app.ui.theme.AppThemeMode
import com.shopmanager.app.ui.theme.AppColorTheme
import com.shopmanager.app.ui.theme.LocalIsDarkTheme
import com.shopmanager.app.ui.common.AppIcon
import com.shopmanager.app.ui.common.AppIconManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun ThemeModeSheet(
    current: AppThemeMode,
    onPick: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSheet(title = "وضع الألوان", onDismiss = onDismiss) { close ->
        SettingsGroup {
            AppThemeMode.entries.forEach { mode ->
                selectItem(
                    icon = when (mode) {
                        AppThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                        AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                        AppThemeMode.DARK -> Icons.Outlined.DarkMode
                        AppThemeMode.AMOLED -> Icons.Outlined.Contrast
                    },
                    title = when (mode) {
                        AppThemeMode.SYSTEM -> "حسب النظام"
                        AppThemeMode.LIGHT -> "فاتح"
                        AppThemeMode.DARK -> "داكن"
                        AppThemeMode.AMOLED -> "أسود AMOLED"
                    },
                    selected = current == mode,
                    onClick = {
                        onPick(mode)
                        close()
                    }
                )
            }
        }
    }
}

@Composable
internal fun PerformanceModeSheet(
    current: PerformanceMode,
    recheckTick: Int,
    onPick: (PerformanceMode) -> Unit,
    onRecheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    SettingsSheet(title = "الأداء", onDismiss = onDismiss) { close ->
        SettingsFootnote(
            "مرتفع: أنيميشن أكثر وظلال ورموز متحركة. منخفض: إيقاف التأثيرات والاكتفاء بانتقالات بسيطة. تلقائي: يختار التطبيق وحده ما يناسب جهازك (قوي، متوسط، أو ضعيف)، وينزل بالتأثيرات تلقائياً عند توفير الطاقة أو إذا لاحظ تقطعاً في الحركة."
        )
        SettingsGroup {
            listOf(
                PerformanceMode.AUTO to "تلقائي (يضبط نفسه حسب الجهاز)",
                PerformanceMode.HIGH to "مرتفع (كل التأثيرات)",
                PerformanceMode.LOW to "منخفض (بدون تأثيرات، للأجهزة القديمة)"
            ).forEach { (mode, label) ->
                selectItem(
                    title = label,
                    selected = current == mode,
                    onClick = {
                        onPick(mode)
                            close()
                    }
                )
            }
        }
        if (current == PerformanceMode.AUTO) {
            val deviceInfo = remember(recheckTick) {
                com.shopmanager.app.data.performance.DevicePerformance.currentDeviceInfo(context)
            }
            val deviceText = "الجهاز الحالي: ${deviceInfo.totalRamMb} MB رام، ${deviceInfo.cores} أنوية" +
                (if (deviceInfo.osFlaggedLowRam) " — مصنّف من النظام كجهاز منخفض الموارد" else "") +
                (if (deviceInfo.weakGpu) " — معالج رسوميات ضعيف/قديم" else "") +
                (if (deviceInfo.weakMemoryClass) " — ذاكرة تطبيق محدودة (${deviceInfo.memoryClassMb}MB)" else "")
            SettingsGroup {
                item(
                    icon = Icons.Outlined.Refresh,
                    title = "إعادة فحص أداء الجهاز",
                    subtitle = deviceText,
                    onClick = {
                        onRecheck()
                    }
                )
            }
        }
    }
}

@Composable
internal fun LanguageSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = AppLanguage.current
    SettingsSheet(title = "اختر اللغة", onDismiss = onDismiss) { close ->
        SettingsGroup {
            Lang.entries.forEach { lang ->
                selectItem(
                    icon = Icons.Outlined.Language,
                    title = lang.nativeName,
                    selected = current == lang,
                    onClick = {
                        AppLanguage.set(context, lang)
                        close()
                    }
                )
            }
        }
    }
}

@Composable
internal fun ColorThemeSheet(
    current: AppColorTheme,
    onPick: (AppColorTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val dark = LocalIsDarkTheme.current
    SettingsSheet(title = "السمة", onDismiss = onDismiss) { _ ->
        Text(
            "اللون الأساسي للتطبيق (الأزرار والمفاتيح والتحديدات) مع خلفيات فاتحة وداكنة منسّقة معه.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        AppColorTheme.entries.chunked(4).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowItems.forEach { theme ->
                    val selected = theme == current
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(72.dp).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onPick(theme) }
                    ) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(theme.accent(dark))
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(theme.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun AppIconSheet(
    current: AppIcon,
    onPick: (AppIcon) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSheet(title = "أيقونة التطبيق", onDismiss = onDismiss) { _ ->
        Text(
            "قد يتأخر ظهور الأيقونة الجديدة في الشاشة الرئيسية بضع ثوانٍ، وبعض الأجهزة تحتاج إعادة فتح الشاشة الرئيسية.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        AppIcon.entries.chunked(4).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowItems.forEach { icon ->
                    val selected = icon == current
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(72.dp).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onPick(icon) }
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Image(
                                painter = painterResource(icon.previewRes),
                                contentDescription = icon.label,
                                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(14.dp))
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(14.dp))
                                        else Modifier
                                    )
                            )
                            if (selected) Box(
                                Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(14.dp)) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(icon.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
