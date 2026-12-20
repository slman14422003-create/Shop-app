package com.shopmanager.app.ui.theme

import androidx.compose.material3.ColorScheme
import com.shopmanager.app.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/** هوية لونية كاملة للسيمة: درجة اللون الأساسية، تشبّعها، ودرجتا اللونين الثانوي والثالث. */
class ThemeTones(val hue: Float, val sat: Float, val secondaryHue: Float, val tertiaryHue: Float)

private fun hsl(h: Float, s: Float, l: Float): Color {
    val sat = s.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * sat
    val hp = (((h % 360f) + 360f) % 360f) / 60f
    val x = c * (1f - abs(hp % 2f - 1f))
    val (r1, g1, b1) = when {
        hp < 1f -> Triple(c, x, 0f)
        hp < 2f -> Triple(x, c, 0f)
        hp < 3f -> Triple(0f, c, x)
        hp < 4f -> Triple(0f, x, c)
        hp < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c / 2f
    return Color(
        (r1 + m).coerceIn(0f, 1f),
        (g1 + m).coerceIn(0f, 1f),
        (b1 + m).coerceIn(0f, 1f)
    )
}

/** سيمات جاهزة (فاتح وداكن لكل واحدة). CLASSIC = التصميم الحالي بدون أي تغيير. كل سيمة لها لوحة كاملة بهويتها. */
enum class AppColorTheme(
    val label: String,
    val light: Color,
    val dark: Color,
    val splashMarkRes: Int,
    val tones: ThemeTones
) {
    CLASSIC("كلاسيك", ClaudeOrangeLight, ClaudeOrangeDark, R.drawable.ic_splash_mark, ThemeTones(20f, 0.10f, 20f, 20f)),
    OCEAN("أزرق", Color(0xFF1747B8), Color(0xFF4C86F5), R.drawable.ic_splash_mark_blue, ThemeTones(222f, 0.78f, 200f, 255f)),
    EMERALD("أخضر", Color(0xFF0F7F4D), Color(0xFF34C47F), R.drawable.ic_splash_mark_green, ThemeTones(156f, 0.55f, 130f, 190f)),
    VIOLET("بنفسجي", Color(0xFF5B34C4), Color(0xFF9B7DFF), R.drawable.ic_splash_mark_violet, ThemeTones(262f, 0.52f, 285f, 320f)),
    ROSE("وردي", Color(0xFFB82A55), Color(0xFFFF6B93), R.drawable.ic_splash_mark_rose, ThemeTones(342f, 0.50f, 12f, 310f)),
    AMBER("كهرماني", Color(0xFFA86F08), Color(0xFFEDB03D), R.drawable.ic_splash_mark_amber, ThemeTones(38f, 0.55f, 22f, 60f)),
    TEAL("فيروزي", Color(0xFF0B7A87), Color(0xFF3CC6D3), R.drawable.ic_splash_mark_teal, ThemeTones(186f, 0.62f, 165f, 210f)),
    GRAPHITE("رمادي", Color(0xFF454C5A), Color(0xFFA3AAB8), R.drawable.ic_splash_mark_graphite, ThemeTones(215f, 0.14f, 200f, 230f));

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
    val t = theme.tones
    val s = t.sat

    // سلّم الأسطح: [خلفية، منخفض، حاوية، عالٍ، الأعلى، variant] — أعمق وأغنى من السابق، ولكل سيمة صبغتها الكاملة
    val l = when {
        dark && amoled -> floatArrayOf(0f, 0.028f, 0.048f, 0.070f, 0.095f, 0.085f)
        dark -> floatArrayOf(0.035f, 0.055f, 0.080f, 0.108f, 0.138f, 0.125f)
        else -> floatArrayOf(0.968f, 0.958f, 0.944f, 0.926f, 0.905f, 0.915f)
    }
    val sSurf = if (dark) s else s * 0.85f
    fun surf(i: Int) = hsl(t.hue, sSurf, l[i])

    val bg = if (amoled) background else surf(0)
    val lowest = when {
        amoled -> surfaceContainerLowest
        dark -> hsl(t.hue, sSurf, 0.022f)
        else -> hsl(t.hue, sSurf, 0.985f)
    }

    val onPrimaryC = if (dark) Color(0xFF0A0A0E) else Color.White
    return copy(
        primary = accent,
        onPrimary = onPrimaryC,
        primaryContainer = if (dark) hsl(t.hue, s * 0.80f, 0.22f) else hsl(t.hue, s * 0.85f, 0.90f),
        onPrimaryContainer = if (dark) hsl(t.hue, s * 0.90f, 0.88f) else hsl(t.hue, s, 0.18f),
        secondary = if (dark) hsl(t.secondaryHue, s * 0.60f, 0.68f) else hsl(t.secondaryHue, s * 0.60f, 0.36f),
        onSecondary = onPrimaryC,
        secondaryContainer = if (dark) hsl(t.secondaryHue, s * 0.50f, 0.20f) else hsl(t.secondaryHue, s * 0.60f, 0.90f),
        onSecondaryContainer = if (dark) hsl(t.secondaryHue, s * 0.60f, 0.86f) else hsl(t.secondaryHue, s * 0.80f, 0.16f),
        tertiary = if (dark) hsl(t.tertiaryHue, s * 0.65f, 0.70f) else hsl(t.tertiaryHue, s * 0.65f, 0.38f),
        onTertiary = onPrimaryC,
        tertiaryContainer = if (dark) hsl(t.tertiaryHue, s * 0.50f, 0.20f) else hsl(t.tertiaryHue, s * 0.60f, 0.90f),
        onTertiaryContainer = if (dark) hsl(t.tertiaryHue, s * 0.60f, 0.86f) else hsl(t.tertiaryHue, s * 0.80f, 0.16f),
        surfaceTint = accent,
        background = bg,
        surface = bg,
        surfaceDim = if (amoled) bg else if (dark) surf(0) else hsl(t.hue, sSurf, 0.90f),
        surfaceBright = if (dark) surf(4) else hsl(t.hue, sSurf, 0.99f),
        surfaceVariant = surf(5),
        onSurfaceVariant = if (dark) hsl(t.hue, s * 0.30f, 0.74f) else hsl(t.hue, s * 0.35f, 0.32f),
        surfaceContainerLowest = lowest,
        surfaceContainerLow = surf(1),
        surfaceContainer = surf(2),
        surfaceContainerHigh = surf(3),
        surfaceContainerHighest = surf(4),
        outline = if (dark) hsl(t.hue, s * 0.35f, 0.42f) else hsl(t.hue, s * 0.30f, 0.52f),
        outlineVariant = if (dark) hsl(t.hue, s * 0.50f, 0.20f) else hsl(t.hue, s * 0.45f, 0.84f),
    )
}
