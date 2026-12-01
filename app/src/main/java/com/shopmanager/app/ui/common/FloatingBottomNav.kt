package com.shopmanager.app.ui.common

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.PerformanceTier
import com.shopmanager.app.data.performance.allowsRichMotion
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import com.shopmanager.app.ui.common.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.shopmanager.app.ui.theme.LocalSemanticColors
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.collectDelayedPressedAsState
import com.shopmanager.app.data.performance.glowBehind
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The floating pill's actual on-screen height (including its own top/
 * bottom margins), in dp — 0.dp when it isn't showing at all.
 *
 * WHY THIS EXISTS: once [FloatingBottomNav] became a true overlay drawn on
 * top of the page (see MainActivity) instead of a Scaffold `bottomBar`
 * slot, screens underneath stopped automatically getting bottom clearance
 * for it — Scaffold used to hand that clearance out for free via its
 * `padding`. Anything a screen anchors to its own bottom edge (a
 * FloatingActionButton, a list's last row) now needs to know how tall the
 * pill floating on top of it actually is, so it can pad itself clear of it
 * instead of being covered.
 *
 * Deliberately measured at runtime (via `Modifier.onSizeChanged` on the
 * real composable in MainActivity) and threaded down through this
 * CompositionLocal, rather than hard-coded as a fixed dp guess: the pill's
 * true height depends on the device's gesture/navigation-bar inset (which
 * varies by device/OS) plus its own content padding — a guessed constant
 * would drift out of sync the moment either changes and quietly reopen
 * this exact bug. Screens that read it should still add their own small
 * extra gap on top (see DebtsScreen/MaterialsScreen) so content doesn't
 * sit flush against the pill.
 */
val LocalFloatingBottomNavHeight = compositionLocalOf { 0.dp }

/**
 * BUG FIXED ("رسالة تم الحذف/السداد تظهر تحت الشريط السفلي"): every
 * screen's own `Scaffold(snackbarHost = { SnackbarHost(snackbarHost) })`
 * places that host at the true bottom edge of the screen's content — the
 * same edge [FloatingBottomNav] floats over. Since the nav pill is drawn
 * *after* (see MainActivity's Box: NavHost first, [FloatingBottomNav]
 * layered on top of it), it visually sits in front of a plain
 * `SnackbarHost`, hiding the exact "تم الحذف"/"تم السداد" confirmation
 * the person needs to see right after deleting/settling something. Every
 * screen with a snackbar (Debts/PersonDetail/Materials/MaterialCatalog/
 * Notes) should call this instead of `SnackbarHost` directly: it pads the
 * host up by [LocalFloatingBottomNavHeight] (plus a small extra gap) so
 * it always lands above the floating pill — and by exactly 0.dp extra
 * when the pill isn't showing, so nothing shifts on screens/states where
 * there's no pill to clear.
 *
 * REDESIGN ("مربع حوار تم حذف المادة او الدين بكل التطبيق بدو اعادة تنسيق
 * بشكل كامل"): every one of those "تم حذف المادة"/"تم حذف الدين" (and every
 * other "تم ..."/"خطأ ...") confirmation across the app renders through
 * this single shared host, so restyling it here is what restyles all of
 * them at once. It used to fall through to the plain default Material
 * `Snackbar` — a dark, low-contrast bar that didn't match the rest of the
 * app's own flat "glass" card language (see GlassAlertDialog, GlassCard).
 * Now it renders as [GlassSnackbar]: the same opaque, rounded, bordered
 * surface used everywhere else in the app, with a status icon (a green
 * check for a "تم ..." success message, a red outline for a "خطأ ..."
 * failure one) so the result of a delete/edit/add reads at a glance
 * instead of just as an unstyled line of text.
 */
@Composable
fun GlassSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    // كل رسائل التطبيق (حذف/إضافة/تعديل/خطأ + زر تراجع) تُعرض الآن في كبسولة الحالة العائمة
    // أعلى الشاشة ([FlashHost]) بدل الـ Snackbar السفلية.
    val current = hostState.currentSnackbarData
    LaunchedEffect(current) { current?.let { Flash.fromSnackbar(it) } }
}

/**
 * نافذة نتيجة مصغّرة: كبسولة بعرض المحتوى فقط (لا تمتد على عرض الشاشة)، ارتفاع ~40dp، في منتصف
 * الأسفل فوق الشريط السفلي — أقرب موضع للإبهام وأبعد عن عناصر القائمة وحقل البحث. الضغط عليها يغلقها فوراً.
 */
