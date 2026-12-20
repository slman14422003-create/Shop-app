package com.shopmanager.app.ui.admin

import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.AppTopBarBackButton
import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.shopmanager.app.ui.common.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.history.WriteErrorLog
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.security.AdminPasswordRepository
import com.shopmanager.app.data.security.PinAttemptThrottle
import com.shopmanager.app.data.performance.PerformanceMode
import com.shopmanager.app.data.settings.SettingsRepository
import com.shopmanager.app.data.updates.AppVersionInfo
import com.shopmanager.app.data.updates.RemoteUpdateConfig
import com.shopmanager.app.data.updates.UpdateCheckResult
import com.shopmanager.app.data.updates.UpdateChecker
import com.shopmanager.app.ui.common.AppFootnote
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppPillButton
import com.shopmanager.app.ui.common.AppRowSurface
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSectionGap
import com.shopmanager.app.ui.common.AppTextField
import com.shopmanager.app.ui.common.groupedRowShape
import com.shopmanager.app.ui.debts.DebtsViewModel
import com.shopmanager.app.ui.materials.MaterialsViewModel
import com.shopmanager.app.ui.notes.NotesViewModel
import com.shopmanager.app.ui.theme.ClaudeOrangeDark
import com.shopmanager.app.ui.theme.ClaudeOrangeLight
import com.shopmanager.app.ui.theme.LocalIsDarkTheme
import com.shopmanager.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shopmanager.app.util.DateFormats
import java.util.Locale
import com.shopmanager.app.data.performance.MotionSpecs

