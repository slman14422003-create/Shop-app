package com.shopmanager.app.ui.common

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.allowsRichMotion
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.PerformanceTier
import com.shopmanager.app.ui.theme.LocalSemanticColors

@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    if (!LocalPerformanceTier.current.allowsRichMotion) {
        // LOW: لا نوابض ولا تحجيم، لكن يبقى تأكيد اللمس: خفوت قصير (75ms) يُقرأ في مرحلة الرسم فقط.
        val pressed by interactionSource.collectIsPressedAsState()
        val a = animateFloatAsState(
            targetValue = if (pressed) 0.72f else 1f,
            animationSpec = tween(MotionSpecs.fastMs, easing = MotionSpecs.claudeEasing),
            label = "pressAlphaLow"
        )
        return this.graphicsLayer {
            alpha = a.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    }
    val scale = remember { Animatable(1f) }
    val target = MotionSpecs.pressScale()
    val spec = MotionSpecs.quickSpring<Float>()
    LaunchedEffect(interactionSource, target) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> scale.animateTo(target, spec)
                is PressInteraction.Release, is PressInteraction.Cancel -> scale.animateTo(1f, spec)
            }
        }
    }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * true أثناء تشغيل انتقال شاشات (المدخل الحالي في المكدس ليس RESUMED بعد).
 * يُقرأ داخل graphicsLayer/drawBehind فقط، فلا يُعاد تركيب أي بطاقة عند تبدّله.
 */
val LocalNavMotionActive = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

@Composable
fun AnimatedAmount(
    amount: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = appAmountStyle(AppAmountRowSize),
    color: Color = Color.Unspecified,
    suffix: String = "",
    maxLines: Int = 1,
    format: (Double) -> String = { Formatters.number(it) }
) {
    RollingNumberText(
        text = format(amount),
        value = amount,
        modifier = modifier,
        style = style.tabular(),
        color = color,
        suffix = suffix,
        maxLines = maxLines
    )
}

private class RollingState(var text: String, var value: Double) {
    var previous by mutableStateOf<String?>(null)
    var up = true
}

/**
 * عداد يتدحرج: الخانات المتغيّرة فقط تنزلق رأسياً (للأعلى عند الزيادة). أول عرض بلا حركة، وفي السكون
 * نص عادي واحد بلا أي طبقات. الأرقام دائماً LTR. LOW و reduceMotion: تغيير فوري.
 */
