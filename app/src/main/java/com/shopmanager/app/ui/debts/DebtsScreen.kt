package com.shopmanager.app.ui.debts

import com.shopmanager.app.ui.common.AnchoredPopupMenu
import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.AppTopBarMenuButton
import com.shopmanager.app.ui.common.TopBarSearch
import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.shopmanager.app.ui.common.tierAnimateItem
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import com.shopmanager.app.ui.common.AppBorderWidth
import com.shopmanager.app.ui.common.AppCaptionLargeSize
import com.shopmanager.app.ui.common.AppCardRadius
import com.shopmanager.app.ui.common.AppAmountRowSize
import com.shopmanager.app.ui.common.AppBodyLargeSize
import com.shopmanager.app.ui.common.AppMinTouchTarget
import com.shopmanager.app.ui.common.PhoneUtils
import com.shopmanager.app.ui.common.appAccent
import com.shopmanager.app.ui.common.appAmountStyle
import com.shopmanager.app.ui.common.appBorderColor
import com.shopmanager.app.ui.common.appOnAccent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import com.shopmanager.app.ui.common.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shopmanager.app.data.debts.Person
import com.shopmanager.app.data.settings.SettingsRepository
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.alpha
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.PerformanceTier
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.GlassSnackbarHost
import com.shopmanager.app.ui.common.showWithOptionalUndo
import com.shopmanager.app.ui.common.LocalFloatingBottomNavHeight
import com.shopmanager.app.ui.common.PullToRefreshContent
import com.shopmanager.app.ui.common.ShareFormatDialog
import com.shopmanager.app.ui.common.avatarColorFor
import com.shopmanager.app.ui.common.GlassAlertDialog
import com.shopmanager.app.ui.theme.LocalBrandGradientColors
import com.shopmanager.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.style.TextOverflow
import com.shopmanager.app.ui.common.AppEmptyState
import com.shopmanager.app.ui.common.AppIconCircle
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppStat
import com.shopmanager.app.ui.common.AppStatsStrip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.listItemEntrance
import com.shopmanager.app.ui.common.AnimatedAmount
import com.shopmanager.app.ui.common.ProgressRing
import com.shopmanager.app.ui.common.SkeletonCrossfade
import com.shopmanager.app.ui.common.pressScale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DebtsScreen(
    onOpenPerson: (String) -> Unit,
    viewModel: DebtsViewModel = viewModel(),
    addPersonRequested: Boolean = false,
    onAddPersonRequestHandled: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenActivityLog: () -> Unit = {},
    onNewDebt: () -> Unit = {}
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val message = viewModel.message.collectAsStateWithLifecycle().value
    val isRefreshing = viewModel.isRefreshing.collectAsStateWithLifecycle().value
    val search = remember { mutableStateOf("") }
    // REDESIGN ("شريط البحث لازم يكون زر في الشريط العلوي يتوسع بواجهة لحالة
    // اثناء البحث"): search used to be a permanently-visible field sitting
    // under the stats row, competing for space with the actual list on
    // every visit to this tab even when nobody's searching. It's now a
    // small icon button in the top bar that expands the *whole bar* into a
    // focused search field when tapped — the field itself no longer takes
    // up permanent room on the page.
    var isSearching by remember { mutableStateOf(false) }
    val topBarScroll = rememberAppTopBarScroll()
    val showAddDialog = remember { mutableStateOf(false) }

    // The shared "+" beside the bottom nav pill (see MainActivity) can't
    // reach into this screen's own dialog state directly, so it just raises
    // `addPersonRequested`. Watch it here and open the same "عميل جديد"
    // dialog the in-screen button uses, then immediately tell MainActivity
    // it's been handled so the flag doesn't re-fire on recomposition.
    LaunchedEffect(addPersonRequested) {
        if (addPersonRequested) {
            showAddDialog.value = true
            onAddPersonRequestHandled()
        }
    }
    val isSaving = remember { mutableStateOf(false) }
    val deleteTarget = remember { mutableStateOf<Person?>(null) }
    val payTarget = remember { mutableStateOf<Person?>(null) }
    val showShareChoice = remember { mutableStateOf(false) }
    val showShareConfirm = remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(DebtFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(DebtSort.NEWEST) }
    // التوسيع محفوظ في الـ ViewModel: كل المجموعات مطوية افتراضياً، وما توسّعه يبقى
    // أثناء التنقل فقط، وعند إغلاق التطبيق ترجع كلها مطوية.
    val groupExpanded = viewModel.expandedGroups
    var openId by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    val snackbarHost = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val brandColor = LocalBrandGradientColors.current.first().toArgb()

    // BUG FIXED ("زر عميل جديد صار تحت الشريط العائم"): the floating نav
    // bar is now an overlay drawn on top of this whole screen (see
    // MainActivity), not a Scaffold bottomBar that used to reserve its own
    // clearance automatically.

    // BUG FIXED ("زر عميل جديد" sitting too high / list not lining up under
    // it): the list's own bottom clearance only ever accounted for the
    // floating nav pill, never for the FAB-style quick-add button that used
    // to float on top of the pill — so a separate, hand-guessed
    // `Spacer(Modifier.height(72.dp))` item used to be tacked onto the end
    // of the list to make up the difference. That guess didn't track the
    // FAB's real height, so on the label-hidden/compact system font
    // settings it left too little clearance (last row peeking out from
    // under the button) and on larger font scales too much (a dead gap
    // before the button).
    // "عميل جديد" itself has since moved off this screen entirely (it's the
    // shared quick-add "+" beside the pill now — see the comment a few
    // lines below), so there's no separate FAB here to clear anymore. Kept
    // the same total clearance regardless — it now reads as this list's
    // general safety margin against the pill's transparent side margins
    // (see FloatingBottomNav.kt's own doc comment on why a screen still
    // needs a bit of its own gap on top of the pill's raw measured height)
    // rather than one specific button's height, and every list in the app
    // wants at least this much room.
    val bottomSafetyMargin = 56.dp + 24.dp
    val listBottomClearance = LocalFloatingBottomNavHeight.current + bottomSafetyMargin

    // collect (وليس LaunchedEffect(message)): وصول رسالة ثانية أثناء نافذة "تراجع" لا يُلغيها،
    // بل تنتظر دورها فيبقى زر التراجع يعمل طوال مدّته.
    LaunchedEffect(viewModel) {
        viewModel.message.collect { msg ->
            if (msg == null) return@collect
            val hasUndo = viewModel.undo.value != null
            val undone = snackbarHost.showWithOptionalUndo(msg, hasUndo)
            if (undone) viewModel.performUndo() else viewModel.clearUndo()
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.connection),
        // BUG FIXED (black strip above the bottom nav bar, Debts tab only):
        // unlike DashboardScreen/MaterialsScreen, this Scaffold had no
        // contentWindowInsets override, so it fell back to Material3's
        // default of WindowInsets.safeDrawing (top AND bottom). The outer
        // app-level Scaffold in MainActivity already pads this screen's
        // content for the bottom nav bar/system bar once (via its own
        // `padding`); this inner Scaffold then reserved that same bottom
        // system-bar space a *second* time here, leaving an extra empty
        // gap between the list and the bottom nav bar. That gap sits on
        // this Scaffold's own background color — colorScheme.background,
        // which is deliberately a touch darker than colorScheme.surface
        // (used by the cards, the nav bar, etc.) — so the gap read as a
        // distinct dark/black bar rather than blending in. Restricting
        // this to Bottom + Horizontal only (top is already handled by
        // AppTopBar itself, same pattern as the other two tabs) removes
        // the double-padding and the gap with it.
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        snackbarHost = { GlassSnackbarHost(snackbarHost) },
        topBar = {
            AppTopBar(
                title = "الديون",
                large = true,
                scroll = topBarScroll,
                navigation = { AppTopBarMenuButton(onOpenDrawer) },
                search = TopBarSearch(
                    active = isSearching,
                    onActiveChange = { isSearching = it },
                    query = search.value,
                    onQueryChange = { search.value = it },
                    placeholder = "بحث عن عميل..."
                ),
                menu = listOf(
                    com.shopmanager.app.ui.common.TopBarMenuItem("سجل الديون", onOpenActivityLog, Icons.Default.History),
                    com.shopmanager.app.ui.common.TopBarMenuItem("مشاركة الكشف", { showShareConfirm.value = true }, Icons.Default.Share)
                )
            )
        },
        // The "عميل جديد" FAB used to live here on its own, but that action
        // now lives as the shared quick-add "+" beside the bottom nav pill
        // (see MainActivity's `quickAction` / `addPersonRequested`), so a
        // second FAB here would just duplicate it on screen.
    ) { padding ->
        PullToRefreshContent(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding)
        ) {
        Column(Modifier.fillMaxSize()) {
            val overdueDays = remember { SettingsRepository(context).overdueDays }
            val byAmount = remember(state.persons) { state.persons.sortedByDescending { it.amount } }
            val searched = com.shopmanager.app.ui.common.rememberSmartSearch(byAmount, search.value) { it.name }
            // كل الحسابات الثقيلة (تصنيف/آخر نشاط/تجميع) على الخيط الخفي؛ الواجهة تستلم النتيجة جاهزة فقط.
            val statusesState = com.shopmanager.app.ui.common.rememberComputed(state.persons, state.debts, overdueDays) {
                classifyPersons(state.persons, state.debts, overdueDays, System.currentTimeMillis())
            }
            val activityEntries by remember { com.shopmanager.app.data.debts.DebtActivityLog.listenRetrying(context) }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val lastActivityState = com.shopmanager.app.ui.common.rememberComputed(state.persons, state.debts, activityEntries) {
                val latest = HashMap<String, Long>()
                for (d in state.debts) {
                    val t = maxOf(d.createdAt, 0L)
                    if (t > (latest[d.personId] ?: 0L)) latest[d.personId] = t
                }
                val idByName = HashMap<String, String>()
                state.persons.forEach { idByName[it.name] = it.id }
                for (e in activityEntries) {
                    val counts = e.kind == com.shopmanager.app.data.debts.DebtActivityLog.Kind.ADDED ||
                        e.kind == com.shopmanager.app.data.debts.DebtActivityLog.Kind.NEW_CUSTOMER ||
                        e.kind == com.shopmanager.app.data.debts.DebtActivityLog.Kind.PAID ||
                        e.kind == com.shopmanager.app.data.debts.DebtActivityLog.Kind.PAID_ALL
                    val id = idByName[e.person]
                    if (counts && id != null && e.time > (latest[id] ?: 0L)) latest[id] = e.time
                }
                state.persons.associate { it.id to maxOf(latest[it.id] ?: 0L, it.createdAt) }
            }
            val statuses = statusesState.value ?: emptyMap()
            val groupsState = com.shopmanager.app.ui.common.rememberComputed(searched, statusesState.value, filter, sort, lastActivityState.value) {
                val st = statusesState.value
                val la = lastActivityState.value
                if (st == null || la == null) emptyList<DebtGroup>() else buildDebtGroups(searched, st, filter, sort, la, System.currentTimeMillis())
            }
            val groupsComputed = if (statusesState.value == null || lastActivityState.value == null) null else groupsState.value
            val chipCountsState = com.shopmanager.app.ui.common.rememberComputed(state.persons, statuses, lastActivityState.value) {
                val m = HashMap<DebtFilter, Int>()
                m[DebtFilter.ALL] = state.persons.size
                val la = lastActivityState.value ?: emptyMap()
                val now = System.currentTimeMillis()
                for (p in state.persons) {
                    val t = la[p.id] ?: 0L
                    if (isActiveToday(t, now)) m[DebtFilter.TODAY] = (m[DebtFilter.TODAY] ?: 0) + 1
                    if (isActiveThisWeek(t, now)) m[DebtFilter.THIS_WEEK] = (m[DebtFilter.THIS_WEEK] ?: 0) + 1
                    val f = when (statuses[p.id]?.bucket) {
                        DebtBucket.OVERDUE -> DebtFilter.OVERDUE
                        DebtBucket.PAID -> DebtFilter.PAID
                        else -> null
                    }
                    if (f != null) m[f] = (m[f] ?: 0) + 1
                }
                m
            }
            val chipCounts: Map<DebtFilter, Int> = chipCountsState.value ?: emptyMap()
            val groupsReady = statusesState.value != null && lastActivityState.value != null && groupsComputed != null
            val groups = groupsComputed ?: emptyList()
            // الملخص يتبع الفلتر/البحث الحاليين حتى يظهر أثر الفلتر فوراً.
            val narrowed = filter != DebtFilter.ALL || search.value.isNotBlank()
            val shownPersons = if (narrowed) groups.sumOf { it.persons.size } else state.totalPersons
            val shownDebts = if (narrowed) {
                val ids = HashSet<String>()
                groups.forEach { g -> g.persons.forEach { ids.add(it.id) } }
                state.debts.count { it.personId in ids }
            } else state.totalDebts
            val shownAmount = if (narrowed) groups.sumOf { g -> g.persons.sumOf { it.amount.coerceAtLeast(0.0) } } else state.totalAmount
            val shownCredit = if (narrowed) groups.sumOf { g -> g.persons.sumOf { (-it.amount).coerceAtLeast(0.0) } } else state.totalCredit
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            com.shopmanager.app.data.performance.ScrollJankWatch(listState)
            com.shopmanager.app.ui.common.RegisterScrollToTop(1, listState)
            LaunchedEffect(listState) {
                snapshotFlow { listState.isScrollInProgress }.collect { scrolling -> if (scrolling) openId = null }
            }
            val currency = AppSettingsState.currencySymbol

            val remind: (Person) -> Unit = { p ->
                if (p.phone.isBlank()) {
                    scope.launch { snackbarHost.showSnackbar("لا يوجد رقم هاتف لهذا العميل") }
                } else {
                    val st = statuses[p.id]
                    PhoneUtils.whatsApp(
                        context,
                        p.phone,
                        debtReminderText(p.name, p.amount, st?.takeIf { it.bucket == DebtBucket.OVERDUE }?.days, currency)
                    )
                }
            }

            if (state.persons.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(AppScreenPadding))
                    SortButton(sort = sort, onSelect = { sort = it; openId = null })
                    Box(
                        Modifier
                            .padding(horizontal = 8.dp)
                            .width(1.dp)
                            .height(22.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    Row(
                        Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .padding(end = AppScreenPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DebtFilter.values().forEach { option ->
                            DebtFilterChip(
                                option = option,
                                count = chipCounts[option] ?: 0,
                                selected = filter == option,
                                onClick = { filter = option; openId = null }
                            )
                        }
                    }
                }
            }

            SkeletonCrossfade(
                loading = (state.isLoading && searched.isEmpty()) || (state.persons.isNotEmpty() && !groupsReady),
                skeleton = {
                    com.shopmanager.app.ui.common.SkeletonRowList(
                        kind = com.shopmanager.app.ui.common.SkeletonRowKind.PERSON,
                        count = 7
                    )
                }
            ) {
            if (groups.isEmpty()) {
                Box(Modifier.padding(horizontal = AppScreenPadding)) { StatsRow(shownPersons, shownDebts, shownAmount, shownCredit) }
                EmptyState(
                    icon = if (search.value.isBlank()) Icons.Default.People else Icons.Default.PersonSearch,
                    text = when {
                        search.value.isNotBlank() -> "لا توجد نتائج"
                        filter != DebtFilter.ALL && state.persons.isNotEmpty() -> "لا يوجد عملاء ضمن هذا الفلتر"
                        else -> "لا يوجد عملاء بعد\nاضغط \"عميل جديد\" للبدء"
                    },
                    actionLabel = if (search.value.isBlank() && state.persons.isEmpty()) "عميل جديد" else null,
                    onAction = { showAddDialog.value = true }
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = AppScreenPadding, end = AppScreenPadding, top = 4.dp,
                        bottom = listBottomClearance + 64.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "stats") { StatsRow(shownPersons, shownDebts, shownAmount, shownCredit) }
                    groups.forEach { group ->
                        val collapsible = filter == DebtFilter.ALL
                        // افتراضياً: كل شي مطوي، إلا «اليوم» و«هالأسبوع» فهم دايماً موسّعين («لاحقاً» تبقى مطوية).
                        val defaultExpanded = group.bucket == DebtBucket.TODAY || group.bucket == DebtBucket.THIS_WEEK
                        val expanded = !collapsible || (groupExpanded[group.bucket.name] ?: defaultExpanded)
                        stickyHeader(key = "header_${group.bucket.name}", contentType = "header") {
                            GroupHeader(
                                group = group,
                                collapsible = collapsible,
                                expanded = expanded,
                                onToggle = { groupExpanded[group.bucket.name] = !expanded }
                            )
                        }
                        itemsIndexed(if (expanded) group.persons else emptyList(), key = { _, person -> person.id }, contentType = { _, _ -> "person" }) { index, person ->
                            val status = statuses[person.id] ?: PersonStatus(DebtBucket.LATER, -1)
                            SwipeRevealRow(
                                person = person,
                                status = status,
                                revealed = openId == person.id,
                                onRevealedChange = { open -> openId = if (open) person.id else if (openId == person.id) null else openId },
                                onClick = {
                                    if (openId != null) openId = null else onOpenPerson(person.id)
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    deleteTarget.value = person
                                },
                                onPay = { openId = null; payTarget.value = person },
                                onRemind = { openId = null; remind(person) },
                                modifier = (
                                    Modifier.then(tierAnimateItem())
                                    ).listItemEntrance(index)
                            )
                        }
                    }
                }
            }
            }
        }
        }
    }

    if (showAddDialog.value) {
        PersonEditDialog(
            initial = null,
            isSaving = isSaving.value,
            onDismiss = { if (!isSaving.value) showAddDialog.value = false },
            onSave = { name, amount, date, note, phone ->
                isSaving.value = true
                viewModel.savePerson(null, name, amount, date, note, phone) { success ->
                    isSaving.value = false
                    if (success) showAddDialog.value = false
                }
            }
        )
    }

    deleteTarget.value?.let { person ->
        GlassAlertDialog(
            onDismissRequest = { deleteTarget.value = null },
            title = { Text("تأكيد الحذف") },
            text = { Text("هل أنت متأكد من حذف \"${person.name}\" وكل ديونه؟") },
            confirmButton = {
                // BUG FIXED ("بدي الضغطة بشكل مربع كامل وليس دائري"): see
                // PersonEditDialog.kt's doc comment — RectangleShape makes
                // the press highlight fill the whole cell instead of
                // TextButton's default rounded-pill outline.
                TextButton(shape = RectangleShape, onClick = { viewModel.deletePerson(person.id); deleteTarget.value = null }) { Text("حذف") }
            },
            dismissButton = { TextButton(shape = RectangleShape, onClick = { deleteTarget.value = null }) { Text("إلغاء") } }
        )
    }

    payTarget.value?.let { person ->
        GlassAlertDialog(
            onDismissRequest = { payTarget.value = null },
            icon = { Icon(Icons.Default.Check, contentDescription = null, tint = LocalSemanticColors.current.success) },
            title = { Text("تأكيد السداد") },
            text = { Text("هل \"${person.name}\" وفى ${Formatters.number(person.amount)} ${AppSettingsState.currencySymbol}؟ سيتم حذف كل ديونه من السجل وإرسال إشعار.") },
            confirmButton = {
                TextButton(shape = RectangleShape, onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.markPersonAsPaid(person)
                    payTarget.value = null
                }) { Text("تم السداد", color = LocalSemanticColors.current.success, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(shape = RectangleShape, onClick = { payTarget.value = null }) { Text("إلغاء") } }
        )
    }

    if (showShareConfirm.value) {
        GlassAlertDialog(
            onDismissRequest = { showShareConfirm.value = false },
            title = { Text("مشاركة كشف الديون") },
            text = { Text("الكشف يحتوي أسماء العملاء ومبالغ ديونهم. هل تريد المتابعة؟") },
            confirmButton = {
                TextButton(shape = RectangleShape, onClick = {
                    showShareConfirm.value = false
                    showShareChoice.value = true
                }) { Text("متابعة") }
            },
            dismissButton = { TextButton(shape = RectangleShape, onClick = { showShareConfirm.value = false }) { Text("إلغاء") } }
        )
    }

    if (showShareChoice.value) {
        ShareFormatDialog(
            onDismiss = { showShareChoice.value = false },
            onPickImage = {
                scope.launch {
                    try {
                        val uris = withContext(Dispatchers.Default) {
                            DebtsReportImage.generateAll(context, state.persons, state.totalAmount, brandColor)
                        }
                        com.shopmanager.app.ui.common.ReportFiles.share(context, uris, "image/png", "مشاركة كشف الديون")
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
                            DebtsReportImage.generatePdf(context, state.persons, state.totalAmount, brandColor)
                        }
                        com.shopmanager.app.ui.common.ReportFiles.share(context, listOf(uri), "application/pdf", "مشاركة كشف الديون")
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        com.shopmanager.app.ui.common.Flash.err(context, "تعذرت المشاركة")
                    }
                }
            },
            onPickText = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, buildDebtsShareText(state.persons, state.totalAmount))
                }
                context.startActivity(Intent.createChooser(intent, "مشاركة كشف الديون"))
            }
        )
    }
}

