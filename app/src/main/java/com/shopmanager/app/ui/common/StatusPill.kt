package com.shopmanager.app.ui.common

import com.shopmanager.app.data.performance.MotionSpecs
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.os.Build
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import kotlin.math.roundToInt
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

    /** جلسة كبسولة ضُغط فيها "تراجع": رسالة النتيجة التالية تتحوّل داخل نفس الكبسولة. */
    internal var restoredSession = -1L

    private class Queued(
        val kind: FlashKind, val text: String, val actionLabel: String?,
        val onAction: (() -> Unit)?, val onDismiss: (() -> Unit)?, val holdMs: Long?
    )
    private var queued: Queued? = null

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
        // نافذة "تراجع" ما زالت مفتوحة: لا نستبدلها برسالة عادية (كانت تُلغي التراجع قبل أوانه)؛
        // الرسالة العادية تنتظر دورها بعد انتهاء النافذة، والمصغّرة (حفظ تلقائي) تُهمل.
        if (old != null && old.actionLabel != null && actionLabel == null && old.session != restoredSession) {
            if (!mini) queued = Queued(kind, text, null, onAction, onDismiss, holdMs)
            return
        }
        // BUSY ظاهرة ثم ok/err، أو "تراجع" ضُغط ثم نتيجته → تتحوّل نفس الكبسولة (نفس session).
        val transform = old != null && !mini && kind != FlashKind.BUSY &&
            (old.kind == FlashKind.BUSY || (old.session == restoredSession && actionLabel == null))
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
        val q = queued
        if (q != null) {
            queued = null
            post(q.kind, q.text, false, q.actionLabel, q.onAction, q.onDismiss, q.holdMs)
        }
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
    val cs = MaterialTheme.colorScheme
    val primary = cs.primary
    val accent = appAccent()
    fun tintOf(k: FlashKind) = when (k) { FlashKind.OK -> semantic.success; FlashKind.ERR -> semantic.danger; else -> primary }

    var shownKind by remember { mutableStateOf(msg.kind) }
    var shownText by remember { mutableStateOf(msg.text) }
    var iconKey by remember { mutableStateOf(0) }
    var undoDone by remember { mutableStateOf(false) }
    val appear = remember { Animatable(if (reduce) 1f else 0f) }   // 0 = نقطة .. 1 = كبسولة كاملة
    val exit = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    val textAlpha = remember { Animatable(1f) }
    val textShift = remember { Animatable(0f) }
    val ring = remember { Animatable(1f) }
    val flash = remember { Animatable(if (reduce) 0f else 1f) }
    var first by remember { mutableStateOf(true) }
    val latestMsg by rememberUpdatedState(msg)

    LaunchedEffect(Unit) {
        if (!reduce) { delay(MotionSpecs.overlayMs.toLong()); flash.animateTo(0f, tween(MotionSpecs.burstMs, easing = MotionSpecs.claudeEasing)) }
    }

    LaunchedEffect(msg.id) {
        suspend fun hold() {
            val ms = msg.holdMs ?: when {
                msg.mini -> 1300L
                msg.kind == FlashKind.BUSY -> 40_000L
                msg.actionLabel != null -> UNDO_WINDOW_MS
                msg.kind == FlashKind.ERR -> 4000L
                else -> 2500L
            }
            if (msg.actionLabel != null && !reduce) {
                coroutineScope {
                    launch {
                        ring.snapTo(1f)
                        ring.animateTo(0f, tween(ms.toInt(), easing = LinearEasing))
                    }
                    delay(ms)
                }
            } else delay(ms)
            if (undoDone) return   // بعد "تراجع" تتولّى الخروج عملية منفصلة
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

    // بعد الضغط على "تراجع": تبقى الكبسولة لحظة تؤكد الاسترجاع ثم تنكمش عائدة لنقطة.
    LaunchedEffect(undoDone) {
        if (!undoDone) return@LaunchedEffect
        delay(1400)
        if (latestMsg.id == msg.id) {
            if (!reduce) exit.animateTo(1f, tween(com.shopmanager.app.data.performance.MotionSpecs.normalMs))
            Flash.finish(msg.id)
        }
    }

    val isUndo = msg.actionLabel != null && !undoDone
    val tint = tintOf(shownKind)
    val surface = cs.surface
    val bg = if (isUndo) cs.surfaceContainerHigh else tint.copy(alpha = 0.11f).compositeOver(surface)
    val borderBase = if (isUndo) accent.copy(alpha = 0.35f) else tint.copy(alpha = 0.33f)
    val borderColor = lerp(borderBase, accent, flash.value * 0.9f)
    val shape = RoundedCornerShape(26.dp)
    val a = appear.value
    val ex = exit.value
    val dyDp = (22f * (1f - a)) - 18f * ex
    val sc = (0.9f + 0.1f * a.coerceIn(0f, 1f)).let { if (ex > 0f) it + (0.92f - it) * ex else it } * pop.value
    val alphaAll = (a * 4f).coerceIn(0f, 1f) * (1f - ex * ex)
    val widthProgress = { (appear.value.coerceIn(0f, 1f)) * (1f - exit.value) }
    val contentAlpha = ((a.coerceIn(0f, 1f) * (1f - ex)) - 0.35f).coerceAtLeast(0f) / 0.65f
    val iconSize = if (msg.mini) 18.dp else 24.dp

    val onUndoClick: () -> Unit = {
        if (!undoDone) {
            undoDone = true
            Flash.restoredSession = msg.session
            haptic(view, FlashKind.OK, false)
            shownKind = FlashKind.OK
            shownText = "تم التراجع"
            iconKey++
            msg.onAction?.invoke()
        }
    }

    val iconContent: @Composable () -> Unit = {
        if (isUndo && msg.text.contains("حذف") && shownKind == FlashKind.OK) {
            TrashToCheck(tint = tint, danger = semantic.danger, size = iconSize, animate = !reduce)
        } else {
            StatusIcon(shownKind, tint, iconSize, animate = !reduce, startDelayMs = if (iconKey == 0) 110 else 0, restartKey = iconKey, shake = !msg.mini)
        }
    }
    val labelContent: @Composable () -> Unit = {
        Text(
            shownText,
            modifier = Modifier
                .widthIn(max = 230.dp)
                .graphicsLayer { translationY = textShift.value * 10f * density }
                .alpha(textAlpha.value),
            style = TextStyle(
                fontSize = if (msg.mini) 13.sp else 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                textDirection = TextDirection.Content
            ),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }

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
            .border(BorderStroke(1.dp, borderColor), shape)
            .clip(shape)
            .morphWidth(widthProgress, 48.dp)
            .widthIn(min = if (msg.mini) 0.dp else 170.dp)
            .then(
                if (msg.actionLabel == null) {
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Flash.finish(msg.id) }
                } else Modifier
            )
            .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = shownText }
            .padding(
                start = if (isUndo) 6.dp else 16.dp,
                end = 16.dp,
                top = if (msg.mini) 8.dp else if (isUndo) 6.dp else 12.dp,
                bottom = if (msg.mini) 8.dp else if (isUndo) 6.dp else 12.dp
            )
    ) {
        Row(
            Modifier.graphicsLayer { alpha = contentAlpha },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isUndo) {
                UndoRingButton(progress = { ring.value }, accent = accent, track = cs.onSurface.copy(alpha = 0.14f), onClick = onUndoClick)
                Spacer(Modifier.width(10.dp))
                labelContent()
                Spacer(Modifier.width(10.dp))
                iconContent()
            } else {
                iconContent()
                Spacer(Modifier.width(if (msg.mini) 8.dp else 10.dp))
                labelContent()
            }
        }
    }
}

