package com.shopmanager.app.ui.common

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.SnackbarData
import com.shopmanager.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * "كبسولة الحالة": بديل موحّد لكل Toast/Snackbar في التطبيق.
 *
 *   Flash.ok(ctx, "تم الحفظ")   Flash.err(ctx, "...")   Flash.info(ctx, "...")
 *   Flash.busy(ctx, "جارٍ التصدير…")  ثم  Flash.ok(ctx, "تم التصدير")  ← تتحوّل الكبسولة نفسها في مكانها
 *   Flash.saved()  حفظ تلقائي مصغّر      Flash.later(ctx, "نص")  تظهر بعد 380ms (الشاشة تُغلق بعد العملية)
 *
 * تُرسم عبر [FlashHost] الموضوع مرة واحدة في جذر التطبيق. أما كل `snackbarHost.showSnackbar(..)`
 * الموجودة في الشاشات فتتحول تلقائياً لكبسولات لأن [GlassSnackbarHost] يمرّرها إلى هنا (مع زر "تراجع").
 */
enum class FlashKind { OK, ERR, INFO, BUSY }

class FlashMessage internal constructor(
    val id: Long,
    val session: Long,
    val kind: FlashKind,
    val text: String,
    val mini: Boolean,
    val actionLabel: String?,
    val onAction: (() -> Unit)?,
    val onDismiss: (() -> Unit)?,
    val holdMs: Long? = null
)

object Flash {
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var counter = 0L

    internal var current by mutableStateOf<FlashMessage?>(null)
        private set

    fun ok(ctx: Context, text: String) = show(FlashKind.OK, text)
    fun err(ctx: Context, text: String) = show(FlashKind.ERR, text)
    fun info(ctx: Context, text: String) = show(FlashKind.INFO, text)
    fun busy(ctx: Context, text: String) = show(FlashKind.BUSY, text)
    fun ok(text: String) = show(FlashKind.OK, text)
    fun err(text: String) = show(FlashKind.ERR, text)
    fun info(text: String) = show(FlashKind.INFO, text)
    fun busy(text: String) = show(FlashKind.BUSY, text)

    /** يختار النوع من النص (خطأ/تعذر/فشل → ERR، تم… → OK، وإلا INFO). */
    fun auto(ctx: Context, text: String) = show(kindOf(text), text)
    fun auto(text: String) = show(kindOf(text), text)

    /** حفظ تلقائي: كبسولة صغيرة 1.3ث، تتجاهل إن كان خطأ أو busy ظاهراً. */
    fun saved(text: String = "تم الحفظ") {
        main.post {
            val c = current
            if (c != null && (c.kind == FlashKind.ERR || c.kind == FlashKind.BUSY)) return@post
            post(FlashKind.OK, text, mini = true, null, null, null)
        }
    }

    /** تُعرض بعد 380ms — للحالات التي تُغلق فيها الشاشة مباشرة بعد العملية. */
    fun later(ctx: Context, text: String, kind: FlashKind = kindOf(text)) {
        scope.launch { delay(380); show(kind, text) }
    }

    fun dismiss() { main.post { finish(current?.id) } }

    fun kindOf(text: String): FlashKind {
        val t = text.trim()
        val errWords = listOf("خطأ", "تعذر", "فشل", "لا يمكن", "غير صحيح", "غير صالح", "Error", "Failed")
        return when {
            errWords.any { t.startsWith(it) } -> FlashKind.ERR
            t.startsWith("تم") || t.contains("بنجاح") || t.startsWith("Done") || t.startsWith("Saved") -> FlashKind.OK
            else -> FlashKind.INFO
        }
    }

    /** جسر الـ Snackbar القديمة: كل رسائل الشاشات تمرّ من هنا. */
    internal fun fromSnackbar(data: SnackbarData) {
        val label = data.visuals.actionLabel
        post(
            kindOf(data.visuals.message), data.visuals.message, false, label,
            if (label != null) ({ data.performAction() }) else null,
            { data.dismiss() },
            (data.visuals as? TimedUndoVisuals)?.holdMs
        )
    }

    fun show(kind: FlashKind, text: String) {
        main.post { post(kind, text, false, null, null, null) }
    }

    private fun post(
        kind: FlashKind, text: String, mini: Boolean,
        actionLabel: String?, onAction: (() -> Unit)?, onDismiss: (() -> Unit)?,
        holdMs: Long? = null
    ) {
        val old = current
        // BUSY ظاهرة ثم ok/err → تتحوّل نفس الكبسولة (نفس session).
        val transform = old != null && old.kind == FlashKind.BUSY && kind != FlashKind.BUSY && !mini
        counter++
        val msg = FlashMessage(counter, if (transform) old!!.session else counter, kind, text, mini, actionLabel, onAction, onDismiss, holdMs)
        if (!transform) old?.onDismiss?.invoke()
        current = msg
    }

    internal fun finish(id: Long?) {
        val c = current ?: return
        if (id != null && c.id != id) return
        current = null
        c.onDismiss?.invoke()
    }
}