@Composable
private fun StatsRow(persons: Int, debts: Int, amount: Double, credit: Double) {
    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppStatsStrip(
            stats = listOf(
                AppStat("عملاء", persons.toDouble()) { "%.0f".format(it) },
                AppStat("ديون", debts.toDouble()) { "%.0f".format(it) },
                AppStat("الإجمالي (${AppSettingsState.currencySymbol})", amount) { Formatters.number(it) }
            ),
            compact = true
        )
        if (credit > 0.0) {
            Text(
                "له عندي: ${Formatters.number(credit)} ${AppSettingsState.currencySymbol}",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = AppCaptionLargeSize),
                fontWeight = FontWeight.SemiBold,
                color = DebtColorCredit,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    AppEmptyState(icon = icon, text = text, actionLabel = actionLabel, onAction = onAction)
}

private class DebtGroup(val bucket: DebtBucket, val title: String, val persons: List<Person>, val subtotal: Double)

internal fun isActiveToday(time: Long, now: Long): Boolean =
    time > 0L && time >= com.shopmanager.app.data.debts.OverdueRule.startOfDay(now)

internal fun isActiveThisWeek(time: Long, now: Long): Boolean =
    time > 0L && time >= com.shopmanager.app.data.debts.OverdueRule.startOfDay(now) - 6L * com.shopmanager.app.data.debts.OverdueRule.DAY_MS

private fun buildDebtGroups(persons: List<Person>, statuses: Map<String, PersonStatus>, filter: DebtFilter, sort: DebtSort, lastActivity: Map<String, Long>, now: Long): List<DebtGroup> {
    fun activity(p: Person): Long = lastActivity[p.id] ?: 0L
    fun bucketOf(p: Person): DebtBucket {
        val base = statuses[p.id]?.bucket ?: DebtBucket.LATER
        return when {
            base == DebtBucket.CREDIT || base == DebtBucket.PAID || base == DebtBucket.OVERDUE -> base
            isActiveToday(activity(p), now) -> DebtBucket.TODAY
            isActiveThisWeek(activity(p), now) -> DebtBucket.THIS_WEEK
            else -> DebtBucket.LATER
        }
    }
    fun pick(bucket: DebtBucket): List<Person> = when (filter) {
        DebtFilter.TODAY -> if (bucket == DebtBucket.TODAY) persons.filter { isActiveToday(activity(it), now) } else emptyList()
        DebtFilter.THIS_WEEK -> if (bucket == DebtBucket.THIS_WEEK) persons.filter { isActiveThisWeek(activity(it), now) } else emptyList()
        else -> persons.filter { bucketOf(it) == bucket }
    }
    val order = when (filter) {
        DebtFilter.ALL -> listOf(DebtBucket.TODAY, DebtBucket.THIS_WEEK, DebtBucket.LATER, DebtBucket.CREDIT, DebtBucket.PAID, DebtBucket.OVERDUE)
        DebtFilter.TODAY -> listOf(DebtBucket.TODAY)
        DebtFilter.OVERDUE -> listOf(DebtBucket.OVERDUE)
        DebtFilter.THIS_WEEK -> listOf(DebtBucket.THIS_WEEK)
        DebtFilter.PAID -> listOf(DebtBucket.PAID)
    }
    fun due(p: Person): Int = statuses[p.id]?.days?.takeIf { it >= 0 } ?: Int.MAX_VALUE
    val comparator: Comparator<Person> = when (sort) {
        DebtSort.NEWEST -> compareByDescending<Person> { activity(it) }.thenByDescending { it.amount }
        DebtSort.OLDEST -> compareBy<Person> { activity(it) }.thenByDescending { it.amount }
        DebtSort.AMOUNT -> compareByDescending<Person> { it.amount }.thenByDescending { activity(it) }
        DebtSort.DUE -> compareBy<Person> { due(it) }.thenByDescending { activity(it) }
        DebtSort.NAME -> compareBy<Person> { it.name.trim() }
    }
    return order.mapNotNull { bucket ->
        val list = pick(bucket).sortedWith(comparator)
        if (list.isEmpty()) null else DebtGroup(
            bucket,
            when (bucket) {
                DebtBucket.OVERDUE -> "متأخر"
                DebtBucket.TODAY -> "اليوم"
                DebtBucket.THIS_WEEK -> "هالأسبوع"
                DebtBucket.LATER -> "لاحقاً"
                DebtBucket.PAID -> "مسدّد"
                DebtBucket.CREDIT -> "له عندي"
            },
            list,
            if (bucket == DebtBucket.CREDIT) list.sumOf { -it.amount } else list.sumOf { it.amount.coerceAtLeast(0.0) }
        )
    }
}

enum class DebtSort(val label: String) {
    NEWEST("الأحدث إضافة"),
    OLDEST("الأقدم إضافة"),
    AMOUNT("الأعلى مبلغاً"),
    DUE("الأقرب موعداً"),
    NAME("حسب الاسم")
}

@Composable
private fun SortButton(sort: DebtSort, onSelect: (DebtSort) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val active = sort != DebtSort.NEWEST
    Box {
        Box(
            Modifier
                .size(AppMinTouchTarget)
                .clip(CircleShape)
                .background(if (active) appAccent().copy(alpha = 0.16f) else cs.surfaceContainerHigh)
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "فرز") { open = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Sort,
                contentDescription = "فرز",
                tint = if (active) appAccent() else cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        AnchoredPopupMenu(expanded = open, onDismissRequest = { open = false }) {
            DebtSort.values().forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option.label,
                            fontWeight = if (option == sort) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == sort) appAccent() else cs.onSurface
                        )
                    },
                    trailingIcon = {
                        if (option == sort) Icon(Icons.Default.Check, contentDescription = null, tint = appAccent(), modifier = Modifier.size(18.dp))
                    },
                    onClick = { open = false; onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun DebtFilterChip(option: DebtFilter, count: Int, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val accent = appAccent()
    val showCount = option != DebtFilter.ALL && count > 0
    val countColor = if (option == DebtFilter.OVERDUE) DebtColorOverdue else cs.onSurfaceVariant
    Box(
        Modifier
            .heightIn(min = AppMinTouchTarget)
            .clip(CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(if (selected) accent else cs.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                option.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = AppCaptionLargeSize),
                fontWeight = FontWeight.SemiBold,
                color = if (selected) appOnAccent() else cs.onSurface,
                maxLines = 1
            )
            if (showCount && option == DebtFilter.OVERDUE && !selected) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(DebtColorOverdue)
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                ) {
                    Text(
                        Formatters.number(count.toDouble()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else if (showCount) {
                Text(
                    Formatters.number(count.toDouble()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) appOnAccent().copy(alpha = 0.85f) else countColor
                )
            }
        }
    }
}

@Composable
private fun bucketColor(bucket: DebtBucket): Color {
    return bucket.fixedColor()
}

@Composable
private fun GroupHeader(group: DebtGroup, collapsible: Boolean = false, expanded: Boolean = true, onToggle: () -> Unit = {}) {
    val color = bucketColor(group.bucket)
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .then(if (collapsible) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(
            group.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        Text(
            Formatters.number(group.persons.size.toDouble()),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = AppCaptionLargeSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (collapsible) {
            Spacer(Modifier.width(4.dp))
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (group.bucket != DebtBucket.PAID) {
            Text(
                "${Formatters.number(group.subtotal)} ${AppSettingsState.currencySymbol}",
                style = appAmountStyle(15.sp),
                color = color
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeRevealRow(
    person: Person,
    status: PersonStatus,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPay: () -> Unit,
    onRemind: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(AppCardRadius)
    val rowInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val canSwipe = person.amount > 0
    val actionWidth = 184.dp
    val density = LocalDensity.current
    val maxPx = with(density) { actionWidth.toPx() }
    val overshootPx = with(density) { 28.dp.toPx() }
    val low = LocalPerformanceTier.current == PerformanceTier.LOW
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // موضع البطاقة حالة عادية تُقرأ في مرحلة الرسم فقط (graphicsLayer) — لا إعادة تركيب أثناء السحب
    // ولا coroutine لكل حركة إصبع.
    var pos by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var crossed by remember { mutableStateOf(false) }

    fun settle(target: Float, velocity: Float = 0f) {
        settleJob?.cancel()
        if (low) { pos = target; return }
        settleJob = scope.launch {
            androidx.compose.animation.core.animate(
                initialValue = pos,
                targetValue = target,
                initialVelocity = velocity,
                animationSpec = MotionSpecs.swipeSettleSpring()
            ) { v, _ -> pos = v }
        }
    }

    // PERF: لا نطلق coroutine/نابض لكل صف عند أول تركيب (كان كل صف يشغّل حركة 0→0 عند توسيع مجموعة).
    LaunchedEffect(revealed, canSwipe) {
        val target = if (revealed && canSwipe) maxPx else 0f
        if (pos != target) settle(target)
    }

    val dragState = rememberDraggableState { delta ->
        settleJob?.cancel()
        val raw = pos + delta
        // مقاومة مطاطية بعد أقصى فتح بدل التوقف الحاد.
        pos = when {
            raw < 0f -> 0f
            raw > maxPx -> (maxPx + (raw - maxPx) * 0.35f).coerceAtMost(maxPx + overshootPx)
            else -> raw
        }
        val nowCrossed = pos > maxPx * 0.5f
        if (nowCrossed != crossed) {
            crossed = nowCrossed
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val semantic = LocalSemanticColors.current
    val cs = MaterialTheme.colorScheme

    Box(modifier.fillMaxWidth()) {
        if (canSwipe) {
            Row(
                Modifier
                    .matchParentSize()
                    .wrapContentWidth(AbsoluteAlignment.Left)
                    .width(actionWidth)
                    .absolutePadding(right = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RevealAction(Modifier.weight(1f), Icons.Default.Check, "تسديد", semantic.success, 0f, low, { pos / maxPx }, onPay)
                RevealAction(Modifier.weight(1f), Icons.Default.NotificationsActive, "تذكير", appAccent(), 0.25f, low, { pos / maxPx }, onRemind)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = pos }
                .then(
                    if (canSwipe) Modifier.draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStopped = { velocity ->
                            val open = pos > maxPx * 0.45f || velocity > 900f
                            val close = velocity < -900f
                            val openFinal = open && !close
                            crossed = false
                            onRevealedChange(openFinal)
                            settle(if (openFinal) maxPx else 0f, velocity)
                        }
                    ) else Modifier
                )
                .pressScale(rowInteraction)
                .background(cs.surfaceContainerHigh, shape)
                .border(AppBorderWidth, appBorderColor(), shape)
                .clip(shape)
                .combinedClickable(interactionSource = rowInteraction, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick, onLongClick = onLongClick)
        ) {
            PersonRowContent(person, status)
        }
    }
}

@Composable
private fun RevealAction(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    delay: Float,
    low: Boolean,
    progress: () -> Float,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(AppCardRadius)
    Column(
        modifier
            .fillMaxHeight()
            .then(
                if (low) Modifier else Modifier.graphicsLayer {
                    val p = ((progress() - delay) / (1f - delay)).coerceIn(0f, 1f)
                    alpha = p
                    val sc = 0.8f + 0.2f * p
                    scaleX = sc
                    scaleY = sc
                }
            )
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .heightIn(min = AppMinTouchTarget),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = AppCaptionLargeSize),
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun PersonRowContent(person: Person, status: PersonStatus) {
    val avatarColor = remember(person.name) { avatarColorFor(person.name) }
    val rail = bucketColor(status.bucket)
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .drawBehind {
                val w = 5.dp.toPx()
                val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                drawRect(rail, topLeft = androidx.compose.ui.geometry.Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(17.dp))
        val ringProgress = remember(person.installments) { installmentProgress(person) }
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            if (ringProgress != null) {
                ProgressRing(progress = ringProgress, size = 52.dp, color = DebtColorPaid)
            }
            Box {
            AppIconCircle(color = avatarColor, size = 44.dp) {
                Text(
                    person.name.firstOrNull()?.uppercase() ?: "?",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(
                person.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = AppBodyLargeSize),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                statusLine(status),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = AppCaptionLargeSize),
                color = if (status.bucket == DebtBucket.LATER || status.bucket == DebtBucket.PAID) cs.onSurfaceVariant else rail,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        if (person.amount > 0) {
            AnimatedAmount(
                amount = person.amount,
                suffix = " ${AppSettingsState.currencySymbol}",
                style = appAmountStyle(AppAmountRowSize),
                color = if (status.bucket == DebtBucket.OVERDUE) rail else cs.onSurface
            )
        } else if (person.amount < 0) {
            AnimatedAmount(
                amount = -person.amount,
                suffix = " ${AppSettingsState.currencySymbol}",
                style = appAmountStyle(AppAmountRowSize),
                color = DebtColorCredit
            )
        }
        Spacer(Modifier.width(14.dp))
    }
}

private fun buildDebtsShareText(persons: List<Person>, totalAmount: Double): String {
    val currency = AppSettingsState.currencySymbol
    val sb = StringBuilder("💰 كشف الديون\n\n")
    persons.filter { it.amount > 0 }.sortedByDescending { it.amount }.forEach { p ->
        sb.append("• ${p.name}: ${Formatters.number(p.amount)} $currency\n")
    }
    sb.append("\nالإجمالي: ${Formatters.number(totalAmount)} $currency")
    return sb.toString()
}

enum class DebtFilter(val label: String) {
    ALL("الكل"),
    TODAY("اليوم"),
    THIS_WEEK("هالأسبوع"),
    OVERDUE("متأخر"),
    PAID("مسدّد")
}