/** عرض الكبسولة يتمدّد من نقطة صغيرة إلى عرضها الكامل (ويعود لنقطة عند الخروج). */
private fun Modifier.morphWidth(progress: () -> Float, dot: Dp): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val d = minOf(dot.roundToPx(), p.width)
    val w = (d + (p.width - d) * progress().coerceIn(0f, 1f)).roundToInt()
    layout(w, p.height) { p.place((w - p.width) / 2, 0) }
}

/** زر "تراجع" دائري حوله حلقة عدّ تنازلي تفرغ خلال نافذة التراجع. */
@Composable
private fun UndoRingButton(progress: () -> Float, accent: Color, track: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = "تراجع", role = Role.Button, onClick = onClick)
            .drawBehind {
                val sw = 2.5.dp.toPx()
                val arcSize = Size(size.width - sw, size.height - sw)
                drawArc(track, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = Offset(sw / 2f, sw / 2f), size = arcSize, style = Stroke(width = sw))
                drawArc(accent, startAngle = -90f, sweepAngle = 360f * progress().coerceIn(0f, 1f), useCenter = false, topLeft = Offset(sw / 2f, sw / 2f), size = arcSize, style = Stroke(width = sw, cap = StrokeCap.Round))
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "تراجع", tint = accent, modifier = Modifier.size(17.dp))
        }
    }
}

/** سلة تهتز ثم تتحول إلى علامة صح (تأكيد الحذف). */
@Composable
private fun TrashToCheck(tint: Color, danger: Color, size: Dp, animate: Boolean) {
    val rot = remember { Animatable(0f) }
    var done by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        delay(MotionSpecs.normalMs.toLong())
        for (target in listOf(-16f, 14f, -9f, 5f, 0f)) rot.animateTo(target, tween(MotionSpecs.fastMs / 2, easing = MotionSpecs.standardEasing))
        delay(MotionSpecs.fastMs.toLong())
        done = true
    }
    if (!done) {
        Icon(Icons.Default.Delete, contentDescription = null, tint = danger, modifier = Modifier.size(size).graphicsLayer { rotationZ = rot.value })
    } else {
        StatusIcon(FlashKind.OK, tint, size, animate = true)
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
