package com.shopmanager.app.ui.materials

import com.shopmanager.app.data.materials.display
import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.TopBarAction
import com.shopmanager.app.ui.common.arabicSortKey
import com.shopmanager.app.data.materials.SmartSuggestion
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Check
import kotlinx.coroutines.launch
import com.shopmanager.app.ui.common.AppTopBarBackButton
import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.BackHandler
import com.shopmanager.app.ui.common.tierAnimateItem
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import com.shopmanager.app.ui.common.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shopmanager.app.data.materials.MaterialCatalogItem
import com.shopmanager.app.data.materials.MaterialUnit
import com.shopmanager.app.data.performance.listItemEntrance
import com.shopmanager.app.ui.common.AppCapsuleSearchField
import com.shopmanager.app.ui.common.AppChip
import com.shopmanager.app.ui.common.AppEmptyState
import com.shopmanager.app.ui.common.AppFootnote
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppIconCircle
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSectionTitle
import com.shopmanager.app.ui.common.AppTextField
import com.shopmanager.app.ui.common.BlurContextMenu
import com.shopmanager.app.ui.common.BlurMenuAction
import androidx.compose.material.icons.filled.Star
import com.shopmanager.app.ui.common.AppFormDialog
import com.shopmanager.app.ui.common.GlassAlertDialog
import com.shopmanager.app.ui.common.GlassSnackbarHost
import com.shopmanager.app.ui.common.avatarColorFor
import com.shopmanager.app.ui.common.groupedRowShape
import com.shopmanager.app.ui.common.rememberSmartSearch
import com.shopmanager.app.ui.common.rememberSmartSearchSplit
import com.shopmanager.app.ui.common.sortedArabicBy

/** مفاتيح (الأبجدية المطبَّعة) أسماء المواد الموجودة الآن في النواقص؛ لتعليمها في القائمة. */
private val LocalOnListKeys = staticCompositionLocalOf<Set<String>> { emptySet() }

private class ItemMenu(val item: MaterialCatalogItem, val hint: String?, val shape: Shape, val anchor: Rect)