/**
 * لوحة المطوّر (سرية): تُفتح فقط من زر القائمة الجانبية بعد التحقق بالبصمة
 * (أو كلمة المرور كبديل) — راجع MainActivity. تضبط رابط التحديثات الذي يقرأ منه
 * زر "تحقق من التحديثات" في الإعدادات، وتعطي قراءة سريعة لحالة المزامنة
 * ومعلومات الجهاز دون الحاجة لـ Android Studio أو logcat.
 *
 * التصميم بلغة الإعدادات نفسها: عناوين أقسام رمادية صغيرة، وصفوف مسطّحة
 * متلاصقة (أول/وسط/أخير) على surfaceContainerHigh، وأزرار حبّة بعرض كامل،
 * ورسائل الحالة كسطور رمادية صغيرة تحت المجموعة بدل بطاقات ضخمة بنصوص طويلة.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    onBack: () -> Unit,
    debtsViewModel: DebtsViewModel? = null,
    materialsViewModel: MaterialsViewModel? = null,
    notesViewModel: NotesViewModel? = null
) {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val appVersion = remember { AppVersionInfo.current(context) }
    val performanceTier = LocalPerformanceTier.current
    val semantic = LocalSemanticColors.current

    var manifestUrl by remember { mutableStateOf(settings.updateManifestUrl) }
    var forceUpdateEnabled by remember { mutableStateOf(settings.forceUpdateEnabled) }
    // مفتاح "التحديث الاختياري" العام المخزّن في Firebase (null = جارِ التحميل).
    var optionalUpdateEnabled by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        RemoteUpdateConfig.read(context).onSuccess { optionalUpdateEnabled = it }
            .onFailure { optionalUpdateEnabled = true }
    }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    // (نجح؟، النص) — اللون يتبع النتيجة بدل الاعتماد على رموز إيموجي.
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isClearingCache by remember { mutableStateOf(false) }
    var cacheClearedMessage by remember { mutableStateOf<String?>(null) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    // سجل أخطاء الكتابة (محلي لهذا الجهاز) — يتحدّث فور تسجيل أي خطأ جديد.
    val writeErrorVersion by WriteErrorLog.version.collectAsStateWithLifecycle()
    val writeErrors = remember(writeErrorVersion) { WriteErrorLog.all(context) }
    var showAllWriteErrors by remember { mutableStateOf(false) }
    var writeErrorsMessage by remember { mutableStateOf<String?>(null) }
    val writeErrorTimeFormat = remember { DateFormats.get("yyyy/MM/dd — HH:mm:ss", Locale.US) }

    val debtsSyncError = debtsViewModel?.hasSyncError?.collectAsStateWithLifecycle(initialValue = false)?.value ?: false
    val materialsSyncError = materialsViewModel?.hasSyncError?.collectAsStateWithLifecycle(initialValue = false)?.value ?: false
    val notesSyncError = notesViewModel?.hasSyncError?.collectAsStateWithLifecycle(initialValue = false)?.value ?: false

    // أعداد البيانات الحية (من نفس حالات الشاشات، بلا أي قراءة إضافية من Firebase).
    val debtsState = debtsViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val materialsState = materialsViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val notesState = notesViewModel?.uiState?.collectAsStateWithLifecycle()?.value

    // أدوات المطوّر
    var isProbingFirebase by remember { mutableStateOf(false) }
    var firebaseProbe by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isPingingProxy by remember { mutableStateOf(false) }
    var proxyResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var throttleMessage by remember { mutableStateOf<String?>(null) }
    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(isClearingCache) {
        if (!isClearingCache) {
            cacheBytes = withContext(Dispatchers.IO) {
                context.cacheDir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
            }
        }
    }
    val memoryLabel = remember {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        "$usedMb MB من $maxMb MB"
    }

    val lastCheckLabel = remember(settings.lastUpdateCheckAt) {
        val ts = settings.lastUpdateCheckAt
        if (ts == 0L) "لم يتم التحقق بعد"
        // 12-hour clock — "a" renders as ص/م in Arabic locale.
        else DateFormats.get("yyyy/MM/dd — h:mm a", Locale("ar")).format(java.util.Date(ts))
    }

    fun testManifestNow() {
        isTesting = true
        testResult = null
        scope.launch {
            testResult = when (val result = UpdateChecker.check(context, manifestUrl)) {
                is UpdateCheckResult.UpToDate ->
                    true to "الرابط يعمل — لا يوجد تحديث أحدث من (${result.current.name})"
                is UpdateCheckResult.UpdateAvailable ->
                    true to ("الرابط يعمل — يوجد تحديث: ${result.manifest.versionName} (كود ${result.manifest.versionCode})\n" +
                        "رابط APK: ${result.manifest.apkUrl}")
                is UpdateCheckResult.Failed -> false to "فشل: ${result.reason}"
            }
            isTesting = false
        }
    }

    fun probeFirebaseNow() {
        isProbingFirebase = true
        firebaseProbe = null
        scope.launch {
            val probe = AdminPasswordRepository.probe()
            firebaseProbe = when {
                !probe.reachable -> false to "فشل الاتصال بـ Firebase بعد ${probe.latencyMs}ms — ${probe.detail}"
                !probe.passwordConfigured -> false to "Firebase متصل (${probe.latencyMs}ms) لكن ${probe.detail}"
                else -> true to "Firebase متصل — استجاب خلال ${probe.latencyMs}ms، ${probe.detail}"
            }
            isProbingFirebase = false
        }
    }

    fun pingProxyNow() {
        isPingingProxy = true
        proxyResult = null
        scope.launch {
            proxyResult = UpdateChecker.pingProxy()
            isPingingProxy = false
        }
    }

    fun writeErrorsText(): String = buildString {
        appendLine("سجل أخطاء الكتابة — ${Build.MANUFACTURER} ${Build.MODEL} — ${appVersion.name} (كود ${appVersion.code})")
        writeErrors.forEach { e ->
            appendLine(
                "${writeErrorTimeFormat.format(java.util.Date(e.time))} | ${e.source} | ${e.operation} | ${e.code}" +
                    if (e.message.isNotBlank()) " | ${e.message}" else ""
            )
        }
    }

    fun systemInfoText(): String = buildString {
        appendLine("إدارة المحل — معلومات تشخيصية")
        appendLine("الإصدار: ${appVersion.name} (كود ${appVersion.code})")
        appendLine("الحزمة: ${context.packageName}")
        appendLine("الجهاز: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("نظام أندرويد: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("مستوى الأداء: ${performanceTier}")
        appendLine("تفضيل الأداء: ${settings.performanceMode}")
        appendLine("مزامنة الديون: ${if (debtsSyncError) "خطأ" else "سليمة"}")
        appendLine("مزامنة المواد: ${if (materialsSyncError) "خطأ" else "سليمة"}")
        appendLine("مزامنة الملاحظات: ${if (notesSyncError) "خطأ" else "سليمة"}")
        appendLine("العملاء: ${debtsState?.totalPersons ?: "—"} | سجلات الديون: ${debtsState?.totalDebts ?: "—"}")
        appendLine("المواد: ${materialsState?.materials?.size ?: "—"} | الأسعار: ${materialsState?.prices?.size ?: "—"}")
        appendLine("الملاحظات: ${notesState?.notes?.size ?: "—"}")
        appendLine("أخطاء الكتابة المسجّلة: ${writeErrors.size}")
        appendLine("ذاكرة التطبيق: $memoryLabel")
        appendLine("رابط التحديثات: ${manifestUrl.ifBlank { "غير معيّن" }}")
    }

    val topBarScroll = rememberAppTopBarScroll()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.connection),
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = "لوحة المطوّر",
                scroll = topBarScroll,
                navigation = { AppTopBarBackButton(onBack) }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = AppScreenPadding, end = AppScreenPadding, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(AppSectionGap)
        ) {
            AppFootnote("هذه الشاشة مخصصة لتطوير التطبيق فقط — المستخدم العادي لا يصل إليها.")

            AdminStatusTiles(
                items = listOf(
                    "الديون" to !debtsSyncError,
                    "المواد" to !materialsSyncError,
                    "الملاحظات" to !notesSyncError
                ),
                success = semantic.success,
                danger = semantic.danger
            )

            // ------------------------------------------------------------------
            // رابط التحديثات
            // ------------------------------------------------------------------
            AdminSection(title = "رابط التحديثات (GitHub Release)", icon = Icons.Default.Link) {
                AdminGroup(
                    { shape ->
                        SwitchRow(
                            shape = shape,
                            title = "السماح بالتحديث الإجباري",
                            subtitle = "التحديث اختياري افتراضياً (تحديث الآن / لاحقاً). يصبح إجبارياً فقط إذا وضعت العلامة [force] في وصف الإصدار على GitHub وكان هذا الخيار مفعّلاً. عند الإيقاف يُعامَل أي تحديث كاختياري.",
                            checked = forceUpdateEnabled,
                            onCheckedChange = {
                                forceUpdateEnabled = it
                                settings.forceUpdateEnabled = it
                                savedMessage = if (it) "تم تفعيل التحديث الإجباري" else "تم إيقاف التحديث الإجباري"
                            }
                        )
                    },
                    { shape ->
                        SwitchRow(
                            shape = shape,
                            title = "إظهار التحديث الاختياري للجميع",
                            subtitle = "مرتبط بـ Firebase: عند الإيقاف لا يظهر مربع \"تحديث الآن / لاحقاً\" عند فتح التطبيق لدى كل المستخدمين وليس جهازك فقط. " +
                                "زر \"تحقق من التحديثات\" في الإعدادات والتحديث الإجباري لا يتأثران.",
                            checked = optionalUpdateEnabled ?: true,
                            onCheckedChange = { wanted ->
                                val previous = optionalUpdateEnabled
                                if (previous != null) {
                                    optionalUpdateEnabled = wanted
                                    scope.launch {
                                        RemoteUpdateConfig.write(context, wanted)
                                            .onSuccess {
                                                savedMessage = if (wanted) "تم تفعيل التحديث الاختياري للجميع" else "تم إيقاف التحديث الاختياري للجميع"
                                            }
                                            .onFailure {
                                                optionalUpdateEnabled = previous
                                                savedMessage = "تعذر الحفظ على Firebase — تأكد من الاتصال وقواعد الأمان (${it.message ?: "خطأ"})"
                                            }
                                    }
                                }
                            }
                        )
                    },
                    { shape ->
                        AppTextField(
                            value = manifestUrl,
                            onValueChange = { manifestUrl = it; savedMessage = null },
                            label = "رابط التحديثات",
                            placeholder = "https://...",
                            singleLine = true,
                            shape = shape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                AppFootnote("آخر تحقق ناجح: $lastCheckLabel")
                AppFootnote(
                    "الرابط معبّى تلقائياً من مستودع GitHub وقت البناء على CI، فلا حاجة للصقه يدوياً. " +
                        "زر \"تحقق من التحديثات\" بالإعدادات يقرأ منه ويحمّل shop-manager-release.apk من أحدث إصدار منشور. " +
                        "يمكن استبداله برابط JSON مخصص بالشكل: " +
                        "{\"versionCode\":2,\"versionName\":\"1.1.0\",\"apkUrl\":\"...\",\"notes\":\"...\"}"
                )

                AppPillButton(
                    label = "حفظ الرابط",
                    onClick = {
                        settings.updateManifestUrl = manifestUrl
                        savedMessage = "تم الحفظ"
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppPillButton(
                        label = "الرابط التلقائي",
                        tonal = true,
                        onClick = {
                            settings.resetUpdateManifestUrlToDefault()
                            manifestUrl = settings.updateManifestUrl
                            savedMessage = "تمت إعادة الرابط التلقائي"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AppPillButton(
                        label = if (isTesting) "جارٍ الاختبار..." else "اختبار الآن",
                        tonal = true,
                        enabled = !isTesting,
                        onClick = { testManifestNow() },
                        modifier = Modifier.weight(1f)
                    )
                }

                AppPillButton(
                    label = if (isPingingProxy) "جارٍ اختبار الوكيل..." else "اختبار وكيل Cloudflare",
                    tonal = true,
                    enabled = !isPingingProxy,
                    onClick = { pingProxyNow() },
                    modifier = Modifier.fillMaxWidth()
                )

                savedMessage?.let { StatusLine(it, semantic.success) }
                testResult?.let { (ok, text) ->
                    StatusLine(text, if (ok) semantic.success else semantic.danger)
                }
                proxyResult?.let { (ok, text) ->
                    StatusLine(text, if (ok) semantic.success else semantic.danger)
                }
            }

            // ------------------------------------------------------------------
            // حالة الخادم والمزامنة
            // ------------------------------------------------------------------
            AdminSection(title = "حالة الخادم والمزامنة", icon = Icons.Default.CloudSync) {
                AdminGroup(
                    { shape ->
                        StatusRow("مزامنة الديون", ok = !debtsSyncError, shape = shape)
                    },
                    { shape ->
                        StatusRow("مزامنة المواد", ok = !materialsSyncError, shape = shape)
                    },
                    { shape ->
                        StatusRow("مزامنة الملاحظات", ok = !notesSyncError, shape = shape)
                    }
                )
                AppPillButton(
                    label = "إعادة المزامنة",
                    tonal = true,
                    onClick = {
                        debtsViewModel?.refresh()
                        materialsViewModel?.refresh()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ------------------------------------------------------------------
            // سجل أخطاء الكتابة
            // ------------------------------------------------------------------
            AdminSection(title = "سجل أخطاء الكتابة", icon = Icons.Default.Warning) {
                val shownWriteErrors = if (showAllWriteErrors) writeErrors else writeErrors.take(10)
                if (shownWriteErrors.isEmpty()) {
                    AdminGroup({ shape -> InfoRow("الحالة", "لا توجد أخطاء كتابة", shape) })
                } else {
                    AdminGroup(
                        *shownWriteErrors.map { entry ->
                            val row: @Composable (Shape) -> Unit = { shape ->
                                WriteErrorRow(entry, writeErrorTimeFormat.format(java.util.Date(entry.time)), shape)
                            }
                            row
                        }.toTypedArray()
                    )
                }
                AppFootnote(
                    "يسجّل كل فشل كتابة على هذا الجهاز: رفض قواعد Firestore (PERMISSION_DENIED)، انتهاء مهلة الكتابة، " +
                        "كتابة بقيت معلّقة ثم رفضها الخادم لاحقاً، وفشل تسجيل العملية في سجل الديون. آخر 200 خطأ فقط."
                )
                if (writeErrors.size > 10) {
                    AppPillButton(
                        label = if (showAllWriteErrors) "عرض الأحدث فقط" else "عرض كل الأخطاء (${writeErrors.size})",
                        tonal = true,
                        onClick = { showAllWriteErrors = !showAllWriteErrors },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (writeErrors.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppPillButton(
                            label = "نسخ السجل",
                            tonal = true,
                            icon = Icons.Default.ContentCopy,
                            onClick = {
                                clipboard.setText(AnnotatedString(writeErrorsText()))
                                writeErrorsMessage = "تم نسخ سجل الأخطاء"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        AppPillButton(
                            label = "مسح السجل",
                            tonal = true,
                            onClick = {
                                WriteErrorLog.clear(context)
                                showAllWriteErrors = false
                                writeErrorsMessage = "تم مسح سجل الأخطاء"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                writeErrorsMessage?.let { StatusLine(it, semantic.success) }
            }

            // ------------------------------------------------------------------
            // البيانات والاتصال (أدوات المطوّر)
            // ------------------------------------------------------------------
            AdminSection(title = "البيانات والاتصال", icon = Icons.Default.Storage) {
                val dash = "—"
                val dataRows = listOf(
                    "العملاء" to (debtsState?.totalPersons?.toString() ?: dash),
                    "سجلات الديون" to (debtsState?.totalDebts?.toString() ?: dash),
                    "المواد (النواقص)" to (materialsState?.materials?.size?.toString() ?: dash),
                    "الأسعار المحفوظة" to (materialsState?.prices?.size?.toString() ?: dash),
                    "الملاحظات" to (notesState?.notes?.size?.toString() ?: dash)
                )
                AdminGroup(
                    *dataRows.map { (label, value) ->
                        val row: @Composable (Shape) -> Unit = { shape -> InfoRow(label, value, shape) }
                        row
                    }.toTypedArray()
                )
                AdminGroup(
                    { shape ->
                        ActionRow(
                            shape = shape,
                            title = "اختبار اتصال Firebase",
                            subtitle = "يقيس زمن الاستجابة ويتأكد أن الاتصال والقواعد يعملان.",
                            busy = isProbingFirebase,
                            onClick = { probeFirebaseNow() }
                        )
                    }
                )
                firebaseProbe?.let { (ok, text) ->
                    StatusLine(text, if (ok) semantic.success else semantic.danger)
                }
            }

            // ------------------------------------------------------------------
            // أدوات المطوّر
            // ------------------------------------------------------------------
            AdminSection(title = "أدوات المطوّر", icon = Icons.Default.Build) {
                AdminGroup(
                    { shape -> InfoRow("ذاكرة التطبيق (RAM)", memoryLabel, shape) },
                    { shape ->
                        InfoRow(
                            "حجم الذاكرة المؤقتة",
                            cacheBytes?.let { android.text.format.Formatter.formatShortFileSize(context, it) } ?: "…",
                            shape
                        )
                    },
                    { shape ->
                        ActionRow(
                            shape = shape,
                            title = "تصفير محاولات دخول اللوحة",
                            subtitle = "يلغي القفل المؤقت بعد المحاولات الخاطئة لكلمة المرور.",
                            busy = false,
                            onClick = {
                                PinAttemptThrottle(context, "shop_manager_admin_throttle").registerSuccess()
                                throttleMessage = "تم تصفير المحاولات وإلغاء القفل"
                            }
                        )
                    }
                )
                throttleMessage?.let { StatusLine(it, semantic.success) }
                AppFootnote(
                    "كلمة مرور اللوحة تُغيَّر من Firebase فقط: Authentication ← Users ← حساب المسؤول. " +
                        "لا تُخزَّن أي كلمة مرور داخل قاعدة البيانات."
                )
            }

            // ------------------------------------------------------------------
            // معلومات النظام
            // ------------------------------------------------------------------
            AdminSection(title = "معلومات النظام", icon = Icons.Default.PhoneAndroid) {
                val rows = listOf(
                    "الإصدار" to "${appVersion.name} (كود ${appVersion.code})",
                    "الحزمة" to context.packageName,
                    "الجهاز" to "${Build.MANUFACTURER} ${Build.MODEL}",
                    "أندرويد" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    "مستوى الأداء المكتشف" to performanceTier.toString(),
                    "تفضيل الأداء" to performanceModeLabel(settings.performanceMode)
                )
                AdminGroup(
                    *rows.map { (label, value) ->
                        val row: @Composable (Shape) -> Unit = { shape -> InfoRow(label, value, shape) }
                        row
                    }.toTypedArray()
                )
                AppPillButton(
                    label = "نسخ معلومات التشخيص",
                    tonal = true,
                    icon = Icons.Default.ContentCopy,
                    onClick = {
                        clipboard.setText(AnnotatedString(systemInfoText()))
                        copiedMessage = "تم نسخ المعلومات"
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                copiedMessage?.let { StatusLine(it, semantic.success) }
            }

            // ------------------------------------------------------------------
            // صيانة
            // ------------------------------------------------------------------
            AdminSection(title = "صيانة", icon = Icons.Default.CleaningServices) {
                AdminGroup(
                    { shape ->
                        ActionRow(
                            shape = shape,
                            title = "مسح الذاكرة المؤقتة",
                            subtitle = "تنزيلات التحديث السابقة وصور المشاركة المؤقتة — لا يمسح بيانات الديون أو المواد.",
                            busy = isClearingCache,
                            onClick = {
                                isClearingCache = true
                                cacheClearedMessage = null
                                scope.launch {
                                    val cleared = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        context.cacheDir?.deleteRecursively() ?: false
                                    }
                                    cacheClearedMessage = if (cleared) "تم مسح الذاكرة المؤقتة" else "لا يوجد شيء لمسحه"
                                    isClearingCache = false
                                }
                            }
                        )
                    }
                )
                cacheClearedMessage?.let { StatusLine(it, semantic.success) }
            }

            Spacer(Modifier.size(8.dp))
        }
    }
}

private fun performanceModeLabel(mode: PerformanceMode): String = when (mode) {
    PerformanceMode.AUTO -> "تلقائي"
    PerformanceMode.HIGH -> "مرتفع"
    PerformanceMode.LOW -> "منخفض"
}

// ============================================================================
// مكوّنات اللوحة (بنفس منطق SettingsGroup/SettingsRow دون ربطها بالإعدادات)
// ============================================================================

/** قسم قابل للطي: رأس بأيقونة داخل مربع ملوّن وسهم يدور، والمحتوى ينفتح/ينطوي بنابض ناعم. */
@Composable
internal fun AdminSection(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    val startOpen = title == "حالة الخادم والمزامنة" || title == "أدوات المطوّر"
    var expanded by androidx.compose.runtime.saveable.rememberSaveable(title) { mutableStateOf(startOpen) }
    val accent = com.shopmanager.app.ui.theme.LocalThemeAccent.current
    val cs = MaterialTheme.colorScheme
    val chevron = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MotionSpecs.appleSpring(),
        label = "adminChevron"
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cs.surfaceContainerLow)
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevron.value }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(MotionSpecs.expandSpring()) + fadeIn(MotionSpecs.contentTween()),
            exit = shrinkVertically(MotionSpecs.expandSpring()) + fadeOut(MotionSpecs.contentTween())
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                content()
            }
        }
    }
}