@Composable
fun FlashHost(modifier: Modifier = Modifier) {
    val msg = Flash.current
    val ctx = LocalContext.current
    val reduce = remember { 
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f }.getOrDefault(false)
    }
    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        if (msg != null) key(msg.session) { PillSession(msg, reduce) }
    }
}

@Composable
private fun PillSession(msg: FlashMessage, reduce: Boolean) {
    val view = LocalView.current
    val semantic = LocalSemanticColors.current
    val primary = MaterialTheme.colorScheme.primary
    fun tintOf(k: FlashKind) = when (k) { FlashKind.OK -> semantic.success; FlashKind.ERR -> semantic.danger; else -> primary }

    var shownKind by remember { mutableStateOf(msg.kind) }
    var shownText by remember { mutableStateOf(msg.text) }
    var iconKey by remember { mutableStateOf(0) }
    val appear = remember { Animatable(if (reduce) 1f else 0f) }   // 0..1 (يتجاوز 1 بالـ overshoot)
    val exit = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    val textAlpha = remember { Animatable(1f) }
    val textShift = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }

    LaunchedEffect(msg.id) {
        suspend fun hold() {
            val ms = msg.holdMs ?: when {
                msg.mini -> 1300L
                msg.kind == FlashKind.BUSY -> 40_000L
                msg.actionLabel != null -> 3500L
                msg.kind == FlashKind.ERR -> 4000L
                else -> 2500L
            }
            delay(ms)
            if (reduce) { Flash.finish(msg.id); return }
            exit.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.normalMs))
            Flash.finish(msg.id)
        }
        if (first) {
            first = false
            haptic(view, msg.kind, msg.mini)
            if (!reduce) appear.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.emphasizedMs, easing = com.shopmanager.app.data.performance.MotionSpecs.claudeEasing))
            hold()
        } else {
            // تحوّل داخل نفس الكبسولة
            haptic(view, msg.kind, msg.mini)
            shownKind = msg.kind
            iconKey++
            if (reduce) { shownText = msg.text; hold(); return@LaunchedEffect }
            coroutineScope {
                launch {
                    pop.animateTo(1.08f, tween(com.shopmanager.app.data.performance.MotionSpecs.fastMs))
                    pop.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.normalMs, easing = com.shopmanager.app.data.performance.MotionSpecs.claudeEasing))
                }
                launch {
                    launch { textAlpha.animateTo(0f, tween(com.shopmanager.app.data.performance.MotionSpecs.fastMs)) }
                    textShift.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.fastMs))      // يخرج لأسفل
                    shownText = msg.text
                    textShift.snapTo(-1f)                      // يدخل من فوق
                    launch { textAlpha.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.normalMs)) }
                    textShift.animateTo(0f, tween(com.shopmanager.app.data.performance.MotionSpecs.normalMs))
                }
            }
            hold()
        }
    }

    val tint = tintOf(shownKind)
    val surface = MaterialTheme.colorScheme.surface
    val bg = tint.copy(alpha = 0.11f).compositeOver(surface)
    val shape = RoundedCornerShape(26.dp)
    val a = appear.value
    val ex = exit.value
    val dyDp = (22f * (1f - a)) - 18f * ex
    val sc = (0.82f + 0.18f * a).let { if (ex > 0f) it + (0.9f - it) * ex else it } * pop.value
    val alphaAll = (a.coerceIn(0f, 1f)) * (1f - ex)
    val iconSize = if (msg.mini) 18.dp else 24.dp

    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                translationY = dyDp * density
                scaleX = sc; scaleY = sc
                alpha = alphaAll
            }
            .shadow(10.dp, shape)
            .background(bg, shape)
            .border(BorderStroke(1.dp, tint.copy(alpha = 0.33f)), shape)
            .widthIn(min = if (msg.mini) 0.dp else 170.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Flash.finish(msg.id) }
            .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = shownText }
            .padding(horizontal = 16.dp, vertical = if (msg.mini) 8.dp else 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusIcon(shownKind, tint, iconSize, animate = !reduce, startDelayMs = if (iconKey == 0) 110 else 0, restartKey = iconKey, shake = !msg.mini)
            Spacer(Modifier.width(if (msg.mini) 8.dp else 10.dp))
            Text(
                shownText,
                modifier = Modifier
                    .graphicsLayer { translationY = textShift.value * 10f * density }
                    .alpha(textAlpha.value),
                style = TextStyle(
                    fontSize = if (msg.mini) 13.sp else 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDirection = TextDirection.Content
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            msg.actionLabel?.let { label ->
                TextButton(onClick = { msg.onAction?.invoke(); Flash.finish(msg.id) }) {
                    Text(label, color = tint, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun haptic(view: android.view.View, kind: FlashKind, mini: Boolean) {
    if (mini || kind == FlashKind.BUSY || kind == FlashKind.INFO) return
    // performHapticFeedback يحترم إعداد "ردود الفعل اللمسية" في النظام تلقائياً.
    val c = when {
        kind == FlashKind.OK && Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.CONFIRM
        kind == FlashKind.ERR && Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.REJECT
        kind == FlashKind.OK -> HapticFeedbackConstants.VIRTUAL_KEY
        else -> HapticFeedbackConstants.LONG_PRESS
    }
    runCatching { view.performHapticFeedback(c) }
}

/** الأيقونة المتحركة (ترسم نفسها بالكود): دوران / صح / تعجب / i. */
@Composable
fun StatusIcon(
    kind: FlashKind,
    color: Color,
    size: Dp = 24.dp,
    animate: Boolean = true,
    startDelayMs: Int = 0,
    restartKey: Int = 0,
    shake: Boolean = true,
    modifier: Modifier = Modifier
) {
    val draw = remember(restartKey, kind) { Animatable(if (animate) 0f else 1f) }
    val iconScale = remember(restartKey, kind) { Animatable(if (animate && kind != FlashKind.BUSY) 0.4f else 1f) }
    val shakeP = remember(restartKey, kind) { Animatable(if (animate && kind == FlashKind.ERR && shake) 0f else 1f) }
    val rot = remember { Animatable(0f) }

    LaunchedEffect(kind, restartKey, animate) {
        if (kind == FlashKind.BUSY) {
            if (!animate) return@LaunchedEffect
            while (true) { rot.animateTo(rot.value + 360f, tween(com.shopmanager.app.data.performance.MotionSpecs.spinnerMs, easing = LinearEasing)) }
        } else if (animate) {
            if (startDelayMs > 0) delay(startDelayMs.toLong())
            coroutineScope {
                launch { draw.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.emphasizedMs, easing = com.shopmanager.app.data.performance.MotionSpecs.claudeEasing)) }
                launch { iconScale.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.emphasizedMs, easing = com.shopmanager.app.data.performance.MotionSpecs.claudeEasing)) }
                if (kind == FlashKind.ERR && shake) launch { shakeP.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.emphasizedMs, easing = LinearEasing)) }
            }
        }
    }

    Canvas(modifier.size(size).graphicsLayer {
        scaleX = iconScale.value; scaleY = iconScale.value
        if (kind == FlashKind.ERR && shakeP.value < 1f) {
            val t = shakeP.value
            translationX = (4f * density) * (1f - t) * sin(t * 4f * 2f * PI.toFloat())
        }
    }) {
        val sw = 2.2.dp.toPx()
        val inset = sw / 2f
        val d = this.size.minDimension
        val arcSize = Size(d - sw, d - sw)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        if (kind == FlashKind.BUSY) {
            drawCircle(color.copy(alpha = 0.2f), radius = (d - sw) / 2f, style = stroke)
            drawArc(color, startAngle = rot.value - 90f, sweepAngle = 250f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            return@Canvas
        }
        val p = draw.value
        val ringP = (p / 0.55f).coerceIn(0f, 1f)
        val glyphP = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
        drawArc(color, startAngle = -90f, sweepAngle = 360f * ringP, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        fun pt(x: Float, y: Float) = Offset(x * d, y * d)
        when (kind) {
            FlashKind.OK -> {
                val path = Path().apply {
                    moveTo(pt(0.29f, 0.52f).x, pt(0.29f, 0.52f).y)
                    lineTo(pt(0.44f, 0.67f).x, pt(0.44f, 0.67f).y)
                    lineTo(pt(0.72f, 0.36f).x, pt(0.72f, 0.36f).y)
                }
                val pm = PathMeasure().apply { setPath(path, false) }
                val seg = Path()
                pm.getSegment(0f, pm.length * glyphP, seg, true)
                drawPath(seg, color, style = stroke)
            }
            FlashKind.ERR -> {
                val c = color.copy(alpha = glyphP)
                drawLine(c, pt(0.5f, 0.28f), pt(0.5f, 0.56f), sw, StrokeCap.Round)
                drawLine(c, pt(0.5f, 0.71f), pt(0.5f, 0.711f), sw, StrokeCap.Round)
            }
            else -> {
                val c = color.copy(alpha = glyphP)
                drawLine(c, pt(0.5f, 0.29f), pt(0.5f, 0.291f), sw, StrokeCap.Round)
                drawLine(c, pt(0.5f, 0.45f), pt(0.5f, 0.72f), sw, StrokeCap.Round)
            }
        }
    }
}

/** يهزّ نافذة/عنصر عند خطأ إدخال (للنوافذ Dialog): Flash.shake(view). */
fun Flash.shake(view: android.view.View) {
    val px = 8f * view.resources.displayMetrics.density
    view.animate().cancel()
    view.animate().translationX(px).setDuration(50).withEndAction {
        view.animate().translationX(-px).setDuration(80).withEndAction {
            view.animate().translationX(px / 2).setDuration(70).withEndAction {
                view.animate().translationX(0f).setDuration(60).start()
            }.start()
        }.start()
    }.start()
}