private class GroupMenu(val name: String, val count: Int, val expanded: Boolean, val anchor: Rect)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialCatalogScreen(viewModel: MaterialsViewModel, onBack: () -> Unit) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }
    var isAddingCatalogItem by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pickedItem by remember { mutableStateOf<MaterialCatalogItem?>(null) }
    var deleteTarget by remember { mutableStateOf<MaterialCatalogItem?>(null) }
    var editTarget by remember { mutableStateOf<MaterialCatalogItem?>(null) }
    var itemMenu by remember { mutableStateOf<ItemMenu?>(null) }
    var groupMenu by remember { mutableStateOf<GroupMenu?>(null) }
    var renameGroupTarget by remember { mutableStateOf<String?>(null) }
    var membersTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteGroupTarget by remember { mutableStateOf<String?>(null) }
    val expanded = remember { mutableStateListOf<String>() }
    var suggestedOpen by rememberSaveable { mutableStateOf(false) }
    var showDebugLog by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    val suggested by viewModel.suggestions.collectAsStateWithLifecycle()
    val smart by viewModel.smartSuggestions.collectAsStateWithLifecycle()
    val shortageState by viewModel.uiState.collectAsStateWithLifecycle()
    val onListKeys = remember(shortageState.materials) {
        shortageState.materials.mapTo(HashSet()) { arabicSortKey(it.name) }
    }
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        message?.let { snackbarHost.showSnackbar(it); viewModel.clearMessage() }
    }

    val split = rememberSmartSearchSplit(catalog, search) { it.name }
    val filtered = split.all
    val searching = search.isNotBlank()
    val showSuggested = !searching
    val orderedFiltered = remember(filtered, searching) {
        if (searching) filtered else filtered.sortedArabicBy { it.name }
    }
    val sortedSuggested = remember(suggested) { suggested.sortedArabicBy { it.name } }
    val rest = orderedFiltered
    val groups = remember(catalog) {
        catalog.map { it.group.trim() }.filter { it.isNotEmpty() }.distinct().sortedArabicBy { it }
    }
    val sections = remember(rest, groups) {
        val byGroup = rest.groupBy { it.group.trim() }
        val out = ArrayList<Pair<String, List<MaterialCatalogItem>>>()
        groups.forEach { g -> byGroup[g]?.let { out.add(g to it) } }
        byGroup[""]?.let { out.add("" to it) }
        out
    }

    val onPick: (MaterialCatalogItem) -> Unit = { item ->
        if (arabicSortKey(item.name) in onListKeys) {
            scope.launch { snackbarHost.showSnackbar("\"${item.name}\" موجودة بالنواقص أصلاً") }
        } else {
            pickedItem = item
        }
    }
    val onItemLong: (MaterialCatalogItem, String?, Shape, Rect) -> Unit = { item, hint, shape, anchor ->
        itemMenu = ItemMenu(item, hint, shape, anchor)
    }

    CompositionLocalProvider(LocalOnListKeys provides onListKeys) {
    Box(Modifier.fillMaxSize()) {
    val topBarScroll = rememberAppTopBarScroll()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.connection),
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = { GlassSnackbarHost(snackbarHost) },
        topBar = {
            AppTopBar(
                title = "اختر مادة",
                scroll = topBarScroll,
                navigation = { AppTopBarBackButton(onBack) },
                // «مادة جديدة» صارت زراً بالأعلى بنفس شكل أزرار بقية الشاشات بدل الزر العائم الذي كان يغطي القائمة.
                actions = listOf(
                    TopBarAction(
                        icon = Icons.Default.Add,
                        label = "مادة جديدة",
                        onClick = { showAddDialog = true },
                        tint = MaterialTheme.colorScheme.primary
                    )
                )
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AppCapsuleSearchField(
                query = search,
                onQueryChange = { search = it },
                placeholder = "ابحث عن مادة...",
                modifier = Modifier.padding(start = AppScreenPadding, end = AppScreenPadding, top = 2.dp, bottom = 8.dp)
            )
            if (filtered.isEmpty()) {
                AppEmptyState(
                    icon = Icons.Default.Inventory2,
                    text = if (catalog.isEmpty()) "القائمة فاضية، أضف أول مادة من زر + بالأعلى" else "لا توجد نتائج"
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = 2.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(AppGroupGap)
                ) {
                    if (showSuggested) {
                        if (smart.isNotEmpty()) {
                            item(key = "smartStrip") {
                                SmartStrip(
                                    picks = smart,
                                    totalSuggested = suggested.size,
                                    onPick = onPick,
                                    onShowAll = { suggestedOpen = true },
                                    onLongClick = { showDebugLog = true },
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        } else {
                            item(key = "suggestedCard") {
                                SuggestedCard(
                                    count = suggested.size,
                                    onClick = { suggestedOpen = true },
                                    onLongClick = { showDebugLog = true },
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }
                    }
                    if (searching) {
                        if (split.matches.isNotEmpty()) {
                            item(key = "matchesTitle") {
                                AppSectionTitle(text = "المطابقة (${split.matches.size})", modifier = Modifier.padding(bottom = 4.dp))
                            }
                            catalogRows(split.matches, "m_", false, viewModel, onPick, onItemLong)
                        }
                        if (split.suggestions.isNotEmpty()) {
                            item(key = "suggestionsTitle") {
                                AppSectionTitle(
                                    text = "اقتراحات (${split.suggestions.size})",
                                    modifier = Modifier.padding(top = if (split.matches.isEmpty()) 0.dp else 10.dp, bottom = 4.dp)
                                )
                            }
                            catalogRows(split.suggestions, "x_", false, viewModel, onPick, onItemLong)
                        }
                    } else if (groups.isEmpty()) {
                        if (rest.isNotEmpty()) {
                            item(key = "catalogTitle") {
                                AppSectionTitle(
                                    text = when {
                                        searching -> "النتائج (${rest.size})"
                                        else -> "كل المواد (${rest.size})"
                                    },
                                    modifier = Modifier.padding(top = if (showSuggested) 10.dp else 0.dp, bottom = 4.dp)
                                )
                            }
                            catalogRows(rest, "a_", false, viewModel, onPick, onItemLong)
                        }
                    } else {
                        if (searching) {
                            item(key = "resultsTitle") {
                                AppSectionTitle(text = "النتائج (${filtered.size})", modifier = Modifier.padding(bottom = 4.dp))
                            }
                        }
                        sections.forEach { (g, list) ->
                            val open = searching || g in expanded
                            item(key = "h_$g", contentType = "groupHeader") {
                                GroupHeader(
                                    name = g,
                                    count = list.size,
                                    expanded = open,
                                    onToggle = {
                                        if (g in expanded) expanded.remove(g) else expanded.add(g)
                                    },
                                    onLongPress = { anchor ->
                                        if (g.isNotEmpty()) groupMenu = GroupMenu(g, list.size, open, anchor)
                                    },
                                    modifier = Modifier.padding(top = if (showSuggested || g != sections.first().first) 12.dp else 4.dp, bottom = 4.dp)
                                )
                            }
                            if (open) {
                                catalogRows(list, "g_${g}_", false, viewModel, onPick, onItemLong)
                            }
                        }
                    }
                    item(key = "catalogHint") {
                        AppFootnote(
                            "اضغط على المادة لإدخال الكمية • اضغط مطولاً للتعديل أو الحذف",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    // FIX (لوحات المواد المقترحة/أعضاء المجموعة): كانت تنزلق بنابض/تلاشٍ افتراضيَين مختلفَين عن بقية
    // الانتقالات، وتتجاهل مستوى الأداء. الآن نفس المدة والمنحنى والاتجاه (RTL) كدفع الشاشات، وفي
    // الأداء الاقتصادي تلاشٍ فقط بلا انزلاق.
    val panelDir = if (androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl) -1 else 1
    val panelEnter = com.shopmanager.app.data.performance.MotionSpecs.panelEnter(panelDir)
    val panelExit = com.shopmanager.app.data.performance.MotionSpecs.panelExit(panelDir)
    // FIX: عند الإغلاق يصير membersTarget = null فيختفي المحتوى فوراً قبل الانزلاق (لوحة فارغة تنزلق).
    var lastMembersTarget by remember { mutableStateOf(membersTarget) }
    SideEffect { if (membersTarget != null) lastMembersTarget = membersTarget }
    if (showDebugLog) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val logText = remember(showDebugLog) { com.shopmanager.app.data.learning.DebugLog.dump() }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDebugLog = false },
            title = { Text("سجل الاقتراحات") },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(logText, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("log", logText))
                }) { Text("نسخ") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDebugLog = false }) { Text("إغلاق") }
            }
        )
    }

    BackHandler(enabled = suggestedOpen && membersTarget == null) { suggestedOpen = false }
    BackHandler(enabled = membersTarget != null) { membersTarget = null }
    AnimatedVisibility(
        visible = suggestedOpen,
        enter = panelEnter,
        exit = panelExit,
        modifier = Modifier.fillMaxSize()
    ) {
        SuggestedFullScreen(
            items = sortedSuggested,
            viewModel = viewModel,
            onBack = { suggestedOpen = false },
            onPick = onPick,
            onItemLong = onItemLong
        )
    }
    AnimatedVisibility(
        visible = membersTarget != null,
        enter = panelEnter,
        exit = panelExit,
        modifier = Modifier.fillMaxSize()
    ) {
        val target = membersTarget ?: lastMembersTarget
        if (target != null) {
            GroupMembersScreen(
                groupName = target,
                catalog = catalog,
                onBack = { membersTarget = null },
                onSave = { ids, done ->
                    viewModel.setGroupMembers(target, ids) { ok ->
                        done()
                        if (ok) membersTarget = null
                    }
                }
            )
        }
    }
    }
    }

    itemMenu?.let { m ->
        BlurContextMenu(
            anchor = m.anchor,
            actions = listOf(
                BlurMenuAction("تعديل", Icons.Default.Edit) { editTarget = m.item },
                BlurMenuAction("حذف", Icons.Default.Delete, danger = true) { deleteTarget = m.item }
            ),
            onDismiss = { itemMenu = null },
            preview = { CatalogRowCard(m.item, m.hint, m.shape, Modifier, Modifier) }
        )
    }

    groupMenu?.let { m ->
        BlurContextMenu(
            anchor = m.anchor,
            actions = listOf(
                BlurMenuAction("اختيار المواد", Icons.Default.Checklist) { membersTarget = m.name },
                BlurMenuAction("تعديل الاسم", Icons.Default.Edit) { renameGroupTarget = m.name },
                BlurMenuAction("حذف", Icons.Default.Delete, danger = true) { deleteGroupTarget = m.name }
            ),
            onDismiss = { groupMenu = null },
            preview = { GroupHeaderCard(m.name, m.count, m.expanded, Modifier, Modifier) }
        )
    }

    if (showAddDialog) {
        CatalogItemDialog(
            title = "مادة جديدة للقائمة الثابتة",
            confirmLabel = "إضافة",
            initialName = "",
            initialGroup = "",
            groups = groups,
            isSaving = isAddingCatalogItem,
            onDismiss = { showAddDialog = false },
            onSave = { name, group ->
                isAddingCatalogItem = true
                viewModel.addCatalogItem(name, group) { success ->
                    isAddingCatalogItem = false
                    if (success) showAddDialog = false
                }
            }
        )
    }

    editTarget?.let { item ->
        var isSavingEdit by remember { mutableStateOf(false) }
        CatalogItemDialog(
            title = "تعديل المادة",
            confirmLabel = "حفظ",
            initialName = item.name,
            initialGroup = item.group.trim(),
            groups = groups,
            isSaving = isSavingEdit,
            onDismiss = { if (!isSavingEdit) editTarget = null },
            onSave = { newName, group ->
                isSavingEdit = true
                viewModel.updateCatalogItem(item.id, item.name, newName, group) { success ->
                    isSavingEdit = false
                    if (success) editTarget = null
                }
            }
        )
    }

    renameGroupTarget?.let { name ->
        var isSavingGroup by remember { mutableStateOf(false) }
        GroupNameDialog(
            initialName = name,
            isSaving = isSavingGroup,
            onDismiss = { if (!isSavingGroup) renameGroupTarget = null },
            onSave = { newName ->
                isSavingGroup = true
                viewModel.renameCatalogGroup(name, newName) { success ->
                    isSavingGroup = false
                    if (success) renameGroupTarget = null
                }
            }
        )
    }

    pickedItem?.let { item ->
        var isAddingMaterial by remember { mutableStateOf(false) }
        val learned = remember(item.name) { viewModel.suggestionFor(item.name) }
        QuantityEntryDialog(
            materialName = item.name,
            initialQuantity = learned?.first ?: 1,
            initialUnit = learned?.second ?: MaterialUnit.KG,
            isSaving = isAddingMaterial,
            onDismiss = { if (!isAddingMaterial) pickedItem = null },
            onSave = { quantity, unit, notes, level ->
                isAddingMaterial = true
                viewModel.addMaterial(item.name, quantity, unit, notes, level = level) { success ->
                    isAddingMaterial = false
                    if (success) pickedItem = null
                }
            }
        )
    }

    deleteTarget?.let { item ->
        GlassAlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف من القائمة الثابتة") },
            text = { Text("هل تريد حذف \"${item.name}\" من القائمة الثابتة؟ (هذا لا يحذف أي كمية مخزنة سابقًا)") },
            confirmButton = {
                TextButton(shape = RectangleShape, onClick = { viewModel.deleteCatalogItem(item.id); deleteTarget = null }) { Text("حذف") }
            },
            dismissButton = { TextButton(shape = RectangleShape, onClick = { deleteTarget = null }) { Text("إلغاء") } }
        )
    }

    deleteGroupTarget?.let { name ->
        GlassAlertDialog(
            onDismissRequest = { deleteGroupTarget = null },
            title = { Text("حذف المجموعة") },
            text = { Text("هل تريد حذف مجموعة \"$name\"؟ ستنتقل موادها إلى \"بدون مجموعة\" ولن تُحذف.") },
            confirmButton = {
                TextButton(shape = RectangleShape, onClick = { viewModel.deleteCatalogGroup(name); deleteGroupTarget = null }) { Text("حذف") }
            },
            dismissButton = { TextButton(shape = RectangleShape, onClick = { deleteGroupTarget = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SuggestedFullScreen(
    items: List<MaterialCatalogItem>,
    viewModel: MaterialsViewModel,
    onBack: () -> Unit,
    onPick: (MaterialCatalogItem) -> Unit,
    onItemLong: (MaterialCatalogItem, String?, Shape, Rect) -> Unit
) {
    val topBarScroll = rememberAppTopBarScroll()
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(topBarScroll.connection),
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = "مقترحة لك (${items.size})",
                scroll = topBarScroll,
                navigation = { AppTopBarBackButton(onBack) }
            )
        }
    ) { padding ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                AppEmptyState(icon = Icons.Default.AutoAwesome, text = "لا توجد مقترحات حالياً")
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = 6.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(AppGroupGap)
        ) {
            catalogRows(items, "s_", true, viewModel, onPick, onItemLong)
            item(key = "suggestedHint") {
                AppFootnote(
                    "اضغط على المادة لإدخال الكمية • اضغط مطولاً للتعديل أو الحذف",
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun GroupMembersScreen(
    groupName: String,
    catalog: List<MaterialCatalogItem>,
    onBack: () -> Unit,
    onSave: (Set<String>, () -> Unit) -> Unit
) {
    val initial = remember(groupName) { catalog.filter { it.group.trim() == groupName }.map { it.id }.toSet() }
    val selected = remember(groupName) { mutableStateListOf<String>().also { it.addAll(initial) } }
    var query by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val filtered = rememberSmartSearch(catalog, query) { it.name }
    val items = remember(filtered, query) {
        if (query.isBlank()) filtered.sortedArabicBy { it.name } else filtered
    }
    val changed = selected.toSet() != initial

    val topBarScroll = rememberAppTopBarScroll()
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(topBarScroll.connection),
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = groupName,
                scroll = topBarScroll,
                navigation = { AppTopBarBackButton(onClick = { if (!saving) onBack() }) }
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = AppScreenPadding, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (!saving) {
                                saving = true
                                onSave(selected.toSet()) { saving = false }
                            }
                        },
                        enabled = changed && !saving,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (changed) 1f else 0.3f),
                        contentColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (saving) {
                                com.shopmanager.app.ui.common.AppSpinner(size = 20.dp, color = MaterialTheme.colorScheme.surface)
                            } else {
                                Text("حفظ (${selected.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AppCapsuleSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "ابحث عن مادة...",
                modifier = Modifier.padding(start = AppScreenPadding, end = AppScreenPadding, top = 2.dp, bottom = 8.dp)
            )
            if (items.isEmpty()) {
                AppEmptyState(icon = Icons.Default.Inventory2, text = "لا توجد نتائج")
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = 2.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(AppGroupGap)
                ) {
                    itemsIndexed(items, key = { _, c -> "m_" + c.id }, contentType = { _, _ -> "memberRow" }) { index, item ->
androidx.compose.foundation.layout.Box(Modifier.then(tierAnimateItem())) {
                        val checked = item.id in selected
                        val other = item.group.trim().takeIf { it.isNotEmpty() && it != groupName }
                        MemberRow(
                            item = item,
                            checked = checked,
                            otherGroup = other,
                            shape = groupedRowShape(index, items.lastIndex),
                            onToggle = { if (checked) selected.remove(item.id) else selected.add(item.id) }
                        )
                    }
}
                }
            }
        }
    }
}

@Composable
private fun MemberRow(
    item: MaterialCatalogItem,
    checked: Boolean,
    otherGroup: String?,
    shape: Shape,
    onToggle: () -> Unit
) {
    val color = remember(item.name) { avatarColorFor(item.name) }
    Surface(
        onClick = onToggle,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconCircle(color = color, size = 40.dp) {
                Icon(Icons.Default.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (otherGroup != null) {
                    Text(
                        "ضمن مجموعة $otherGroup",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

/**
 * «مقترحة لك» مباشرة فوق القائمة: بطاقات أفقية، كل واحدة باسم المادة وتحتها سبب الاقتراح
 * (تنقص عادةً اليوم / حان وقتها / عادةً مع نواقصك / تنقص كثيراً / تأخرت عنك). الضغط يفتح
 * إدخال الكمية بالمعتاد، و«عرض الكل» يفتح القائمة الكاملة للمقترحات.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartStrip(
    picks: List<SmartSuggestion>,
    totalSuggested: Int,
    onPick: (MaterialCatalogItem) -> Unit,
    onShowAll: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = { if (totalSuggested > 0) onShowAll() }, onLongClick = onLongClick)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("مقترحة لك", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (totalSuggested > 0) {
                Text("عرض الكل ($totalSuggested)", style = MaterialTheme.typography.labelLarge, color = accent)
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(picks, key = { it.item.id }) { p ->
                SmartChip(p, accent) { onPick(p.item) }
            }
        }
    }
}

@Composable
private fun SmartChip(pick: SmartSuggestion, accent: Color, onClick: () -> Unit) {
    val color = remember(pick.item.name) { avatarColorFor(pick.item.name) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.widthIn(min = 120.dp, max = 190.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconCircle(color = color, size = 32.dp) {
                Icon(Icons.Default.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    pick.item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    pick.reason.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestedCard(count: Int, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("مقترحة لك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (count == 0) "لا توجد مقترحات حالياً" else "$count مادة حسب استخدامك",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private fun LazyListScope.catalogRows(
    list: List<MaterialCatalogItem>,
    keyPrefix: String,
    learned: Boolean,
    viewModel: MaterialsViewModel,
    onPick: (MaterialCatalogItem) -> Unit,
    onLongPress: (MaterialCatalogItem, String?, Shape, Rect) -> Unit
) {
    itemsIndexed(list, key = { _, c -> keyPrefix + c.id }, contentType = { _, _ -> "catalogItem" }) { index, item ->
        val hint = if (learned) remember(item.name) { learnedHint(viewModel, item.name) } else null
        val shape = groupedRowShape(index, list.lastIndex)
        Box(Modifier.then(tierAnimateItem()).listItemEntrance(index)) {
            CatalogRow(
                item = item,
                hint = hint,
                shape = shape,
                onClick = { onPick(item) },
                onLongPress = { anchor -> onLongPress(item, hint, shape, anchor) }
            )
        }
    }
}

private fun learnedHint(viewModel: MaterialsViewModel, name: String): String? {
    val insight = viewModel.insightFor(name) ?: return null
    if (insight.added == 0) return null
    val parts = ArrayList<String>(3)
    parts.add(if (insight.added == 1) "أضفتها مرة" else "أضفتها ${insight.added} مرات")
    insight.daysSinceLast?.let { parts.add(if (it == 0) "اليوم" else "منذ $it يوم") }
    val unit = insight.unit.display
    parts.add(if (unit.isBlank()) "${insight.qty}" else "${insight.qty} $unit")
    return parts.joinToString(" • ")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CatalogRow(
    item: MaterialCatalogItem,
    hint: String?,
    shape: Shape,
    onClick: () -> Unit,
    onLongPress: (Rect) -> Unit
) {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val haptics = LocalHapticFeedback.current
    val onList = arabicSortKey(item.name) in LocalOnListKeys.current
    CatalogRowCard(
        item = item,
        hint = hint,
        shape = shape,
        onList = onList,
        surfaceModifier = Modifier.onGloballyPositioned { coords = it },
        rowModifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                val c = coords
                if (c != null && c.isAttached) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(Rect(c.localToScreen(Offset.Zero), c.size.toSize()))
                }
            }
        )
    )
}

@Composable
private fun CatalogRowCard(
    item: MaterialCatalogItem,
    hint: String?,
    shape: Shape,
    surfaceModifier: Modifier,
    rowModifier: Modifier,
    onList: Boolean = false
) {
    val color = remember(item.name) { avatarColorFor(item.name) }
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = surfaceModifier.fillMaxWidth()
    ) {
        Row(
            rowModifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconCircle(color = color, size = 40.dp) {
                Icon(Icons.Default.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (onList) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                if (onList) {
                    Text(
                        "في النواقص",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (onList) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = null,
                    tint = if (onList) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupHeader(
    name: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLongPress: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val haptics = LocalHapticFeedback.current
    GroupHeaderCard(
        name = name,
        count = count,
        expanded = expanded,
        surfaceModifier = modifier.onGloballyPositioned { coords = it },
        rowModifier = Modifier.combinedClickable(
            onClick = onToggle,
            onLongClick = {
                val c = coords
                if (c != null && c.isAttached && name.isNotEmpty()) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(Rect(c.localToScreen(Offset.Zero), c.size.toSize()))
                }
            }
        )
    )
}

@Composable
private fun GroupHeaderCard(
    name: String,
    count: Int,
    expanded: Boolean,
    surfaceModifier: Modifier,
    rowModifier: Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val ungrouped = name.isEmpty()
    val accent = remember(name) { if (ungrouped) Color(0xFF8A8A8A) else avatarColorFor(name) }
    val rotation by animateFloatAsState(targetValue = if (expanded) 0f else 90f, label = "groupChevron")
    // نفس شكل عنوان المجموعة في قائمة النواقص (بلا بطاقة ثقيلة) مع سهم الطيّ.
    Surface(
        shape = shape,
        color = Color.Transparent,
        modifier = surfaceModifier.fillMaxWidth()
    ) {
        Row(
            rowModifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (ungrouped) Icons.Default.Inventory2 else Icons.Default.Folder,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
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
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = rotation }
            )
        }
    }
}

@Composable
private fun CatalogItemDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialGroup: String,
    groups: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, group: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var group by remember { mutableStateOf(initialGroup) }
    var creating by remember { mutableStateOf(false) }
    var newGroup by remember { mutableStateOf("") }
    val nameFocus = remember { FocusRequester() }
    val groupFocus = remember { FocusRequester() }
    val finalGroup = if (creating) newGroup.trim() else group
    val canSave = name.isNotBlank() && (!creating || newGroup.isNotBlank()) && !isSaving

    LaunchedEffect(Unit) { nameFocus.requestFocus() }
    LaunchedEffect(creating) { if (creating) groupFocus.requestFocus() }

    GlassAlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "اسم المادة",
                    placeholder = "اسم المادة...",
                    enabled = !isSaving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onDone = { if (canSave) onSave(name.trim(), finalGroup) }
                    )
                )
                AppSectionTitle("المجموعة", Modifier.padding(top = 18.dp, bottom = 8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppChip("بدون", selected = !creating && group.isEmpty(), onClick = { creating = false; group = "" })
                    groups.forEach { g ->
                        AppChip(g, selected = !creating && group == g, onClick = { creating = false; group = g })
                    }
                    AppChip("+ مجموعة جديدة", selected = creating, onClick = { creating = true })
                }
                if (creating) {
                    AppTextField(
                        value = newGroup,
                        onValueChange = { newGroup = it },
                        label = "اسم المجموعة",
                        placeholder = "اسم المجموعة...",
                        enabled = !isSaving,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(groupFocus),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = { if (canSave) onSave(name.trim(), finalGroup) }
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                shape = RectangleShape,
                onClick = { onSave(name.trim(), finalGroup) }
            ) {
                if (isSaving) {
                    com.shopmanager.app.ui.common.AppSpinner(size = 16.dp, color = androidx.compose.material3.LocalContentColor.current)
                } else {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving, shape = RectangleShape) { Text("إلغاء") } }
    )
}

@Composable
private fun GroupNameDialog(initialName: String, isSaving: Boolean, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    GlassAlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("تعديل اسم المجموعة") },
        text = {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "اسم المجموعة",
                placeholder = "اسم المجموعة...",
                enabled = !isSaving,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onDone = { if (name.isNotBlank() && !isSaving) onSave(name.trim()) }
                )
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !isSaving,
                shape = RectangleShape,
                onClick = { onSave(name.trim()) }
            ) {
                if (isSaving) {
                    com.shopmanager.app.ui.common.AppSpinner(size = 16.dp, color = androidx.compose.material3.LocalContentColor.current)
                } else {
                    Text("حفظ")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving, shape = RectangleShape) { Text("إلغاء") } }
    )
}

@Composable
private fun QuantityEntryDialog(
    materialName: String,
    initialQuantity: Int = 1,
    initialUnit: MaterialUnit = MaterialUnit.KG,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (quantity: Double, unit: String, notes: String, level: Int) -> Unit
) {
    // FIX: same free-typed-decimal issue as MaterialEditDialog (see its
    // comment) - this is the dialog actually used every time a new
    // shortage is added from the catalog, so it needed the identical fix:
    // a whole-number stepper instead of a text field that could take
    // "1.5" for a كيلو entry, plus the two new نص كيلو / ربع كيلو units.
    var quantity by remember { mutableStateOf(initialQuantity) }
    var unit by remember { mutableStateOf(initialUnit) }
    var notes by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    val showStepper = unit == MaterialUnit.KG || unit == MaterialUnit.NONE
    var showNote by remember { mutableStateOf(false) }
    com.shopmanager.app.ui.common.AppFormSheet(
        title = materialName,
        subtitle = when (level) { 2 -> "مادة هامة جداً"; 1 -> "مادة هامة"; else -> "إضافة إلى النواقص" },
        headerIcon = if (level > 0) Icons.Filled.Star else Icons.Filled.Spa,
        emphasisColor = if (level > 0) com.shopmanager.app.ui.common.priorityColor(level) else androidx.compose.ui.graphics.Color.Unspecified,
        isSaving = isSaving,
        onDismiss = onDismiss,
        onConfirm = {
            if (quantity <= 0) {
                error = "أدخل كمية صحيحة"
            } else {
                error = null
                onSave((if (showStepper) quantity else 1).toDouble(), unit.label, notes.trim(), level)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (showStepper) {
                QuantityStepper(
                    value = quantity,
                    unitLabel = unit.display,
                    enabled = !isSaving,
                    onValueChange = { quantity = it.coerceAtLeast(1) }
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSectionTitle("الوحدة")
                UnitPicker(selected = unit, enabled = !isSaving, onSelected = {
                    unit = it
                    if (it != MaterialUnit.KG && it != MaterialUnit.NONE) quantity = 1
                })
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSectionTitle("الأهمية")
                com.shopmanager.app.ui.common.PrioritySelector(level = level, onLevelChange = { level = it }, enabled = !isSaving)
            }
            NoteField(notes = notes, onChange = { notes = it }, expanded = showNote, onExpand = { showNote = true }, enabled = !isSaving)
            error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}