/** بلاطات حالة سريعة أعلى اللوحة: نقطة ملوّنة + اسم الخدمة + سليمة/خطأ. */
@Composable
private fun AdminStatusTiles(items: List<Pair<String, Boolean>>, success: Color, danger: Color) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, ok) ->
            val c = if (ok) success else danger
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(11.dp).clip(CircleShape).background(c))
                }
                Spacer(Modifier.height(8.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Text(if (ok) "سليمة" else "خطأ", style = MaterialTheme.typography.labelSmall, color = c)
            }
        }
    }
}

/** يجمع الصفوف متلاصقة: الأول فقط بزوايا علوية كبيرة والأخير فقط بزوايا سفلية كبيرة. */
@Composable
internal fun AdminGroup(vararg rows: @Composable (Shape) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppGroupGap)) {
        val last = rows.lastIndex
        rows.forEachIndexed { index, row -> row(groupedRowShape(index, last)) }
    }
}

@Composable
internal fun InfoRow(label: String, value: String, shape: Shape) {
    AppRowSurface(shape = shape) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(16.dp))
            Text(
                value,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End
            )
        }
    }
}

/** صف خطأ كتابة: المصدر — العملية، ثم الوقت، ثم رمز الخطأ ورسالته بلون الخطر. */
@Composable
private fun WriteErrorRow(entry: WriteErrorLog.Entry, time: String, shape: Shape) {
    val semantic = LocalSemanticColors.current
    AppRowSurface(shape = shape) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                "${entry.source} — ${entry.operation}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                time,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                entry.code + if (entry.message.isNotBlank()) ": ${entry.message}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.danger
            )
        }
    }
}