@Composable
private fun GlassSnackbar(data: SnackbarData) {
    val isError = data.visuals.message.startsWith("خطأ")
    val semantic = LocalSemanticColors.current
    val accent = if (isError) semantic.danger else semantic.success

    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Surface(
            onClick = { data.dismiss() },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp
        ) {
            Row(
                Modifier
                    .heightIn(min = 40.dp)
                    .padding(start = 14.dp, end = if (data.visuals.actionLabel != null) 4.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isError) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                } else {
                    AnimatedCheckmark(size = 18.dp, color = accent)
                }
                Text(
                    data.visuals.message,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
                data.visuals.actionLabel?.let { label ->
                    TextButton(
                        onClick = { data.performAction() },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/**
 * Describes a floating circular action (quick-add, save). Kept as data so the bar can render every
 * one of them with the same glass-circle look.
 */
data class QuickAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit
)

// ───────────────────────── مساعدات الشريط السفلي ─────────────────────────

/**
 * إخفاء الشريط عند التمرير لأسفل وإظهاره عند التمرير لأعلى (كل المستويات).
 * تُجمع مسافة التمرير بالاتجاه نفسه قبل اتخاذ القرار لمنع الوميض؛ تغيّر الاتجاه يصفّر المجموع.
 */
@Stable
class BottomBarScrollState(private val hideDistancePx: Float, private val showDistancePx: Float) {
    var hidden by mutableStateOf(false)

    private var accumulated = 0f

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (dy == 0f) return Offset.Zero
            if (dy.sign != accumulated.sign) accumulated = 0f
            accumulated += dy
            if (accumulated <= -hideDistancePx) {
                hidden = true
                accumulated = 0f
            } else if (accumulated >= showDistancePx) {
                hidden = false
                accumulated = 0f
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberBottomBarScrollState(): BottomBarScrollState {
    val density = LocalDensity.current
    return remember(density) {
        with(density) { BottomBarScrollState(32.dp.toPx(), 20.dp.toPx()) }
    }
}

/** سجل "اضغط التبويب المحدد للعودة لأعلى القائمة": كل صفحة تسجّل دالتها عبر [RegisterScrollToTop]. */
@Stable
class TabScrollToTop {
    private val handlers = mutableMapOf<Int, () -> Unit>()
    fun register(page: Int, action: () -> Unit) { handlers[page] = action }
    fun unregister(page: Int) { handlers.remove(page) }
    fun scroll(page: Int) { handlers[page]?.invoke() }
}

val LocalTabScrollToTop = staticCompositionLocalOf<TabScrollToTop?> { null }

@Composable
fun RegisterScrollToTop(page: Int, state: LazyListState) {
    val registry = LocalTabScrollToTop.current ?: return
    val scope = rememberCoroutineScope()
    DisposableEffect(registry, page, state) {
        registry.register(page) { scope.launch { state.animateScrollToItem(0) } }
        onDispose { registry.unregister(page) }
    }
}

// ───────────────────────── الشريط السفلي بأسلوب iPhone ─────────────────────────

data class BottomNavTab(
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val label: String,
    val page: Int,
    /** true: تُعرض الشارة نقطة صغيرة فقط (الدردشة) بدل الرقم. */
    val dotBadge: Boolean = false
)

private val BottomNavTabs = listOf(
    BottomNavTab(Icons.Outlined.Home, Icons.Filled.Home, "الرئيسية", 0),
    BottomNavTab(Icons.Outlined.AttachMoney, Icons.Filled.AttachMoney, "الديون", 1),
    BottomNavTab(Icons.Outlined.Inventory2, Icons.Filled.Inventory2, "المواد", 2),
    BottomNavTab(Icons.Outlined.Forum, Icons.Filled.Forum, "الدردشة", 3, dotBadge = true)
)

private val BarHeight = 60.dp
private val BarHairline = 0.5.dp
private val BadgeRed = Color(0xFFFF3B30)
private val ActionSlotWidth = 60.dp
private const val ActiveTabWeight = 2.3f

/** رقم التبويب تحت نقطة اللمس أفقياً حسب أوزان العرض الحالية (النشط أعرض). */
private fun tabIndexAt(x: Float, width: Float, rtl: Boolean, selectedIndex: Int): Int {
    val count = BottomNavTabs.size
    val from = (if (rtl) width - x else x).coerceIn(0f, width)
    val total = (count - 1) + ActiveTabWeight
    var acc = 0f
    for (i in 0 until count) {
        acc += (if (i == selectedIndex) ActiveTabWeight else 1f) / total * width
        if (from <= acc) return i
    }
    return count - 1
}

/**
 * شريط التنقل السفلي: كبسولة واحدة تضم كل شيء.
 * - التبويب النشط وحده يعرض الأيقونة + الاسم داخل خلفية مدوّرة ناعمة؛ غير النشطة أيقونات فقط.
 * - زر الإضافة ([quickAction]) مدمج داخل نفس الكبسولة عند الطرف، بنفس ارتفاعها، يفصله فاصل عمودي رفيع،
 *   وتتغير أيقونته ووظيفته حسب التبويب النشط (ويختفي بحركة ناعمة إن لم يكن للتبويب إجراء).
 * - الشارات ([badges]) في الزاوية العلوية للأيقونة صغيرة ولا تغطي مركزها؛ الدردشة نقطة فقط،
 *   وغيرها الرقم الفعلي (9+ عند التجاوز).
 * - السحب الأفقي على الشريط يبدّل التبويب، والضغط على التبويب المحدد ينادي [onReselect].
 * - يطفو فوق منطقة إيماءات النظام ويحترم الحواف الآمنة (Safe Area) جانبياً وسفلياً.
 * - [hidden]: ينزلق الشريط خارج الشاشة دون تغيير حجمه في التخطيط.
 */
@Composable
fun AppBottomBar(
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badges: Map<Int, Int> = emptyMap(),
    quickAction: QuickAction? = null,
    onReselect: (Int) -> Unit = {},
    hidden: Boolean = false
) {
    val reduce = MotionSpecs.reduceMotion()
    val hide = animateFloatAsState(
        targetValue = if (hidden) 1f else 0f,
        animationSpec = if (reduce) snap() else MotionSpecs.contentTween(),
        label = "bottomBarHide"
    )
    var lastQuick by remember { mutableStateOf<QuickAction?>(null) }
    LaunchedEffect(quickAction) { if (quickAction != null) lastQuick = quickAction }
    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val sizeSpec: FiniteAnimationSpec<IntSize> = if (reduce) snap() else MotionSpecs.contentTween()
    val fadeSpec: FiniteAnimationSpec<Float> = if (reduce) snap() else MotionSpecs.contentTween()

    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                // يُقرأ في مرحلة الرسم فقط؛ يزيح الشريط بحجمه + هامش النظام السفلي.
                translationY = (size.height + 24.dp.toPx()) * hide.value
            }
            .windowInsetsPadding(safeInsets)
            .padding(start = AppScreenPadding, end = AppScreenPadding, top = 8.dp, bottom = 12.dp)
    ) {
        val cs = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(BarHeight / 2)
        Row(
            Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .clip(shape)
                .background(cs.surfaceContainerHigh)
                .border(BarHairline, cs.outlineVariant, shape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabsRow(
                selectedPage = selectedPage,
                onSelectPage = onSelectPage,
                onReselect = onReselect,
                badges = badges,
                modifier = Modifier.weight(1f)
            )
            AnimatedVisibility(
                visible = quickAction != null,
                enter = fadeIn(fadeSpec) + expandHorizontally(sizeSpec),
                exit = fadeOut(fadeSpec) + shrinkHorizontally(sizeSpec)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(cs.outlineVariant)
                    )
                    lastQuick?.let { CapsuleAction(it) }
                }
            }
        }
    }
}

@Composable
private fun BottomTabsRow(
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    onReselect: (Int) -> Unit,
    badges: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    val reduce = MotionSpecs.reduceMotion()
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val selectedIndex = BottomNavTabs.indexOfFirst { it.page == selectedPage }.coerceAtLeast(0)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelectPage)

    Row(
        modifier
            .fillMaxHeight()
            .padding(horizontal = 5.dp)
            .pointerInput(rtl) {
                var hover = -1
                detectHorizontalDragGestures(
                    onDragStart = { hover = currentSelected },
                    onDragEnd = {
                        if (hover >= 0 && hover != currentSelected) currentOnSelect(BottomNavTabs[hover].page)
                    },
                    onDragCancel = { hover = -1 },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val idx = tabIndexAt(change.position.x, size.width.toFloat(), rtl, currentSelected)
                        if (idx != hover) {
                            hover = idx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavTabs.forEach { tab ->
            val selected = selectedPage == tab.page
            val tabWeight by animateFloatAsState(
                targetValue = if (selected) ActiveTabWeight else 1f,
                animationSpec = if (reduce) snap() else MotionSpecs.contentTween(),
                label = "bottomTabWeight"
            )
            BottomNavItem(
                tab = tab,
                selected = selected,
                badge = badges[tab.page] ?: 0,
                onClick = {
                    if (selected) {
                        onReselect(tab.page)
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPage(tab.page)
                    }
                },
                modifier = Modifier.weight(tabWeight)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: BottomNavTab,
    selected: Boolean,
    badge: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val reduce = MotionSpecs.reduceMotion()
    val high = LocalPerformanceTier.current.allowsRichMotion && !reduce
    val accent = appAccent()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val iconScale = animateFloatAsState(
        targetValue = if (high && pressed) 0.9f else 1f,
        animationSpec = MotionSpecs.quickSpring(),
        label = "bottomNavIconScale"
    )
    // نبضة واحدة عند تغيّر رقم الشارة فقط (لا تتكرر عند إعادة التركيب).
    val badgeScale = remember { Animatable(1f) }
    var lastBadge by remember { mutableIntStateOf(badge) }
    LaunchedEffect(badge) {
        val changed = badge != lastBadge
        lastBadge = badge
        if (changed && badge > 0 && high) {
            badgeScale.animateTo(1.25f, tween(MotionSpecs.fastMs, easing = MotionSpecs.standardEasing))
            badgeScale.animateTo(1f, tween(MotionSpecs.normalMs, easing = MotionSpecs.claudeEasing))
        } else {
            badgeScale.snapTo(1f)
        }
    }
    val base = cs.surfaceContainerHigh
    val pillColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.16f).compositeOver(base) else base,
        animationSpec = if (reduce) snap() else MotionSpecs.contentTween(),
        label = "bottomNavPill"
    )
    val tint = if (selected) accent else cs.onSurfaceVariant
    val sizeSpec: FiniteAnimationSpec<IntSize> = if (reduce) snap() else MotionSpecs.contentTween()
    val fadeSpec: FiniteAnimationSpec<Float> = if (reduce) snap() else MotionSpecs.contentTween()

    Box(
        modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = if (badge > 0 && !tab.dotBadge) "${tab.label}، $badge" else tab.label
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(vertical = 6.dp, horizontal = 2.dp)
                .clip(CircleShape)
                .background(pillColor),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .graphicsLayer { scaleX = iconScale.value; scaleY = iconScale.value }
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
                if (badge > 0) TabBadge(count = badge, dot = tab.dotBadge, scale = { badgeScale.value })
            }
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(fadeSpec) + expandHorizontally(sizeSpec),
                exit = fadeOut(fadeSpec) + shrinkHorizontally(sizeSpec)
            ) {
                Text(
                    tab.label,
                    color = tint,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(start = 6.dp, end = 4.dp)
                )
            }
        }
    }
}

/**
 * شارة صغيرة في الزاوية العلوية للأيقونة (خارج مركزها): نقطة للدردشة، ورقم مدمج لغيرها (9+ عند التجاوز).
 */
@Composable
private fun BoxScope.TabBadge(count: Int, dot: Boolean, scale: () -> Float) {
    val cs = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val outward = if (rtl) -1 else 1
    if (dot) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (4 * outward).dp, y = (-3).dp)
                .graphicsLayer { scaleX = scale(); scaleY = scale() }
                .size(10.dp)
                .clip(CircleShape)
                .background(BadgeRed)
                .border(1.5.dp, cs.surfaceContainerHigh, CircleShape)
        )
    } else {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (7 * outward).dp, y = (-6).dp)
                .graphicsLayer { scaleX = scale(); scaleY = scale() }
                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                .clip(CircleShape)
                .background(BadgeRed)
                .border(1.5.dp, cs.surfaceContainerHigh, CircleShape)
                .padding(horizontal = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (count > 9) "9+" else count.toString(),
                color = Color.White,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** زر الإضافة داخل الكبسولة: بنفس ارتفاعها، أيقونته ووظيفته تتبدلان بحركة ناعمة حسب التبويب. */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
private fun CapsuleAction(action: QuickAction) {
    val cs = MaterialTheme.colorScheme
    val reduce = MotionSpecs.reduceMotion()
    val high = LocalPerformanceTier.current.allowsRichMotion && !reduce
    val haptics = LocalHapticFeedback.current
    val accent = appAccent()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && high) 0.9f else 1f,
        animationSpec = MotionSpecs.quickSpring(),
        label = "bottomQuickScale"
    )
    Box(
        Modifier
            .width(ActionSlotWidth)
            .fillMaxHeight()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = action.contentDescription,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    action.onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(BarHeight - 14.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f).compositeOver(cs.surfaceContainerHigh)),
            contentAlignment = Alignment.Center
        ) {
            // دوران + crossfade عند التحول بين + و ✓ (LOW: تلاشٍ فقط).
            val iconSpec = MotionSpecs.contentTween<Float>()
            AnimatedContent(
                targetState = action.icon,
                transitionSpec = {
                    if (reduce) EnterTransition.None togetherWith ExitTransition.None
                    else fadeIn(iconSpec) togetherWith fadeOut(iconSpec)
                },
                contentAlignment = Alignment.Center,
                label = "bottomQuickIcon"
            ) { icon ->
                val rotation = transition.animateFloat(
                    transitionSpec = { if (reduce) snap() else iconSpec },
                    label = "bottomQuickRotation"
                ) { state ->
                    when {
                        !high -> 0f
                        state == androidx.compose.animation.EnterExitState.PreEnter -> -90f
                        state == androidx.compose.animation.EnterExitState.PostExit -> 90f
                        else -> 0f
                    }
                }
                Icon(
                    icon,
                    contentDescription = action.contentDescription,
                    tint = accent,
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = rotation.value }
                )
            }
        }
    }
}
