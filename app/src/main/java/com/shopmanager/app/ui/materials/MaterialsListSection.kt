package com.shopmanager.app.ui.materials

import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.AppTopBarMenuButton
import com.shopmanager.app.ui.common.AppTopBarScroll
import com.shopmanager.app.ui.common.TopBarAction
import com.shopmanager.app.ui.common.tierAnimateItem
import com.shopmanager.app.data.materials.level
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Folder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import com.shopmanager.app.ui.common.AppSpace10
import com.shopmanager.app.ui.common.AppSpace2
import com.shopmanager.app.ui.common.AppSpaceSm
import com.shopmanager.app.ui.common.AppSpaceXs
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import com.shopmanager.app.ui.common.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.quantityLabel
import com.shopmanager.app.data.materials.weightSummary
import com.shopmanager.app.data.materials.MaterialsWeightSummary
import com.shopmanager.app.data.materials.MaterialsPriceSummary
import com.shopmanager.app.data.materials.linePrice
import com.shopmanager.app.data.materials.priceSummary
import androidx.compose.runtime.saveable.rememberSaveable
import com.shopmanager.app.ui.common.TopBarSearch
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.avatarColorFor
import com.shopmanager.app.ui.common.LocalFloatingBottomNavHeight
import com.shopmanager.app.ui.theme.LocalSemanticColors
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import com.shopmanager.app.ui.common.AppEmptyState
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppIconCircle
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSectionTitle
import com.shopmanager.app.ui.common.groupedRowShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import com.shopmanager.app.ui.common.sortedArabicBy
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.delay
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.listItemEntrance
import com.shopmanager.app.data.materials.MaterialOrdering
import com.shopmanager.app.ui.common.AppFootnote
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Large-title header matching [com.shopmanager.app.ui.dashboard.DashboardScreen]'s
 * new look: bold oversized title + opaque circular share button on a flat
 * brand-gradient panel with rounded bottom corners, and a pill-shaped
 * segmented control for the المواد/الأسعار tabs instead of Material's
 * underlined [TabRow] - the underline style read as mismatched sitting
 * right below a solid gradient block. The whole thing is one continuous
 * panel so title, actions and tabs read as one cohesive header instead of
 * two stacked bars.
 */