@Composable
fun RollingNumberText(
    text: String,
    value: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    suffix: String = "",
    maxLines: Int = 1
) {
    val enabled = LocalPerformanceTier.current.allowsRichMotion && !MotionSpecs.reduceMotion()
    val state = remember { RollingState(text, value) }
    val progress = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(text) }
    LaunchedEffect(text, enabled) {
        // نص يحوي حروفاً (وحدات عربية) لا يُجزّأ حتى لا ينكسر اتصال الحروف.
        val canRoll = enabled && text != state.text && text.none { it.isLetter() } && state.text.none { it.isLetter() }
        if (canRoll) {
            progress.snapTo(0f)
            state.up = value >= state.value
            state.previous = state.text
        } else {
            state.previous = null
        }
        state.text = text
        state.value = value
        shown = text
        if (canRoll) {
            progress.animateTo(1f, tween(MotionSpecs.normalMs, easing = MotionSpecs.claudeEasing))
            state.previous = null
        }
    }
    val previous = state.previous
    val display = if (enabled) shown else text
    if (previous == null || !enabled) {
        Text(display + suffix, modifier, color = color, style = style, fontWeight = fontWeight, maxLines = maxLines, softWrap = false)
        return
    }
    Row(modifier.clearAndSetSemantics { contentDescription = display + suffix }) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.clipToBounds()) {
                display.forEachIndexed { i, c ->
                    val old = previous.getOrNull(previous.length - display.length + i)
                    if (old == c) {
                        Text(c.toString(), color = color, style = style, fontWeight = fontWeight, maxLines = 1)
                    } else {
                        Box {
                            Text(
                                c.toString(),
                                Modifier.graphicsLayer {
                                    translationY = (1f - progress.value) * size.height * (if (state.up) 1f else -1f)
                                },
                                color = color, style = style, fontWeight = fontWeight, maxLines = 1
                            )
                            if (old != null) {
                                Text(
                                    old.toString(),
                                    Modifier.graphicsLayer {
                                        translationY = progress.value * size.height * (if (state.up) -1f else 1f)
                                    },
                                    color = color, style = style, fontWeight = fontWeight, maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        if (suffix.isNotEmpty()) {
            Text(suffix, color = color, style = style, fontWeight = fontWeight, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun AnimatedCheckmark(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    color: Color = LocalSemanticColors.current.success
) {
    val high = LocalPerformanceTier.current.allowsRichMotion && !MotionSpecs.reduceMotion()
    val progress = remember { Animatable(if (high) 0f else 1f) }
    LaunchedEffect(high) {
        if (high) progress.animateTo(1f, tween(MotionSpecs.emphasizedMs, easing = MotionSpecs.claudeEasing))
    }
    Canvas(modifier.size(size)) {
        val p = progress.value
        val stroke = this.size.minDimension * 0.11f
        val inset = stroke / 2f
        val arcSweep = 360f * (p / 0.6f).coerceIn(0f, 1f)
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = arcSweep,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val w = this.size.width
        val h = this.size.height
        val a = Offset(w * 0.28f, h * 0.52f)
        val b = Offset(w * 0.45f, h * 0.68f)
        val c = Offset(w * 0.73f, h * 0.36f)
        val t = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
        if (t > 0f) {
            val firstLeg = (t / 0.4f).coerceIn(0f, 1f)
            val secondLeg = ((t - 0.4f) / 0.6f).coerceIn(0f, 1f)
            drawLine(color, a, Offset(a.x + (b.x - a.x) * firstLeg, a.y + (b.y - a.y) * firstLeg), stroke, StrokeCap.Round)
            if (secondLeg > 0f) {
                drawLine(color, b, Offset(b.x + (c.x - b.x) * secondLeg, b.y + (c.y - b.y) * secondLeg), stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    strokeWidth: Dp = 3.dp,
    color: Color = LocalSemanticColors.current.success,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    val high = LocalPerformanceTier.current.allowsRichMotion
    val animated = remember { Animatable(if (high) 0f else progress) }
    val entranceMs = MotionSpecs.entranceMillis()
    LaunchedEffect(progress, high) {
        if (high) animated.animateTo(progress, tween(entranceMs, easing = MotionSpecs.claudeEasing))
        else animated.snapTo(progress)
    }
    Canvas(modifier.size(size)) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(trackColor, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        drawArc(
            color, -90f, 360f * animated.value.coerceIn(0f, 1f), false,
            Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun SkeletonCrossfade(
    loading: Boolean,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    if (!LocalPerformanceTier.current.allowsRichMotion) {
        if (loading) skeleton() else content()
    } else {
        Crossfade(
            targetState = loading,
            animationSpec = MotionSpecs.contentTween(),
            label = "skeletonCrossfade"
        ) { isLoading -> if (isLoading) skeleton() else content() }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** العميل الذي فُتحت شاشته أخيراً؛ يُضبط في [safeNavigate] قبل الانتقال (انظر personSharedBounds). */
object SharedPersonSelection {
    var id: String? by androidx.compose.runtime.mutableStateOf(null)
}

/** عنصر مشترك (الاسم أو الصورة) بين صف العميل وشاشة تفاصيله. LOW و reduceMotion: بلا انتقال مشترك. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.personSharedBounds(personId: String, part: String): Modifier {
    if (!LocalPerformanceTier.current.allowsRichMotion || MotionSpecs.reduceMotion()) return this
    // العنصر المشترك فقط للعميل الذي فُتحت شاشته: كل صف في القائمة كان يحمل عنصرين مشتركين
    // (تتبّع حدود + قياس مزدوج داخل LookaheadScope) فيثقل التمرير والتركيب. derivedStateOf يعيد
    // تركيب الصفين المعنيين فقط عند تغيّر الاختيار، لا كل القائمة.
    val active by remember(personId) { androidx.compose.runtime.derivedStateOf { SharedPersonSelection.id == personId } }
    if (!active) return this
    val shared = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalNavAnimatedScope.current ?: return this
    val duration = MotionSpecs.navPushMillis()
    return with(shared) {
        this@personSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "person_${part}_$personId"),
            animatedVisibilityScope = visibility,
            boundsTransform = BoundsTransform { _, _ -> tween(duration, easing = MotionSpecs.navEasing) }
        )
    }
}