/** صف حالة: نقطة ملوّنة + "سليمة"/"يوجد خطأ" في النهاية. */
@Composable
private fun StatusRow(label: String, ok: Boolean, shape: Shape) {
    val semantic = LocalSemanticColors.current
    val color = if (ok) semantic.success else semantic.danger
    AppRowSurface(shape = shape) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (ok) "سليمة" else "يوجد خطأ",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
    }
}

/** صف مفتاح: الصف كله قابل للّمس، والمفتاح للعرض فقط (نفس ألوان مفاتيح الإعدادات). */
@Composable
private fun SwitchRow(
    shape: Shape,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val accent = com.shopmanager.app.ui.theme.LocalThemeAccent.current
    AppRowSurface(
        shape = shape,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(!checked)
        }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accent,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}

/** صف إجراء قابل للّمس مع عنوان ووصف ومؤشر انتظار اختياري. */
@Composable
internal fun ActionRow(
    shape: Shape,
    title: String,
    subtitle: String,
    busy: Boolean,
    onClick: () -> Unit
) {
    AppRowSurface(shape = shape, onClick = { if (!busy) onClick() }) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .alpha(if (busy) 0.6f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (busy) {
                Spacer(Modifier.width(12.dp))
                com.shopmanager.app.ui.common.AppSpinner(
                    size = 20.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** رسالة حالة صغيرة ببطاقة مسطحة ونقطة ملوّنة (نجاح/فشل). تظهر بتلاشٍ مع تمدّد
 * رأسي سلس بدل القفز المفاجئ (لا تُركَّب أصلاً حين لا توجد رسالة فلا مسافات فارغة). */
@Composable
internal fun StatusLine(text: String, color: Color) {
    androidx.compose.runtime.LaunchedEffect(text) { com.shopmanager.app.ui.common.Flash.auto(text) }
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = MotionSpecs.expandEnter(),
        exit = ExitTransition.None
    ) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
