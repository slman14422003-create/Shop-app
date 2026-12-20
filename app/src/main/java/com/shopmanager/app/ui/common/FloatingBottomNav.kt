package com.shopmanager.app.ui.common

import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.draw.drawBehind

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.allowsRichMotion
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import com.shopmanager.app.ui.common.Text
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
import com.shopmanager.app.data.performance.MotionSpecs
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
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
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.sign
import kotlinx.coroutines.launch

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

    /** يُظهر الشريط فوراً (عند فتح شاشة جديدة مثلاً) ويصفّر المجموع. */
    fun reveal() {
        hidden = false
        accumulated = 0f
    }

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (kotlin.math.abs(dy) < 0.5f) return Offset.Zero
            if (dy.sign != accumulated.sign) accumulated = 0f
            accumulated += dy
            // عتبة الإخفاء أكبر من عتبة الإظهار: اللمسة الصغيرة للأعلى تُرجع الشريط فوراً، والتمرير للأسفل يحتاج نية واضحة.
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
        with(density) { BottomBarScrollState(48.dp.toPx(), 14.dp.toPx()) }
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
    BottomNavTab(Icons.Outlined.AttachMoney, Icons.Filled.AttachMoney, "الديون", 1),
    BottomNavTab(Icons.Outlined.Inventory2, Icons.Filled.Inventory2, "المواد", 2),
    BottomNavTab(Icons.Outlined.Forum, Icons.Filled.Forum, "الدردشة", 3, dotBadge = true)
)

private val BarMinHeight = 64.dp
private val BarHairline = 0.75.dp
private val BarTopRadius = 22.dp
private val BadgeRed = Color(0xFFFF3B30)
private val ActionSize = 48.dp
private val ActionSlotWidth = 60.dp
private val IndicatorWidth = 62.dp
private val IndicatorHeight = 32.dp
private val TabIconSize = 24.dp

/** رقم التبويب تحت نقطة اللمس أفقياً (أعرض متساوية). */
private fun tabIndexAt(x: Float, width: Float, rtl: Boolean): Int {
    val count = BottomNavTabs.size
    val from = (if (rtl) width - x else x).coerceIn(0f, width)
    val idx = (from / width * count).toInt()
    return idx.coerceIn(0, count - 1)
}

/**
 * شريط التنقل السفلي (مثبّت أسفل الشاشة، غير عائم):
 * - لوح بحواف علوية مدوّرة وخط علوي ناعم متدرّج؛ كل تبويب: أيقونة داخل مؤشر كبسولة + اسم تحتها دائماً.
 * - الارتفاع يتكيف تلقائياً: حد أدنى ثابت ثم يكبر مع حجم الخط، والحافة السفلية تتبع inset الإيماءات/الأزرار
 *   (أندرويد 11 وحتى 17) والـ cutout جانبياً.
 * - زر الإضافة ([quickAction]) يظهر عند الطرف بحركة ناعمة ويتبدّل حسب التبويب.
 * - الشارات في الزاوية العلوية للأيقونة؛ الدردشة نقطة فقط، وغيرها رقم (9+ عند التجاوز).
 * - السحب الأفقي على الشريط يبدّل التبويب، والضغط على التبويب المحدد ينادي [onReselect].
 * - [hidden]: ينزلق الشريط خارج الشاشة بنابض ناعم دون تغيير حجمه في التخطيط.
 */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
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
        animationSpec = if (reduce) snap() else MotionSpecs.dockSpring(),
        label = "bottomBarHide"
    )
    var lastQuick by remember { mutableStateOf<QuickAction?>(null) }
    LaunchedEffect(quickAction) { if (quickAction != null) lastQuick = quickAction }
    val safeInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val sizeSpec: FiniteAnimationSpec<IntSize> = if (reduce) snap() else MotionSpecs.contentTween()
    val fadeSpec: FiniteAnimationSpec<Float> = if (reduce) snap() else MotionSpecs.contentTween()

    val cs = MaterialTheme.colorScheme
    val dock = cs.surfaceContainer
    val shape = RoundedCornerShape(topStart = BarTopRadius, topEnd = BarTopRadius)
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = size.height * hide.value.coerceIn(-0.03f, 1.03f)
            }
            .clip(shape)
            .background(dock)
            .border(
                BarHairline,
                Brush.verticalGradient(listOf(cs.outlineVariant, Color.Transparent)),
                shape
            )
            .windowInsetsPadding(safeInsets)
            .padding(horizontal = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = BarMinHeight),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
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
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val selectedIndex = BottomNavTabs.indexOfFirst { it.page == selectedPage }
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelectPage)

    Row(
        modifier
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
                        val idx = tabIndexAt(change.position.x, size.width.toFloat(), rtl)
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
                modifier = Modifier.weight(1f)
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
    val pressScale = animateFloatAsState(
        targetValue = if (high && pressed) 0.9f else 1f,
        animationSpec = MotionSpecs.quickSpring(),
        label = "bottomNavPress"
    )
    // تقدّم الاختيار 0..1 بنابض خفيف الارتداد: المؤشر يتمدد من المركز والأيقونة تقفز قفزة صغيرة.
    val sel = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduce) snap() else MotionSpecs.appleSpring(),
        label = "bottomNavSelection"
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
    val tint by animateColorAsState(
        targetValue = if (selected) accent else cs.onSurfaceVariant,
        animationSpec = if (reduce) snap() else MotionSpecs.contentTween(),
        label = "bottomNavTint"
    )
    // حجم الخط لا يتجاوز 1.15× مهما كبّر المستخدم خط النظام، فلا ينكسر الشريط على الشاشات الصغيرة.
    val fontScale = LocalDensity.current.fontScale
    val labelSp = (11f * fontScale.coerceAtMost(1.15f) / fontScale).sp

    Column(
        modifier
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = if (badge > 0 && !tab.dotBadge) "${tab.label}، $badge" else tab.label
            }
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .width(IndicatorWidth)
                .height(IndicatorHeight)
                .graphicsLayer { scaleX = pressScale.value; scaleY = pressScale.value },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val p = sel.value
                        scaleX = 0.45f + 0.55f * p
                        scaleY = 0.85f + 0.15f * p
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f))
            )
            Box(
                Modifier
                    .size(TabIconSize)
                    .graphicsLayer {
                        val lift = if (high) 1f + 0.10f * (sel.value * (1f - sel.value) * 4f) else 1f
                        scaleX = lift
                        scaleY = lift
                    }
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(TabIconSize)
                )
                if (badge > 0) TabBadge(count = badge, dot = tab.dotBadge, scale = { badgeScale.value })
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            tab.label,
            color = tint,
            fontSize = labelSp,
            lineHeight = (labelSp.value + 3f).sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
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
                .border(1.5.dp, cs.surfaceContainer, CircleShape)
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
                .border(1.5.dp, cs.surfaceContainer, CircleShape)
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
            .defaultMinSize(minHeight = ActionSize)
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
                .size(ActionSize)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(RoundedCornerShape(16.dp))
                .background(accent),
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
                    tint = appOnAccent(),
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = rotation.value }
                )
            }
        }
    }
}
