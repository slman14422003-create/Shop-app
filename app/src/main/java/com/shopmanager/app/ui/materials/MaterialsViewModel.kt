package com.shopmanager.app.ui.materials

import com.shopmanager.app.data.materials.SmartSuggestion
import com.shopmanager.app.data.materials.SmartSuggestions
import com.shopmanager.app.data.materials.SuggestionReason
import com.shopmanager.app.data.materials.MaterialOrdering
import com.shopmanager.app.data.history.WriteErrorLog
import com.shopmanager.app.data.materials.level
import com.shopmanager.app.data.materials.PriceRecord
import com.shopmanager.app.data.materials.resolvePrices
import com.shopmanager.app.data.materials.stableItemIdFor
import com.shopmanager.app.data.retryOnError
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shopmanager.app.data.backup.InstantBackupWorker
import com.shopmanager.app.data.learning.HomeSuggestion
import com.shopmanager.app.data.learning.LearningHub
import com.shopmanager.app.data.learning.UsageArea
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.MaterialCatalogItem
import com.shopmanager.app.data.materials.MaterialUnit
import com.shopmanager.app.data.materials.UNIT_PRICE_SEP
import com.shopmanager.app.data.materials.MissingFinderStore
import com.shopmanager.app.data.materials.PendingMaterial
import com.shopmanager.app.data.materials.LegacyPriceHistoryCleanup
import com.shopmanager.app.data.materials.MaterialsRepository
import com.shopmanager.app.data.notifications.RemoteChangeProcessor
import com.shopmanager.app.data.notifications.SelfChangeLedger
import com.shopmanager.app.data.sync.SyncStatusStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import android.util.Log
import kotlinx.coroutines.CancellationException

data class MaterialsUiState(
    val materials: List<Material> = emptyList(),
    val prices: Map<String, Double> = emptyMap(),
    val isLoading: Boolean = true
)

class MaterialsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MaterialsRepository()

    private val section = MutableStateFlow("main")

    // PERF: same fix as DebtsViewModel — Firestore's listener can re-fire
    // with a list that's identical to the last one (e.g. a local write
    // getting server-acknowledged). distinctUntilChanged stops that from
    // recomputing/recomposing the whole screen for no visible change.
    // See DebtsViewModel.hasSyncError — same idea: a real listener error
    // (not just a legitimately empty collection) flips this, so Settings
    // can offer restoring the last local daily backup.
    private val _hasSyncError = MutableStateFlow(false)
    val hasSyncError: StateFlow<Boolean> = _hasSyncError

    // BUG FIXED (النسخ الاحتياطي التلقائي لا يعمل إلا على الجهاز الذي أضاف
    // المادة): InstantBackupWorker used to be requested only from this
    // ViewModel's own add/edit/delete functions further below — i.e. only
    // on the device where the person physically made the change. Every
    // other device signed into the same shop only ever learns about that
    // change through this same Firestore listener (materialsFlow/
    // pricesFlow), so it never took its own local snapshot until *its
    // own* user happened to add something. materialsFlow/pricesFlow below
    // now request a local instant backup on every real update they see —
    // regardless of which device produced it — so every signed-in device
    // stays backed up together instead of only the one that made the
    // edit. That onEach also resets [_hasSyncError] back to false: it used
    // to only ever be set true (on a listener error) and never cleared, so
    // a single network blip left Settings offering to restore from the
    // local backup forever afterward, even long after the connection and
    // live data had fully recovered.

    private val materialsFlow = channelFlow {
        section.collect { s ->
            repo.listenMaterials(s).collect { send(it) }
        }
    }
        .distinctUntilChanged()
        .onEach {
            _hasSyncError.value = false
            // PERF: طلب مؤجَّل ومُخفَّف (لا كتابة في قاعدة WorkManager مع كل لقطة).
            InstantBackupWorker.requestDeferred(getApplication())
            // "طبقة مساعدة للمزامنة" — see SyncStatus.kt.
            SyncStatusStore.recordSuccess(getApplication())
        }
        .retryOnError { _hasSyncError.value = true }

    private val pricesFlow = repo.listenPriceRecords()
        .distinctUntilChanged()
        .onEach {
            _hasSyncError.value = false
            // PERF: طلب مؤجَّل ومُخفَّف (لا كتابة في قاعدة WorkManager مع كل لقطة).
            InstantBackupWorker.requestDeferred(getApplication())
            SyncStatusStore.recordSuccess(getApplication())
        }
        .retryOnError { _hasSyncError.value = true }

    private val unitPricesFlow = repo.listenUnitPrices()
        .distinctUntilChanged()
        .retryOnError { }
        .onStart { emit(emptyMap()) }

    @Volatile private var latestRecords: List<PriceRecord> = emptyList()
    private val catalogLoaded = MutableStateFlow(false)

    private val catalogFlow = repo.listenCatalog()
        .distinctUntilChanged()
        .onEach { catalogLoaded.value = true }
        .retryOnError { }

    val catalog: StateFlow<List<MaterialCatalogItem>> = catalogFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Same fix as DebtsViewModel.uiState: debounce the cache→server settle
    // burst on cold start so the dashboard's "قائمة النواقص" counter counts
    // up once to the real total instead of jittering through partial ones.
    // PERF: التجميع (groupBy/sum) والـdebounce وآثار onEach تجري على Dispatchers.Default
    // لا على الخيط الرئيسي (مجال viewModelScope)، فلا تأكل وقت الرسم على الهواتف الضعيفة.
    val uiState: StateFlow<MaterialsUiState> = combine(materialsFlow, pricesFlow, catalog, unitPricesFlow) { materials, records, cat, unitPrices ->
        latestRecords = records
        MaterialsUiState(materials = materials, prices = resolvePrices(records, cat, materials) + unitPrices, isLoading = false)
    }.debounce(200).flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MaterialsUiState())

    private val finderStore = LearningHub.store(application)
    private val usage = LearningHub.usage(application)
    private val learnVersion = MutableStateFlow(0)

    val profitPercents: StateFlow<Map<String, Double>> = repo.listenProfitPercents()
        .distinctUntilChanged()
        .retryOnError { }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        observeBackfillItemIds()
        viewModelScope.launch(LearningHub.io) {
            finderStore.preload()
            usage.preload()
            learnVersion.update { it + 1 }
        }
        observeResolved()
        observeSharedLearning()
        viewModelScope.launch(Dispatchers.IO) { LegacyPriceHistoryCleanup.run(getApplication(), repo) }
    }

    /**
     * الذكاء مشترك عبر فايربيس: أي حدث جديد (من هذا الجهاز أو من جهاز آخر) يغيّر الإحصائيات،
     * فنحدّث الاقتراحات وبطاقة الصفحة الرئيسية تلقائياً بدل انتظار الدخول القادم للتطبيق.
     */
    private fun observeSharedLearning() {
        viewModelScope.launch {
            finderStore.version.debounce(800).collect {
                learnVersion.update { v -> v + 1 }
                if (lastEnterAt != 0L) refreshHomeSuggestions(rotate = false)
            }
        }
    }

    /**
     * أي مادة تختفي من قائمة النواقص (حذفتها هنا أو من جهاز آخر، أو "مسح الكل")
     * تعني أنها صارت متوفرة: نسجّلها كذلك فلا تُقترح من جديد قبل وقتها الطبيعي.
     * التعديل (إعادة تسمية) لا يُحسب حذفاً لأن المقارنة بالـ id، وتغيير القسم يعيد البداية.
     */
    private fun observeResolved() {
        viewModelScope.launch(Dispatchers.Default) {
            var prevSection: String? = null
            var prev: Map<String, String> = emptyMap()
            uiState.collect { st ->
                if (st.isLoading) return@collect
                val sec = section.value
                val now = st.materials.associate { it.id to it.name }
                if (prevSection == sec && prev.isNotEmpty()) {
                    val nowNames = now.values.toHashSet()
                    val gone = prev.filterKeys { it !in now }.values.filter { n -> n !in nowNames }
                    if (gone.isNotEmpty()) finderStore.recordResolved(gone) { learnVersion.update { it + 1 } }
                }
                prevSection = sec
                prev = now
            }
        }
    }

    /** أسماء ما هو ناقص الآن — لا يُقترح أبداً لأنه موجود على القائمة أصلاً. */
    private fun pendingNames(): List<String> = uiState.value.materials.map { it.name }

    /** يتغيّر مرة كل يوم (عند منتصف الليل) لتتجدد الاقتراحات يومياً حتى لو بقي التطبيق مفتوحاً. */
    private val dayTick: kotlinx.coroutines.flow.Flow<Long> = kotlinx.coroutines.flow.flow {
        while (true) {
            val now = System.currentTimeMillis()
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
            emit(now / 86_400_000L + cal.get(java.util.Calendar.DAY_OF_YEAR))
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0)
            cal.set(java.util.Calendar.SECOND, 5); cal.set(java.util.Calendar.MILLISECOND, 0)
            kotlinx.coroutines.delay((cal.timeInMillis - now).coerceAtLeast(60_000L))
        }
    }

    val suggestions: StateFlow<List<MaterialCatalogItem>> = combine(
        catalog, learnVersion, uiState.map { st -> st.materials.map { it.name } }.distinctUntilChanged(), dayTick
    ) { items, _, pending, _ ->
        finderStore.suggested(items, 12, pending, frequentOnly = true)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * شريط «مقترحة لك» في شاشة اختيار المادة: كل مادة معها سبب اقتراحها (تنقص عادةً اليوم، حان
     * وقتها، عادةً مع نواقصك الحالية، تنقص كثيراً، تأخرت عنك) بدل قائمة بلا تفسير.
     */
    val smartSuggestions: StateFlow<List<SmartSuggestion>> = combine(
        catalog, learnVersion, uiState.map { st -> st.materials.map { it.name } }.distinctUntilChanged(), dayTick
    ) { items, _, pending, _ ->
        SmartSuggestions.build(
            items,
            mapOf(
                SuggestionReason.WEEKDAY to finderStore.weekdayNames(pending, items, 4),
                SuggestionReason.DUE to finderStore.dueNames(pending, items, 4),
                SuggestionReason.PARTNER to finderStore.partnerNames(pending, items, 4),
                SuggestionReason.FREQUENT to finderStore.frequentNames(pending, items, 4),
                SuggestionReason.STALE to finderStore.staleNames(pending, items, 3)
            )
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learningVersion: StateFlow<Int> = finderStore.version

    fun rankedCatalog(items: List<MaterialCatalogItem>): List<MaterialCatalogItem> =
        finderStore.ranked(items, pendingNames())

    fun suggestedNow(items: List<MaterialCatalogItem>): List<MaterialCatalogItem> =
        finderStore.suggested(items, 60, pendingNames())

    fun suggestionFor(name: String): Pair<Int, MaterialUnit>? = finderStore.suggestion(name)

    fun insightFor(name: String): MissingFinderStore.Insight? = finderStore.insight(name)

    fun recordImportant(name: String) {
        finderStore.recordImportant(name) { learnVersion.update { it + 1 } }
    }

    fun recordExists(names: Collection<String>) {
        finderStore.recordExists(names) { learnVersion.update { it + 1 } }
    }

    fun recordSkipped(names: Collection<String>) {
        finderStore.recordSkipped(names)
    }

    fun partnerFor(name: String, pendingNames: Collection<String>): String? = finderStore.partnerOf(name, pendingNames)

    private fun learn(name: String, quantity: Double, unit: String, important: Boolean, batch: String = "") {
        finderStore.recordAdded(name, quantity, unit, important, batch) { learnVersion.update { it + 1 } }
    }

    fun recordUsage(area: UsageArea) {
        LearningHub.scope.launch { usage.record(area) }
    }

    private val _homeSuggestions = MutableStateFlow<List<HomeSuggestion>>(emptyList())
    val homeSuggestions: StateFlow<List<HomeSuggestion>> = _homeSuggestions

    @Volatile private var habitAlerts: List<com.shopmanager.app.assistant.engine.RecurringAlert> = emptyList()

    /** تُستدعى من المساعد مع كل تحديث بيانات: لا تعمل شيئاً إن لم تتغيّر القائمة. */
    fun updateHabitAlerts(list: List<com.shopmanager.app.assistant.engine.RecurringAlert>) {
        if (list == habitAlerts) return
        habitAlerts = list
        refreshHomeSuggestions(rotate = false)
    }

    private var enterJob: Job? = null
    private var lastEnterAt = 0L

    /** أنواع البطاقات التي قبلها/رفضها المستخدم في هذه الجلسة: لا تعود حتى لو تغيّرت الإحصائيات. */
    private val sessionHidden: MutableSet<com.shopmanager.app.data.learning.SuggestionKind> =
        java.util.concurrent.ConcurrentHashMap.newKeySet()

    fun onAppEntered() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (lastEnterAt != 0L && now - lastEnterAt < 10_000L) return
        lastEnterAt = now
        sessionHidden.clear()
        LearningHub.scope.launch { usage.record(UsageArea.APP_OPEN) }
        refreshHomeSuggestions(rotate = true)
    }

    private fun refreshHomeSuggestions(rotate: Boolean) {
        enterJob?.cancel()
        enterJob = viewModelScope.launch(Dispatchers.Default) {
            val alerts = habitAlerts
            val items = withTimeoutOrNull(2500L) { catalog.first { it.isNotEmpty() } } ?: catalog.value
            val current = (withTimeoutOrNull(2500L) { uiState.first { !it.isLoading } } ?: uiState.value)
                .materials.map { it.name }
            val picks = withContext(LearningHub.io) {
                finderStore.preload()
                usage.pickSuggestions(finderStore, items, current, 4, rotate, alerts)
            }
            _homeSuggestions.value = picks.filter { it.kind !in sessionHidden }
        }
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun clearMessage() { _message.value = null }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    /** Pull-to-refresh: forces a real server round trip and keeps the
     * spinner up for a minimum, tactile duration either way. */
    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val start = System.currentTimeMillis()
            try {
                repo.refreshFromServer()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w("MaterialsViewModel", "refreshFromServer failed", e)
                // Live listeners remain the source of truth.
            }
            val elapsed = System.currentTimeMillis() - start
            if (elapsed < 400) kotlinx.coroutines.delay(400 - elapsed)
            _isRefreshing.value = false
        }
    }

    /**
     * "التفريق بين هاتف وهاتف آخر" (المواد): اكتشاف تغيّر قائمة النواقص القادم
     * من الأجهزة الأخرى صار في مكان واحد (RemoteChangeWatcher +
     * RemoteChangeProcessor) يراقب **كل الأقسام** ويعمل حتى والتطبيق مغلق.
     *
     * الخطأ القديم هنا وأُصلح: كان هذا الـ ViewModel يحتفظ بمجموعة ids
     * "لمستُها أنا" في الذاكرة، ولا يحذف الـ id منها إلا إذا حدث تغيير فعلي.
     * فلو ضغطتَ "حفظ" على تعديل دون تغيير حقيقي بقي الـ id مُعلَّماً، ثم إذا
     * عدّل هاتف آخر نفس المادة لاحقاً اعتُبر تعديله "منّي" ولم يصلك إشعار.
     * الآن نسجّل في [SelfChangeLedger] **بصمة الحالة التي كتبها هذا الجهاز**
     * (اسم|كمية|وحدة)، ويُعتبر التغيير منّي فقط إذا طابقت الحالة الحالية هذه
     * البصمة؛ أي تعديل من هاتف آخر يعطي بصمة مختلفة فيُعامَل كتغيير خارجي.
     */
    private fun markWrittenHere(id: String, name: String, quantity: Double, unit: String) {
        SelfChangeLedger.markMaterialWritten(
            getApplication(), id, RemoteChangeProcessor.materialSignature(name, quantity, unit)
        )
    }

    private fun markDeletedHere(ids: Collection<String>) {
        SelfChangeLedger.markMaterialsDeleted(getApplication(), ids)
    }

    // منع التكرار: المادة لا تُضاف إلا مرة واحدة مهما كانت أهميتها أو وزنها أو وحدتها.
    private fun dupKey(name: String) =
        com.shopmanager.app.assistant.engine.ArabicText.normalize(name.trim()).filter { !it.isWhitespace() }

    private fun findDuplicate(name: String, exceptId: String? = null): Material? {
        val key = dupKey(name)
        if (key.isEmpty()) return null
        return uiState.value.materials.firstOrNull { it.id != exceptId && dupKey(it.name) == key }
    }

    private fun sectionLabel(m: Material) = when (m.level) {
        2 -> "المواد الهامة جداً"
        1 -> "المواد الهامة"
        else -> "المواد العادية"
    }

    private fun duplicateMessage(m: Material) = "المادة \"${m.name}\" مضافة مسبقاً في قسم ${sectionLabel(m)}"

    // BUG FIXED (لا يوجد مؤشر تحميل بواجهة إضافة/تعديل مادة): مثل نفس
    // مشكلة PersonEditDialog قديماً - onDone هون تسمح للواجهة (MaterialEditDialog/
    // QuantityEntryDialog) توقف زر الحفظ وتعرض دائرة تحميل لحد ما الكتابة
    // بفايرستور تخلص فعلياً، بدل ما توهم إنها علقت أو تسمح بضغطات متكررة.
    fun addMaterial(name: String, quantity: Double, unit: String, notes: String = "", important: Boolean = false, level: Int = if (important) 1 else 0, checkDuplicate: Boolean = true, onDone: (Boolean) -> Unit = {}) {
        if (checkDuplicate) {
            findDuplicate(name)?.let { _message.value = duplicateMessage(it); onDone(false); return }
        }
        viewModelScope.launch {
            try {
                val topOrder = (uiState.value.materials.minOfOrNull { it.order } ?: 0L) - 1
                // BUG FIXED (see MaterialsRepository.addMaterial): register
                // the id via onIdAssigned the instant it's generated
                // (client-side, before the write is even sent) instead of
                // after the whole suspend call returns — closes the race
                // where the live listener could fire first and notify this
                // same device about the material it just added.
                val newId = repo.addMaterial(name, quantity, unit, section.value, notes, itemIdFor(name)) { id -> markWrittenHere(id, name, quantity, unit) }
                if (level > 0) repo.setPriority(newId, level, topOrder)
                learn(name, quantity, unit, level > 0)
                _message.value = "تمت إضافة النقص بنجاح"
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذرت الإضافة", e)
                _message.value = "تعذرت الإضافة: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    fun addMaterialsBatch(items: List<PendingMaterial>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            var ok = 0
            val batchId = java.util.UUID.randomUUID().toString().take(12)
            val baseOrder = (uiState.value.materials.minOfOrNull { it.order } ?: 0L) - 1
            val seen = HashSet<String>()
            val dups = ArrayList<String>()
            for (p in items) {
                val dup = findDuplicate(p.name)
                if (dup != null || !seen.add(dupKey(p.name))) {
                    dups.add(if (dup != null) "${p.name} (في قسم ${sectionLabel(dup)})" else p.name)
                    continue
                }
                try {
                    val id = repo.addMaterial(p.name, p.quantity, p.unit, section.value, p.notes, itemIdFor(p.name)) { newId ->
                        markWrittenHere(newId, p.name, p.quantity, p.unit)
                    }
                    if (p.important) repo.setImportant(id, true, baseOrder - ok)
                    learn(p.name, p.quantity, p.unit, p.important, batchId)
                    ok++
                } catch (e: Exception) {
                    WriteErrorLog.record("المواد", "تعذرت إضافة", e)
                    _message.value = "تعذرت إضافة \"${p.name}\": ${e.message ?: "تحقق من الاتصال"}"
                }
            }
            if (ok > 0) {
                _message.value = "تمت إضافة $ok مادة إلى النواقص" +
                    (if (dups.isNotEmpty()) " • مضافة مسبقاً: ${dups.joinToString("، ")}" else "")
                InstantBackupWorker.requestNow(getApplication())
            } else if (dups.isNotEmpty()) {
                _message.value = "مضافة مسبقاً: ${dups.joinToString("، ")}"
            }
            onDone(ok)
        }
    }

    fun updateMaterial(id: String, name: String, quantity: Double, unit: String, notes: String = "", onDone: (Boolean) -> Unit = {}) {
        findDuplicate(name, exceptId = id)?.let { _message.value = duplicateMessage(it); onDone(false); return }
        viewModelScope.launch {
            try {
                val oldRow = uiState.value.materials.firstOrNull { it.id == id }
                val rowItemId = oldRow?.itemId?.ifEmpty { id } ?: id
                markWrittenHere(id, name, quantity, unit)
                repo.updateMaterial(id, name, quantity, unit, section.value, notes)
                if (oldRow != null && oldRow.name.trim() != name.trim()) {
                    try { repo.renameItemRecords(oldRow.name, name, rowItemId) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
                }
                _message.value = "تم تعديل النقص بنجاح"
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر التعديل", e)
                _message.value = "تعذر التعديل: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    private fun itemIdFor(name: String): String =
        stableItemIdFor(name, catalog.value, uiState.value.materials, latestRecords)

    /**
     * ترحيل آمن مرة لكل جلسة: يكتب المعرّف الثابت على مواد النواقص وسجلات الأسعار القديمة
     * التي لا تملكه (إضافة حقل فقط — لا حذف ولا تغيير لأي سعر). ينتظر وصول القائمة الثابتة
     * حتى يُربط كل شيء بمعرّف القائمة الثابتة إن وُجد.
     */
    private fun observeBackfillItemIds() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val (st, cat, _) = combine(uiState, catalog, catalogLoaded) { u, c, l -> Triple(u, c, l) }
                    .first { (u, _, l) -> !u.isLoading && l }
                val records = latestRecords
                val matUpdates = HashMap<String, String>()
                for (m in st.materials) if (m.itemId.isEmpty() && m.id.isNotBlank()) {
                    val id = stableItemIdFor(m.name, cat, emptyList(), records).ifEmpty { m.id }
                    matUpdates[m.id] = id
                }
                if (matUpdates.isNotEmpty()) repo.backfillMaterialItemIds(matUpdates)
                val withIds = st.materials.map { m -> if (m.itemId.isEmpty()) m.copy(itemId = matUpdates[m.id].orEmpty()) else m }
                val priceUpdates = HashMap<String, String>()
                for (r in records) if (r.itemId.isEmpty()) {
                    val id = stableItemIdFor(r.name, cat, withIds, emptyList())
                    if (id.isNotEmpty()) priceUpdates[r.name] = id
                }
                if (priceUpdates.isNotEmpty()) repo.backfillPriceItemIds(priceUpdates)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }
    }

    /**
     * حذف فوري بلا تأكيد (بطاقة، سحب، أو "مسح الكل"). تُمرَّر نسخ المواد كما هي الآن حتى
     * يستطيع [restoreMaterials] إرجاعها بالضبط. الاستدعاء يعمل في viewModelScope فلا يتوقف
     * إذا غادرت الشاشة؛ [onDone] تُستدعى بنجاح الحذف ليعرض المستدعي زر "تراجع".
     */
    // تسلسل الحذف والتراجع: حتى لا تصل كتابة حذف متأخرة بعد كتابة الاستعادة فتمسح المادة المعادة.
    private val deleteRestoreLock = kotlinx.coroutines.sync.Mutex()

    fun deleteMaterials(items: List<Material>, onDone: (Boolean) -> Unit = {}) {
        val removed = items.filter { it.id.isNotBlank() }.distinctBy { it.id }
        if (removed.isEmpty()) { onDone(false); return }
        val ids = removed.map { it.id }
        viewModelScope.launch {
            try {
                deleteRestoreLock.withLock {
                    markDeletedHere(ids)
                    if (ids.size == 1) repo.deleteMaterial(ids[0]) else repo.deleteMaterials(ids)
                }
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                WriteErrorLog.record("المواد", "خطأ أثناء الحذف", e)
                _message.value = "خطأ أثناء الحذف: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    /** يعيد المواد المحذوفة بنفس معرّفها وكل حقولها (راجع [MaterialsRepository.restoreMaterials]). */
    fun restoreMaterials(items: List<Material>) {
        val back = items.filter { it.id.isNotBlank() }.distinctBy { it.id }
        if (back.isEmpty()) return
        viewModelScope.launch {
            try {
                deleteRestoreLock.withLock {
                    back.forEach { markWrittenHere(it.id, it.name, it.quantity, it.unit) }
                    // الاستعادة بنفس المعرّف مع ختم زمني جديد حتى لا تُعتبر نسخة أقدم من الحذف.
                    repo.restoreMaterials(back.map { it.copy(updatedAt = System.currentTimeMillis()) })
                }
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                WriteErrorLog.record("المواد", "تعذر التراجع عن الحذف", e, detail = "restore ids=" + back.joinToString(",") { it.id.take(6) })
                _message.value = "تعذّر التراجع: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    /**
     * FEATURE ADDED ("نجمة الأهمية"): toggling on pins the material to the
     * top of the list by giving it an `order` one less than the current
     * minimum among today's materials (so it sorts before literally
     * everything else); toggling off just flips the flag back and leaves
     * its position as-is.
     */
    fun setLevel(material: Material, level: Int) {
        viewModelScope.launch {
            try {
                val topOrder = if (level > 0) {
                    (uiState.value.materials.minOfOrNull { it.order } ?: 0L) - 1
                } else null
                repo.setPriority(material.id, level, topOrder)
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر التحديث", e)
                _message.value = "تعذر التحديث: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    fun setImportant(material: Material, important: Boolean) {
        viewModelScope.launch {
            try {
                val topOrder = if (important) {
                    (uiState.value.materials.minOfOrNull { it.order } ?: 0L) - 1
                } else null
                repo.setImportant(material.id, important, topOrder)
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر التحديث", e)
                _message.value = "تعذر التحديث: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    /**
     * FEATURE ADDED ("ترتيب المواد بالضغط المطول وتحريكها كيف ما بدي"): تُستدعى عند انتهاء
     * السحب بمعرّفات القائمة المعروضة (تبويب أو مجموعة) بترتيبها الجديد. تحفظ الموضع الجديد
     * للمواد التي تغيّر موضعها فقط (انظر [MaterialOrdering.ranksAfterMove]).
     */
    fun reorderMaterials(newSubsetOrder: List<String>) {
        viewModelScope.launch {
            try {
                val ranks = MaterialOrdering.ranksAfterMove(uiState.value.materials, newSubsetOrder)
                if (ranks.isEmpty()) return@launch
                repo.updateManualOrder(ranks)
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر حفظ الترتيب", e, detail = "reorder items=" + newSubsetOrder.size)
                _message.value = "تعذر حفظ الترتيب: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    /** «إعادة الترتيب الأبجدي»: يمسح الترتيب اليدوي من كل المواد فيعود الترتيب الافتراضي. */
    fun resetManualOrder() {
        viewModelScope.launch {
            try {
                val ids = uiState.value.materials.filter { it.manualOrder != null }.map { it.id }
                if (ids.isEmpty()) return@launch
                repo.clearManualOrder(ids)
                _message.value = "رجع الترتيب الأبجدي"
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر إعادة الترتيب", e)
                _message.value = "تعذر إعادة الترتيب: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    fun setPrice(materialName: String, price: Double) {
        viewModelScope.launch {
            try {
                repo.setPrice(materialName, price, itemIdFor(materialName))
                _message.value = "تم حفظ السعر"
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر حفظ السعر", e)
                _message.value = "تعذر حفظ السعر: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    /** حفظ كل الأسعار المعدّلة دفعة واحدة في السحابة مع رسالة واحدة. */
    fun setPrices(prices: Map<String, Double>) {
        if (prices.isEmpty()) return
        val unitEntries = prices.entries.filter { it.key.contains(UNIT_PRICE_SEP) }
        val plain = prices.filterKeys { !it.contains(UNIT_PRICE_SEP) }
        viewModelScope.launch {
            try {
                if (plain.isNotEmpty()) repo.setPrices(plain, plain.keys.associateWith { itemIdFor(it) })
                unitEntries.forEach { e ->
                    val i = e.key.indexOf(UNIT_PRICE_SEP)
                    repo.setUnitPrice(e.key.substring(0, i), e.key.substring(i + UNIT_PRICE_SEP.length), e.value)
                }
                _message.value = if (prices.size == 1) "تم حفظ السعر" else "تم حفظ ${prices.size} أسعار"
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر حفظ الأسعار", e)
                _message.value = "تعذر حفظ الأسعار: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    fun setUnitPrice(name: String, unit: String, price: Double) {
        viewModelScope.launch {
            try {
                repo.setUnitPrice(name, unit, price)
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر حفظ سعر الوحدة", e)
                _message.value = "تعذر حفظ السعر: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    fun setProfitPercent(name: String, percent: Double?) {
        viewModelScope.launch {
            try {
                repo.setProfitPercent(name, percent)
                _message.value = if (percent == null) "تمت إزالة نسبة الربح" else "تم حفظ نسبة الربح"
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر حفظ نسبة الربح", e)
                if (e is CancellationException) throw e
                _message.value = "تعذر حفظ نسبة الربح: ${e.message ?: "تحقق من الاتصال"}"
            }
        }
    }

    fun addCatalogItem(name: String, group: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                if (repo.catalogNameExists(name)) {
                    _message.value = "\"$name\" موجودة بالقائمة مسبقاً"
                    onDone(false)
                    return@launch
                }
                repo.addCatalogItem(name, group)
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذرت الإضافة", e)
                _message.value = "تعذرت الإضافة: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    /**
     * FEATURE ADDED ("تعديل المواد الثابتة بعد إضافتها"): renames a fixed
     * catalog entry. Blocks renaming to a name that already exists
     * elsewhere in the catalog, same duplicate check as adding a new one -
     * but allows saving with no change (renaming "X" to "X" again).
     */
    fun updateCatalogItem(id: String, currentName: String, newName: String, group: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                if (newName != currentName && repo.catalogNameExists(newName)) {
                    _message.value = "\"$newName\" موجودة بالقائمة مسبقاً"
                    onDone(false)
                    return@launch
                }
                repo.updateCatalogItem(id, newName, group)
                if (newName.trim() != currentName.trim()) {
                    val linked = uiState.value.materials
                        .filter { it.itemId == id || (it.itemId.isEmpty() && it.name.trim() == currentName.trim()) }
                        .map { it.id }
                    if (linked.isNotEmpty()) {
                        uiState.value.materials.filter { it.id in linked }.forEach { markWrittenHere(it.id, newName, it.quantity, it.unit) }
                        try { repo.renameMaterialRows(linked, newName) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
                    }
                    try { repo.renameItemRecords(currentName, newName, id) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
                }
                if (newName != currentName) {
                    finderStore.rename(currentName, newName) { learnVersion.update { it + 1 } }
                }
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر التعديل", e)
                _message.value = "تعذر التعديل: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    fun renameCatalogGroup(oldName: String, newName: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val target = newName.trim()
                val ids = catalog.value.filter { it.group == oldName }.map { it.id }
                if (target.isNotEmpty() && ids.isNotEmpty()) repo.setCatalogGroup(ids, target)
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر التعديل", e)
                _message.value = "تعذر التعديل: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    fun setGroupMembers(group: String, selectedIds: Set<String>, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val current = catalog.value.filter { it.group.trim() == group }.map { it.id }.toSet()
                val toAdd = (selectedIds - current).toList()
                val toRemove = (current - selectedIds).toList()
                if (toAdd.isNotEmpty()) repo.setCatalogGroup(toAdd, group)
                if (toRemove.isNotEmpty()) repo.setCatalogGroup(toRemove, "")
                InstantBackupWorker.requestNow(getApplication())
                onDone(true)
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر الحفظ", e)
                _message.value = "تعذر الحفظ: ${e.message ?: "تحقق من الاتصال"}"
                onDone(false)
            }
        }
    }

    fun deleteCatalogGroup(name: String) {
        viewModelScope.launch {
            try {
                val ids = catalog.value.filter { it.group == name }.map { it.id }
                if (ids.isNotEmpty()) repo.setCatalogGroup(ids, "")
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر الحذف", e)
                _message.value = "تعذر الحذف: ${e.message}"
            }
        }
    }

    fun deleteCatalogItem(id: String) {
        viewModelScope.launch {
            try {
                repo.deleteCatalogItem(id)
                InstantBackupWorker.requestNow(getApplication())
            } catch (e: Exception) {
                WriteErrorLog.record("المواد", "تعذر الحذف", e)
                _message.value = "تعذر الحذف: ${e.message}"
            }
        }
    }
}