@Composable
internal fun MaterialsHeader(
    tab: Int,
    onTogglePrices: () -> Unit,
    onShare: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    searchActive: Boolean = false,
    onSearchActiveChange: (Boolean) -> Unit = {},
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    pricesChangedCount: Int = 0,
    onShowPriceList: () -> Unit = {},
    onAddNew: () -> Unit = {},
    onOpenMissingFinder: () -> Unit = {},
    scroll: AppTopBarScroll? = null
) {
    Column(Modifier.fillMaxWidth()) {
        AppTopBar(
            title = if (tab == 0) "المواد" else "الأسعار",
            large = true,
            scroll = scroll,
            navigation = { AppTopBarMenuButton(onOpenDrawer) },
            search = TopBarSearch(
                active = searchActive,
                onActiveChange = onSearchActiveChange,
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = if (tab == 0) "ابحث عن مادة..." else "ابحث عن سعر مادة..."
            ),
            maxIcons = 4,
            actions = listOfNotNull(
                // زرّا الإضافة وإيجاد المواد الناقصة بجانب البحث (نفس أيقونات التطبيق الموجودة).
                TopBarAction(Icons.Filled.Add, if (tab == 0) "مادة جديدة" else "إضافة مادة", onAddNew),
                TopBarAction(Icons.Default.AutoAwesome, "إيجاد المواد الناقصة", onOpenMissingFinder),
                TopBarAction(Icons.Rounded.Share, "مشاركة", onShare),
                if (tab == 1) TopBarAction(Icons.Default.PriceChange, "قائمة الأسعار", onShowPriceList) else null
            )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MaterialsList(
    materials: List<Material>,
    prices: Map<String, Double>,
    animateSummary: Boolean,
    searching: Boolean,
    suggestionIds: Set<String> = emptySet(),
    onClearAll: () -> Unit,
    onEdit: (Material) -> Unit,
    onDelete: (Material) -> Unit,
    onToggleImportant: (Material) -> Unit,
    groupOf: (String) -> String,
    onAddNew: () -> Unit = {},
    // FEATURE ADDED (ترتيب المواد كما يريد المستخدم): الضغط المطول على أي مادة ثم تحريكها.
    hasManualOrder: Boolean = false,
    onReorder: (List<String>) -> Unit = {},
    onResetOrder: () -> Unit = {}
) {
    if (materials.isEmpty()) {
        EmptyState(
            icon = if (searching) Icons.Default.SearchOff else Icons.Default.Inventory2,
            text = if (searching) "لا توجد نتائج" else "لا توجد نواقص حالياً\nاضغط \"مادة جديدة\" لإضافة أول نقص",
            actionLabel = if (searching) null else "مادة جديدة",
            onAction = onAddNew
        )
        return
    }
    // BUG FIXED: the trailing `Spacer(height = 72.dp)` used to be a guessed
    // stand-in for "roughly the FAB's height" so the last row could clear
    // it. It never accounted for the floating nav pill sitting below the
    // FAB too, and a fixed 72dp silently drifts wrong the moment either
    // one's real size changes. Replaced with real contentPadding sized off
    // the pill's actual measured height (LocalFloatingBottomNavHeight) plus
    // a fixed safety margin, computed once below, rather than a hardcoded
    // row. "مادة جديدة" has since moved off this screen too (same shared
    // quick-add "+" beside the pill as every other tab), so this margin is
    // no longer one specific FAB's height either — kept at the same size
    // regardless, as this list's general clearance against the pill's
    // transparent side margins, matching every other list in the app.
    val bottomSafetyMargin = 56.dp + 24.dp
    val bottomClearance = LocalFloatingBottomNavHeight.current + bottomSafetyMargin

    var listTab by rememberSaveable { mutableStateOf(0) }
    val sortedMaterials = remember(materials, searching) {
        // الترتيب الافتراضي أبجدي كما كان؛ وإذا رتّب المستخدم يدوياً تُعرض بترتيبه (والهامة فوق).
        if (searching) materials else MaterialOrdering.sorted(materials).sortedByDescending { it.level }
    }
    val flaggedItems = remember(sortedMaterials) { sortedMaterials.filter { it.level > 0 } }
    val regularItems = remember(sortedMaterials) { sortedMaterials.filter { it.level == 0 } }
    val veryCount = remember(flaggedItems) { flaggedItems.count { it.level == 2 } }
    val visibleItems = when (listTab) {
        0 -> flaggedItems
        1 -> regularItems
        else -> sortedMaterials
    }
    val searchSections = remember(visibleItems, suggestionIds, searching) {
        if (!searching) emptyList()
        else {
            val m = visibleItems.filter { it.id !in suggestionIds }
            val x = visibleItems.filter { it.id in suggestionIds }
            val out = ArrayList<Pair<String, List<Material>>>(2)
            if (m.isNotEmpty()) out.add("المطابقة" to m)
            if (x.isNotEmpty()) out.add("اقتراحات" to x)
            out
        }
    }
    val sections = remember(visibleItems, groupOf, searching, searchSections, listTab) {
        if (searching) searchSections
        else if (listTab == 0) listOf("" to visibleItems)
        else {
            val byGroup = visibleItems.groupBy { groupOf(it.name) }
            val out = ArrayList<Pair<String, List<Material>>>()
            byGroup.keys.filter { it.isNotEmpty() }.sortedArabicBy { it }.forEach { out.add(it to byGroup.getValue(it)) }
            byGroup[""]?.let { out.add("" to it) }
            out
        }
    }
    val showSectionHeaders = if (searching) searchSections.size > 1 else sections.any { it.first.isNotEmpty() }

    // تُحسب مرة لكل تغيّر فعلي في القائمة المعروضة أو في الأسعار.
    // المجاميع تُحسب على الخيط الخفي؛ البطاقة لا تظهر إلا والنتيجة النهائية جاهزة (بلا أرقام وسيطة).
    val summaries = com.shopmanager.app.ui.common.rememberComputed(visibleItems, materials, prices) {
        val linePrices = HashMap<String, Double>(materials.size * 2)
        for (m in materials) m.linePrice(prices)?.let { linePrices[m.id] = it }
        listOf(visibleItems.weightSummary(), visibleItems.priceSummary(prices), materials.weightSummary(), materials.priceSummary(prices), linePrices)
    }
    @Suppress("UNCHECKED_CAST")
    val linePrices = summaries.value?.get(4) as? Map<String, Double>
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.shopmanager.app.data.performance.ScrollJankWatch(listState)
    com.shopmanager.app.ui.common.RegisterScrollToTop(2, listState)

    // ---- سحب وإفلات لترتيب الصفوف (معطّل أثناء البحث) ----
    val canReorder = !searching
    val reorder = remember(listState) { RowReorderState(listState) }
    val levelById = remember(materials) { materials.associate { it.id to it.level } }
    SideEffect {
        reorder.levelOf = { id -> levelById[id] ?: 0 }
        reorder.onCommit = onReorder
    }
    // وصلت بيانات محفوظة جديدة: الترتيب المؤقت لم يعد لازماً.
    LaunchedEffect(materials) { reorder.clearOverride() }
    val density = LocalDensity.current
    val edgePx = with(density) { 88.dp.toPx() }
    val stepPx = with(density) { 18.dp.toPx() }
    // تمرير تلقائي عندما يقرّب المستخدم الصف المسحوب من أعلى أو أسفل القائمة.
    LaunchedEffect(reorder.draggedKey) {
        if (reorder.draggedKey == null) return@LaunchedEffect
        while (reorder.draggedKey != null) {
            val d = reorder.autoScrollDelta(edgePx, stepPx)
            if (d != 0f) reorder.onScrolled(reorder.scrollList(d))
            withFrameNanos { }
        }
    }
    val haptics = LocalHapticFeedback.current

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = AppSpace2, bottom = bottomClearance),
        // صفوف المواد متصلة ببعضها بلا فراغ أسود بينها؛ الفراغ القديم (AppGroupGap) أُضيف يدوياً لباقي العناصر.
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ملخّص القائمة (الأوزان + إجمالي السعر) وعنوانها: أول عنصرين في القائمة
        // نفسها فيتمرّران معها. يتبعان القائمة المعروضة (يتغيّران مع البحث).
        item(key = "summary") {
            val ready = summaries.value
            if (ready != null) {
                MaterialsSummaryCard(
                    weights = ready[0] as MaterialsWeightSummary,
                    prices = ready[1] as MaterialsPriceSummary,
                    overallWeights = if (listTab == 2) null else ready[2] as MaterialsWeightSummary,
                    overallPrices = if (listTab == 2) null else ready[3] as MaterialsPriceSummary,
                    animate = animateSummary,
                    modifier = Modifier.padding(bottom = AppSpaceXs + AppGroupGap)
                )
            }
        }
        item(key = "listTabs") {
            MaterialsTabBar(
                selected = listTab,
                veryCount = veryCount,
                importantCount = flaggedItems.size,
                regularCount = regularItems.size,
                allCount = materials.size,
                onSelect = { listTab = it },
                modifier = Modifier.padding(bottom = AppSpaceXs + AppGroupGap),
                onClearAll = onClearAll
            )
        }
        if (visibleItems.isEmpty()) {
            item(key = "noImportant") {
                Text(
                    when (listTab) { 0 -> "لا توجد مواد هامة\nحدّد أهمية المادة من شاشة تعديلها"; else -> "لا توجد مواد هنا" },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        sections.forEach { (group, list) ->
            if (showSectionHeaders && searching) {
                item(key = "section_$group", contentType = "sectionHeader") {
                    AppSectionTitle(
                        text = "$group (${list.size})",
                        modifier = Modifier.padding(top = AppSpaceSm + AppGroupGap, bottom = 2.dp + AppGroupGap)
                    )
                }
            } else if (showSectionHeaders) {
                item(key = "section_$group", contentType = "sectionHeader") {
                    ShortageSectionHeader(
                        name = group,
                        count = list.size,
                        modifier = Modifier.padding(top = AppSpaceSm + AppGroupGap, bottom = 2.dp + AppGroupGap)
                    )
                }
            }
            val shown = if (reorder.overrideSection == group && reorder.overrideOrder.isNotEmpty()) {
                orderedByIds(list, reorder.overrideOrder)
            } else list
            // PERF: قائمة المعرّفات تُحسب مرة لكل مجموعة (كانت تُبنى من جديد لكل صف = O(n²)).
            val shownIds = shown.map { it.id }
            itemsIndexed(
                shown,
                key = { _, m -> m.id },
                contentType = { _, _ -> "materialRow" }
            ) { rowIndex, m ->
                val isDragging = reorder.draggedKey == m.id
                val currentGroup by rememberUpdatedState(group)
                val currentIds by rememberUpdatedState(shownIds)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (canReorder) Modifier.pointerInput(m.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        reorder.start(m.id, currentGroup, currentIds)
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        reorder.dragBy(amount.y)
                                    },
                                    onDragEnd = { reorder.end() },
                                    onDragCancel = { reorder.cancel() }
                                )
                            } else Modifier
                        )
                        .then(
                            if (isDragging) Modifier.zIndex(1f).graphicsLayer { translationY = reorder.dragOffset }
                            else tierAnimateItem()
                        )
                        .listItemEntrance(rowIndex)
                ) {
                    SwipeableMaterialRow(
                        material = m,
                        shape = connectedRowShape(rowIndex, shown.lastIndex),
                        showDivider = rowIndex != shown.lastIndex,
                        onEdit = { onEdit(m) },
                        onDelete = { onDelete(m) },
                        onToggleImportant = { onToggleImportant(m) },
                        linePrice = linePrices?.get(m.id),
                        isDragging = isDragging
                    )
                }
            }
        }
        if (canReorder && materials.size > 1) {
            item(key = "reorderFooter", contentType = "reorderFooter") {
                Column(
                    Modifier.fillMaxWidth().padding(top = AppSpaceSm + AppGroupGap),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppFootnote("اضغط مطولاً على أي مادة وحرّكها لترتّبها كما تريد")
                    if (hasManualOrder) {
                        TextButton(onClick = onResetOrder) { Text("إعادة الترتيب الأبجدي") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortageSectionHeader(name: String, count: Int, modifier: Modifier = Modifier) {
    val ungrouped = name.isEmpty()
    val accent = remember(name) { if (ungrouped) Color(0xFF8A8A8A) else avatarColorFor(name) }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (ungrouped) Icons.Default.Inventory2 else Icons.Default.Folder,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (ungrouped) "بدون مجموعة" else name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                .padding(horizontal = 9.dp, vertical = 2.dp)
        ) {
            Text(
                "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** صفوف متصلة: زوايا كبيرة فقط في أعلى أول صف وأسفل آخر صف، وبين الصفوف حد مستقيم بلا شقوق سوداء. */
private fun connectedRowShape(index: Int, lastIndex: Int): Shape {
    val top = if (index == 0) com.shopmanager.app.ui.common.AppGroupLargeRadius else 0.dp
    val bottom = if (index == lastIndex) com.shopmanager.app.ui.common.AppGroupLargeRadius else 0.dp
    return androidx.compose.foundation.shape.RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

@Composable
internal fun MaterialRow(
    material: Material,
    shape: Shape,
    showDivider: Boolean = false,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleImportant: () -> Unit,
    isDragging: Boolean = false,
    linePrice: Double? = null,
    modifier: Modifier = Modifier
) {
    val avatarColor = remember(material.name) { avatarColorFor(material.name) }
    // LAG FIX: قراءة الـ scale في مرحلة الرسم بدل إعادة تركيب الصف كاملاً في كل إطار.
    val scale = animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = MotionSpecs.quickSpring(),
        label = "materialRowScale"
    )
    val rowFill = MaterialTheme.colorScheme.surfaceContainerHigh
    // الصف "المهم جداً" يأخذ لمسة ذهبية خفيفة بدل الإطار الملوّن القديم.
    val tone = com.shopmanager.app.ui.common.priorityColor(material.level)
    val fill = if (material.level > 0) tone.copy(alpha = 0.10f).compositeOver(rowFill) else rowFill

    Box(modifier.fillMaxWidth().graphicsLayer { scaleX = scale.value; scaleY = scale.value }) {
        Surface(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = fill,
            shadowElevation = if (isDragging) 6.dp else 0.dp
        ) {
            val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (showDivider && !isDragging) Modifier.drawBehind {
                            // خط رفيع بين الصفوف يبدأ بعد الأيقونة (بدل الفراغ الأسود).
                            val inset = 70.dp.toPx()
                            val y = size.height - 0.5.dp.toPx()
                            val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                            drawLine(
                                color = dividerColor,
                                start = androidx.compose.ui.geometry.Offset(if (rtl) 0f else inset, y),
                                end = androidx.compose.ui.geometry.Offset(if (rtl) size.width - inset else size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        } else Modifier
                    )
                    .heightIn(min = 58.dp)
                    // الحذف بالسحب فقط (زر الحذف شُطب لأنه كان يُضغط بالخطأ).
                    .padding(start = AppSpace2, end = AppSpace2, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ringColor = if (material.level > 0) tone else MaterialTheme.colorScheme.outlineVariant
                Box(Modifier.width(46.dp).height(56.dp)) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .size(44.dp)
                            .border(if (material.level > 0) 2.dp else 1.5.dp, ringColor, CircleShape)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIconCircle(color = avatarColor, size = 36.dp) {
                            Icon(Icons.Default.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(fill)
                            .border(1.5.dp, ringColor, CircleShape)
                            .clickable(onClick = onToggleImportant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (material.level > 0) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (material.level > 0) "إلغاء الأهمية" else "مادة عادية",
                            tint = if (material.level > 0) tone else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.width(AppSpace10))
                Column(Modifier.weight(1f)) {
                    Text(
                        material.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    // سعر هذا الصف = سعر الكيلو × الوزن (يظهر فقط إذا كانت المادة مسعّرة).
                    if (linePrice != null) {
                        Text(
                            "${Formatters.number(linePrice)} ${AppSettingsState.currencySymbol}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (material.notes.isNotBlank()) {
                        Text(
                            material.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                com.shopmanager.app.ui.common.PillBadge(
                    text = material.quantityLabel(),
                    color = com.shopmanager.app.ui.common.pillColorForQuantity(material.quantity)
                )
            }
        }
    }
}

/**
 * صف مادة مع حذف بالسحب. الاتجاه يتبع اتجاه التخطيط (RTL/LTR): السحب عكس اتجاه القراءة
 * (EndToStart) يزيح البطاقة نحو البداية ويكشف خلفية الحذف الحمراء عند النهاية، حيث يقع زر
 * الحذف. اتجاه واحد فقط لتقليل الحذف بالخطأ. الحذف فوري والتراجع من الـ Snackbar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeableMaterialRow(
    material: Material,
    shape: Shape,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleImportant: () -> Unit,
    showDivider: Boolean = false,
    linePrice: Double? = null,
    isDragging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val danger = LocalSemanticColors.current.danger
    val rowFill = MaterialTheme.colorScheme.surfaceContainerHigh
    val currentOnDelete by rememberUpdatedState(onDelete)
    // السحب لليمين دائماً (فيزيائياً) بغض النظر عن لغة التطبيق: في RTL هو EndToStart وفي LTR هو StartToEnd.
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val deleteValue = if (rtl) SwipeToDismissBoxValue.EndToStart else SwipeToDismissBoxValue.StartToEnd
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { it == deleteValue },
        positionalThreshold = { total -> total * 0.4f }
    )
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == deleteValue) {
            currentOnDelete()
            // إذا بقي الصف بعد ثانية ونصف فالحذف لم يتم (خطأ): نُرجع البطاقة لمكانها.
            delay(1_500)
            state.reset()
        }
    }
    // التراجع عن الحذف: إذا عادت المادة (نسخة جديدة بعد الاستعادة) والصف ما زال مزاحاً
    // خارج الشاشة بحالة السحب القديمة، نعيده فوراً حتى لا تبدو المادة «مختفية».
    LaunchedEffect(material.id, material.updatedAt) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) state.snapTo(SwipeToDismissBoxValue.Settled)
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier.clip(shape),
        enableDismissFromStartToEnd = !rtl,
        enableDismissFromEndToStart = rtl,
        gesturesEnabled = !isDragging,
        backgroundContent = {
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(danger.copy(alpha = 0.18f).compositeOver(rowFill))
                        .padding(horizontal = 22.dp),
                    contentAlignment = if (rtl) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = danger, modifier = Modifier.size(22.dp))
                }
            }
        }
    ) {
        MaterialRow(
            material = material,
            shape = shape,
            onEdit = onEdit,
            onDelete = onDelete,
            onToggleImportant = onToggleImportant,
            showDivider = showDivider,
            isDragging = isDragging,
            linePrice = linePrice
        )
    }
}

@Composable
internal fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    AppEmptyState(icon = icon, text = text, actionLabel = actionLabel, onAction = onAction)
}
