package com.shopmanager.app.ui.theme

import androidx.compose.material3.ColorScheme
import com.shopmanager.app.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** سيمات جاهزة (فاتح وداكن لكل واحدة) بلون أساسي مختلف. CLASSIC = التصميم الحالي بدون أي تغيير. */
enum class AppColorTheme(val label: String, val light: Color, val dark: Color, val splashMarkRes: Int) {
    CLASSIC("كلاسيك", ClaudeOrangeLight, ClaudeOrangeDark, R.drawable.ic_splash_mark),
    OCEAN("أزرق", Color(0xFF2F6FDB), Color(0xFF6AA2FF), R.drawable.ic_splash_mark_blue),
    EMERALD("أخضر", Color(0xFF1E9E63), Color(0xFF4CCB8D), R.drawable.ic_splash_mark_green),
    VIOLET("بنفسجي", Color(0xFF7B4BDB), Color(0xFFA98BFF), R.drawable.ic_splash_mark_violet),
    ROSE("وردي", Color(0xFFD6406A), Color(0xFFFF7A9C), R.drawable.ic_splash_mark_rose),
    AMBER("كهرماني", Color(0xFFC98A12), Color(0xFFF0B84A), R.drawable.ic_splash_mark_amber),
    TEAL("فيروزي", Color(0xFF1597A5), Color(0xFF4FD0DC), R.drawable.ic_splash_mark_teal),
    GRAPHITE("رمادي", Color(0xFF5B6270), Color(0xFFB4BAC6), R.drawable.ic_splash_mark_graphite);

    fun accent(dark: Boolean): Color = if (dark) this.dark else light
}

/** حالة عامة قابلة للمراقبة: تُضبط عند الإقلاع من الإعدادات وتتغير فوراً من شاشة الإعدادات. */
object AppColorThemeState {
    var current by mutableStateOf(AppColorTheme.CLASSIC)
}

val LocalThemeAccent = staticCompositionLocalOf { ClaudeOrangeLight }

internal fun ColorScheme.withAppTheme(theme: AppColorTheme, dark: Boolean, amoled: Boolean): ColorScheme {
    if (theme == AppColorTheme.CLASSIC) return this
    val accent = theme.accent(dark)
    // «نبضة» لون السيمة: الأسود يبقى أسود لكن بصبغة واضحة من اللون، وتشتد درجة الصبغة مع ارتفاع طبقة السطح
    val k = if (dark) floatArrayOf(0.07f, 0.09f, 0.12f, 0.15f, 0.18f) else floatArrayOf(0.05f, 0.07f, 0.09f, 0.12f, 0.15f)
    fun t(c: Color, f: Float) = lerp(c, accent, f)
    return copy(
        primary = accent,
        onPrimary = if (dark) Color(0xFF101010) else Color.White,
        primaryContainer = lerp(surfaceContainerHigh, accent, if (dark) 0.34f else 0.22f),
        onPrimaryContainer = if (dark) lerp(accent, Color.White, 0.55f) else lerp(accent, Color.Black, 0.45f),
        secondary = lerp(secondary, accent, 0.45f),
        secondaryContainer = t(secondaryContainer, 0.22f),
        tertiary = lerp(tertiary, accent, 0.25f),
        surfaceTint = accent,
        background = if (amoled) background else t(background, k[0] * 0.8f),
        surface = if (amoled) surface else t(surface, k[0] * 0.8f),
        surfaceVariant = t(surfaceVariant, k[3]),
        surfaceContainerLowest = if (amoled) surfaceContainerLowest else t(surfaceContainerLowest, k[0] * 0.6f),
        surfaceContainerLow = t(surfaceContainerLow, k[1]),
        surfaceContainer = t(surfaceContainer, k[2]),
        surfaceContainerHigh = t(surfaceContainerHigh, k[3]),
        surfaceContainerHighest = t(surfaceContainerHighest, k[4]),
        outline = t(outline, 0.30f),
        outlineVariant = t(outlineVariant, if (dark) 0.35f else 0.28f),
    )
}
