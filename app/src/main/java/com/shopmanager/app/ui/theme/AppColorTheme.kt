package com.shopmanager.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** سيمات جاهزة (فاتح وداكن لكل واحدة) بلون أساسي مختلف. CLASSIC = التصميم الحالي بدون أي تغيير. */
enum class AppColorTheme(val label: String, val light: Color, val dark: Color) {
    CLASSIC("كلاسيك", ClaudeOrangeLight, ClaudeOrangeDark),
    OCEAN("أزرق", Color(0xFF2F6FDB), Color(0xFF6AA2FF)),
    EMERALD("أخضر", Color(0xFF1E9E63), Color(0xFF4CCB8D)),
    VIOLET("بنفسجي", Color(0xFF7B4BDB), Color(0xFFA98BFF)),
    ROSE("وردي", Color(0xFFD6406A), Color(0xFFFF7A9C)),
    AMBER("كهرماني", Color(0xFFC98A12), Color(0xFFF0B84A)),
    TEAL("فيروزي", Color(0xFF1597A5), Color(0xFF4FD0DC)),
    GRAPHITE("رمادي", Color(0xFF5B6270), Color(0xFFB4BAC6));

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
    val k = if (dark) 0.07f else 0.05f
    fun t(c: Color, f: Float = k) = lerp(c, accent, f)
    return copy(
        primary = accent,
        onPrimary = if (dark) Color(0xFF101010) else Color.White,
        primaryContainer = lerp(surfaceContainerHigh, accent, if (dark) 0.28f else 0.16f),
        onPrimaryContainer = if (dark) lerp(accent, Color.White, 0.55f) else lerp(accent, Color.Black, 0.45f),
        secondaryContainer = t(secondaryContainer, 0.14f),
        surfaceTint = accent,
        background = if (amoled) background else t(background, k * 0.6f),
        surface = if (amoled) surface else t(surface, k * 0.6f),
        surfaceContainerLowest = if (amoled) surfaceContainerLowest else t(surfaceContainerLowest, k * 0.5f),
        surfaceContainerLow = t(surfaceContainerLow),
        surfaceContainer = t(surfaceContainer),
        surfaceContainerHigh = t(surfaceContainerHigh),
        surfaceContainerHighest = t(surfaceContainerHighest),
    )
}
