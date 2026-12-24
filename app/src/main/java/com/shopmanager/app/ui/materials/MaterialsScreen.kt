package com.shopmanager.app.ui.materials

import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.shopmanager.app.data.materials.level
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.PerformanceTier
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import com.shopmanager.app.ui.common.Text
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.ui.common.rememberSmartSearchSplit
import androidx.activity.compose.BackHandler
import com.shopmanager.app.ui.common.GlassSnackbarHost
import com.shopmanager.app.ui.common.showWithOptionalUndo
import com.shopmanager.app.ui.common.UNDO_WINDOW_MS
import kotlinx.coroutines.Job
import com.shopmanager.app.ui.common.PullToRefreshContent
import com.shopmanager.app.ui.common.ShareFormatDialog
import com.shopmanager.app.ui.common.GlassAlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shopmanager.app.ui.theme.LocalBrandGradientColors
import androidx.compose.material3.TextButton
import com.shopmanager.app.data.performance.MotionSpecs

@OptIn(ExperimentalMaterial3Api::class, kotlinx.coroutines.FlowPreview::class)
@Composable
fun MaterialsScreen(
    viewModel: MaterialsViewModel = viewModel(),
    onAddNew: () -> Unit = {},
    onOpenMissingFinder: () -> Unit = {},
    // الأسعار تُحفظ تلقائياً (بلا زر): انظر autoSavePrices أدناه. onPricesTabActiveChanged
    // يبقى فقط لتسجيل استخدام تبويب الأسعار.
    onPricesTabActiveChanged: (Boolean) -> Unit = {},
    // BUG FIXED ("ترابط بين الديون والملاحظات" كان يغطي الأشخاص فقط): see
    // MainActivity's pendingMaterialHighlight and NotesScreen's onOpenLink —
    // a material-linked note now hands its linked material's name through
    // here instead of just opening this screen with an empty search, so
    // tapping the note lands directly on that one item instead of the full
    // list.
    initialSearchQuery: String? = null,
    onInitialSearchConsumed: () -> Unit = {},
    onOpenDrawer: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val profitPercents by viewModel.profitPercents.collectAsStateWithLifecycle()
    var showPriceList by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    // REDESIGN ("شريط البحث لازم يكون زر في الشريط العلوي يتوسع بواجهة لحالة
    // اثناء البحث"): the search field used to sit permanently above the
    // list; it now lives as a small icon button in MaterialsHeader that
    // expands the header's own title row into a focused search field when
    // tapped, instead of taking up its own row on the page at all times.
    var editingMaterial by remember { mutableStateOf<Material?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var showShareChoice by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val brandColor = LocalBrandGradientColors.current.first().toArgb()

    // Consumed once (onInitialSearchConsumed clears it back to null in
    // MainActivity) so navigating away and back to this tab later, or a
    // recomposition for an unrelated reason, doesn't keep re-forcing the
    // search box back to this value if the person has since cleared it
    // themselves. Also lands on the main list tab (0), not الأسعار — a
    // material-linked note is always about the shortage-list entry, never
    // its price.
    LaunchedEffect(initialSearchQuery) {
        if (!initialSearchQuery.isNullOrBlank()) {
            search = initialSearchQuery
            searchActive = true
            tab = 0
            onInitialSearchConsumed()
        }
    }

    // REDESIGN: the "مادة جديدة" quick-add action moved out to
    // FloatingBottomNav's shared `quickAction` slot beside the nav pill
    // (wired up in MainActivity), so this screen no longer needs its own
    // FAB or a clearance value just for it.

    LaunchedEffect(message) {
        message?.let {
            snackbarHost.showWithOptionalUndo(it, hasUndo = false)
            viewModel.clearMessage()
        }
    }

    // حذف فوري + Snackbar "تراجع" لمدة ~5 ثوانٍ. إذا حُذفت مادة أخرى أثناء ظهورها تُدمج
    // في نفس الرسالة فيُرجع "تراجع" الجميع، وكل مادة تعود بنفس معرّفها وترتيبها وكل حقولها.
    val undoHolder = remember { UndoHolder() }
    fun deleteWithUndo(items: List<Material>) {
        viewModel.deleteMaterials(items) { ok ->
            if (!ok) return@deleteMaterials
            items.forEach { m -> if (undoHolder.items.none { it.id == m.id }) undoHolder.items.add(m) }
            undoHolder.job?.cancel()
            undoHolder.job = scope.launch {
                val batch = undoHolder.items.toList()
                val text = if (batch.size == 1) "تم حذف \"${batch[0].name}\"" else "تم حذف ${batch.size} مواد"
                val undone = snackbarHost.showWithOptionalUndo(text, hasUndo = true, holdMs = UNDO_WINDOW_MS)
                if (undone) viewModel.restoreMaterials(batch)
                undoHolder.items.clear()
            }
        }
    }

    // PERF: this used to re-run the .filter{} scan over the whole
    // materials list on *every* recomposition of this screen — including
    // ones triggered by completely unrelated state (a dialog opening, the
    // snackbar message clearing, etc.), not just an actual `search` or
    // `state.materials` change. `remember` keyed on the two inputs this
    // computation actually depends on makes it skip that rescan unless
    // one of them genuinely changed.
    val searchSplit = rememberSmartSearchSplit(state.materials, search) { it.name }
    val filtered = searchSplit.all
    val suggestionIds = remember(searchSplit) { searchSplit.suggestions.mapTo(HashSet()) { it.id } }
    val hasManualOrder = remember(state.materials) { com.shopmanager.app.data.materials.MaterialOrdering.hasManual(state.materials) }

    BackHandler(enabled = tab == 1 && !searchActive) { tab = 0 }

    val groupOf: (String) -> String = remember(catalog) {
        val map = HashMap<String, String>(catalog.size * 2)
        catalog.forEach { map[com.shopmanager.app.ui.common.arabicSortKey(it.name)] = it.group.trim() }
        val lookup: (String) -> String = { name -> map[com.shopmanager.app.ui.common.arabicSortKey(name)] ?: "" }
        lookup
    }

    val draft = rememberPricesDraft()
    val priceHistory = rememberLocalPriceHistory()
    val validNames = remember(catalog, state.materials) {
        HashSet<String>().apply {
            catalog.forEach { add(it.name.trim()) }
            state.materials.forEach { add(it.name.trim()) }
            toList().forEach { n ->
                add(com.shopmanager.app.data.materials.unitPriceKey(n, com.shopmanager.app.data.materials.MaterialUnit.CARD))
                add(com.shopmanager.app.data.materials.unitPriceKey(n, com.shopmanager.app.data.materials.MaterialUnit.PACK))
            }
        }
    }
    val latestPrices by rememberUpdatedState(state.prices)
    val latestValid by rememberUpdatedState(validNames)
    var changedPricesCount by remember { mutableStateOf(0) }
    val savePricesNow: () -> Unit = {
        val toSave = draft.changed(latestPrices, latestValid)
        if (toSave.isNotEmpty()) {
            priceHistory.record(toSave, latestPrices)
            viewModel.setPrices(toSave)
            draft.clear(toSave.keys)
        }
    }
    val latestSave by rememberUpdatedState(savePricesNow)
    LaunchedEffect(draft) {
        snapshotFlow { draft.changed(latestPrices, latestValid).size }
            .distinctUntilChanged()
            .collect { changedPricesCount = it }
    }
    // حفظ تلقائي: بعد توقف الكتابة وإغلاق الحقل (أو بعد مهلة أطول إن بقي الحقل مفتوحاً).
    LaunchedEffect(draft) {
        snapshotFlow { draft.changed(latestPrices, latestValid) to draft.focused.value }
            .distinctUntilChanged()
            .debounce { (changes, focusedKey) ->
                if (changes.isEmpty()) 0L else if (focusedKey == null) 700L else 2_500L
            }
            .collect { (changes, _) -> if (changes.isNotEmpty()) latestSave() }
    }
    LaunchedEffect(draft) {
        snapshotFlow { latestPrices }
            .distinctUntilChanged()
            .collect { prices ->
                draft.dropSettled(prices)
                if (!state.isLoading) priceHistory.observeRemote(prices)
            }
    }
    // لا يضيع أي تعديل: حفظ فوري عند مغادرة الشاشة أو إخفاء التطبيق أو تبديل التبويب.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(draft, lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) latestSave()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestSave()
        }
    }
    LaunchedEffect(tab) {
        onPricesTabActiveChanged(tab == 1)
        if (tab != 1) latestSave()
    }

    val topBarScroll = rememberAppTopBarScroll()
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.connection),
        // Edge-to-edge: the status bar is transparent (see
        // SetSystemBarsColor/MainActivity) and this screen's own
        // MaterialsHeader below hosts AppTopBar, which pads the status bar
        // inset itself — so this Scaffold must not also reserve top space
        // itself, or the header would get pushed down a second time
        // leaving a plain gap above it. Bottom/horizontal safe-area insets
        // (gesture nav bar, cutouts) are kept as-is.
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        snackbarHost = { GlassSnackbarHost(snackbarHost) },
        topBar = {
            Column {
            MaterialsHeader(
                tab = tab,
                onTogglePrices = { tab = if (tab == 1) 0 else 1 },
                onShare = { showShareChoice = true },
                onOpenDrawer = onOpenDrawer,
                searchActive = searchActive,
                onSearchActiveChange = { searchActive = it },
                searchQuery = search,
                onSearchQueryChange = { search = it },
                pricesChangedCount = changedPricesCount,
                onShowPriceList = { showPriceList = true },
                onAddNew = onAddNew,
                onOpenMissingFinder = onOpenMissingFinder,
                scroll = topBarScroll
            )
            MaterialsMainSwitch(selected = tab, onSelect = { tab = it })
            }
        }
        // REDESIGN: no `floatingActionButton` slot here anymore — "مادة
        // جديدة" now lives beside the floating nav pill (see
        // FloatingBottomNav's quickAction, wired up in MainActivity) so it
        // reads as one attached unit with the pill instead of a separate
        // button floating off on its own over the list.
    ) { padding ->
        PullToRefreshContent(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding)
        ) {
        // الأجهزة القوية: التبديل بين المواد/الأسعار ينزلق أفقياً بمسافة صغيرة مع تلاشٍ
        // بدل تلاشٍ فقط؛ الأجهزة الضعيفة تبقى على تلاشٍ سريع جداً بلا انزلاق.
        val strongDevice = LocalPerformanceTier.current != PerformanceTier.LOW
        val tabFadeMs = MotionSpecs.contentTween<Float>()
        val tabSlideSpec = MotionSpecs.contentTween<IntOffset>()
        val tabFadeOutSpec = MotionSpecs.listItemFadeOut()
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (strongDevice) {
                    val dir = if (targetState > initialState) -1 else 1
                    (fadeIn(tabFadeMs) + slideInHorizontally(
                        animationSpec = tabSlideSpec
                    ) { full -> dir * full / 10 }) togetherWith fadeOut(tabFadeOutSpec)
                } else {
                    fadeIn(tabFadeMs) togetherWith fadeOut(tabFadeOutSpec)
                }
            },
            label = "materialsTab"
        ) { selectedTab ->
            if (selectedTab == 0) {
                // Kept deliberately minimal: just the search field above the
                // list, and materials below it - no extra banners competing
                // for attention. The "مادة جديدة" action lives only in the
                // floating button at the bottom of the screen.
                // REDESIGN ("زر اضافة مادة جديدة يجب ان يكون زر عريض مكان
                // شريط البحث للي شلته"): the permanent search field that
                // used to sit here moved into MaterialsHeader's own search
                // icon (see topBar above); this space is now a wide,
                // prominent "مادة جديدة" button instead, using the
                // `onAddNew` callback MainActivity already wires to the
                // catalog-picker screen.
                Column(Modifier.fillMaxSize()) {
                    com.shopmanager.app.ui.common.SkeletonCrossfade(
                        loading = state.isLoading && filtered.isEmpty(),
                        skeleton = {
                            com.shopmanager.app.ui.common.SkeletonRowList(
                                kind = com.shopmanager.app.ui.common.SkeletonRowKind.MATERIAL,
                                count = 7
                            )
                        }
                    ) { MaterialsList(
                        materials = filtered,
                        prices = state.prices,
                        animateSummary = !state.isLoading,
                        searching = search.isNotBlank(),
                        suggestionIds = suggestionIds,
                        onClearAll = { showClearAllConfirm = true },
                        onEdit = { editingMaterial = it },
                        onDelete = { deleteWithUndo(listOf(it)) },
                        // النجمة: ضغطة واحدة على مادة هامة تجعلها عادية (تنتقل للمواد العادية).
                        // المادة لا تصير هامة من النجمة أبداً — فقط من شاشة تعديل المادة.
                        onToggleImportant = {
                            if (it.level > 0) viewModel.setLevel(it, 0) else editingMaterial = it
                        },
                        groupOf = groupOf,
                        onAddNew = onAddNew,
                        hasManualOrder = hasManualOrder,
                        onReorder = viewModel::reorderMaterials,
                        onResetOrder = viewModel::resetManualOrder
                    ) }
                }
            } else {
                PricesList(
                    catalogItems = catalog,
                    materials = state.materials,
                    prices = state.prices,
                    draft = draft,
                    history = priceHistory.all,
                    search = search,
                    profitPercents = profitPercents,
                    onSetProfit = viewModel::setProfitPercent
                )
            }
        }
        }
    }
    if (showPriceList) {
        PriceListOverlay(
            percents = profitPercents,
            prices = state.prices,
            onBack = { showPriceList = false }
        )
    }
    }

    editingMaterial?.let { m ->
        var isSavingMaterial by remember { mutableStateOf(false) }
        MaterialEditDialog(
            initial = m,
            isSaving = isSavingMaterial,
            prices = state.prices,
            onDismiss = { if (!isSavingMaterial) editingMaterial = null },
            onSave = { name, qty, unit, notes, level ->
                isSavingMaterial = true
                viewModel.updateMaterial(m.id, name, qty, unit, notes) { success ->
                    isSavingMaterial = false
                    if (success) {
                        if (level != m.level) {
                            if (level > 0 && m.level == 0) viewModel.recordImportant(name)
                            viewModel.setLevel(m, level)
                        }
                        editingMaterial = null
                    }
                }
            }
        )
    }

    if (showShareChoice) {
        ShareFormatDialog(
            onDismiss = { showShareChoice = false },
            onPickImage = {
                scope.launch {
                    try {
                        val uris = withContext(Dispatchers.Default) {
                            MaterialsReportImage.generateAll(context, state.materials, state.prices, brandColor, groupOf)
                        }
                        com.shopmanager.app.ui.common.ReportFiles.share(context, uris, "image/png", "مشاركة قائمة المواد")
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        com.shopmanager.app.ui.common.Flash.err(context, "تعذرت المشاركة")
                    }
                }
            },
            onPickPdf = {
                scope.launch {
                    try {
                        val uri = withContext(Dispatchers.Default) {
                            MaterialsReportImage.generatePdf(context, state.materials, state.prices, brandColor, groupOf)
                        }
                        com.shopmanager.app.ui.common.ReportFiles.share(context, listOf(uri), "application/pdf", "مشاركة قائمة المواد")
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        com.shopmanager.app.ui.common.Flash.err(context, "تعذرت المشاركة")
                    }
                }
            },
            onPickText = {
                scope.launch {
                    val text = withContext(com.shopmanager.app.ui.common.AppCompute.dispatcher) {
                        buildMaterialsShareText(state.materials, state.prices)
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, "مشاركة قائمة المواد"))
                }
            }
        )
    }

    if (showClearAllConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("مسح كل المواد") },
            text = { Text("هل أنت متأكد من حذف كل المواد المضافة (${state.materials.size})؟ يمكنك التراجع بعد الحذف مباشرة.") },
            confirmButton = {
                TextButton(
                    shape = RectangleShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = com.shopmanager.app.ui.theme.LocalSemanticColors.current.danger),
                    onClick = {
                        showClearAllConfirm = false
                        deleteWithUndo(state.materials)
                    }
                ) { Text("حذف الكل") }
            },
            dismissButton = { TextButton(shape = RectangleShape, onClick = { showClearAllConfirm = false }) { Text("إلغاء") } }
        )
    }
}

/** حالة التراجع الجارية: المواد المحذوفة حديثاً + مهمة الـ Snackbar الحالية. */
private class UndoHolder {
    val items = ArrayList<Material>()
    var job: Job? = null
}
