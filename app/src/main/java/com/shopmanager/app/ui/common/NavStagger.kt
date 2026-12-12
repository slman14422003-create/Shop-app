package com.shopmanager.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.allowsRichMotion

/**
 * ظهور تدريجي لمحتوى شاشة مدفوعة بعد أن تبدأ بالانزلاق: يتأخر [MotionSpecs.navStaggerDelayMs]
 * ثم [MotionSpecs.navStaggerStepMs] لكل [index] (حتى [MotionSpecs.navStaggerMax])، ويرتفع 14dp
 * مع التلاشي بنفس منحنى التنقل. يعمل مرة واحدة لكل شاشة (لا يُعاد عند الرجوع إليها).
 * LOW وreduceMotion: بلا أي تأثير. طبقة رسم واحدة فقط (graphicsLayer) بلا إعادة تركيب.
 */
@Composable
fun Modifier.navStagger(index: Int): Modifier {
    if (!LocalPerformanceTier.current.allowsRichMotion || MotionSpecs.reduceMotion()) return this
    val played = rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played.value) 1f else 0f) }
    val step = index.coerceIn(0, MotionSpecs.navStaggerMax)
    LaunchedEffect(Unit) {
        if (!played.value) {
            progress.animateTo(
                1f,
                tween(
                    durationMillis = MotionSpecs.navContentMs,
                    delayMillis = MotionSpecs.navStaggerDelayMs + step * MotionSpecs.navStaggerStepMs,
                    easing = MotionSpecs.navEasing
                )
            )
            played.value = true
        }
    }
    val risePx = with(LocalDensity.current) { 14.dp.toPx() }
    return this.graphicsLayer {
        // ModulateAlpha: بلا طبقة خارج الشاشة (offscreen) لكامل الشاشة أثناء الانزلاق = أخف بكثير على القوائم.
        compositingStrategy = CompositingStrategy.ModulateAlpha
        val p = progress.value
        alpha = p
        translationY = (1f - p) * risePx
    }
}
