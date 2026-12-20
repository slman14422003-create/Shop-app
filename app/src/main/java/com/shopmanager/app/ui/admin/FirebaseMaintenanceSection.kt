package com.shopmanager.app.ui.admin

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.FirebaseDiagnostics
import com.shopmanager.app.data.history.WriteErrorLog
import com.shopmanager.app.ui.common.AppFootnote
import com.shopmanager.app.ui.common.AppPillButton
import com.shopmanager.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun FirebaseMaintenanceSections(onCopyReport: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = LocalSemanticColors.current

    var auth by remember { mutableStateOf<FirebaseDiagnostics.AuthInfo?>(null) }
    var probes by remember { mutableStateOf<List<FirebaseDiagnostics.CollectionProbe>?>(null) }
    var issues by remember { mutableStateOf<List<FirebaseDiagnostics.Issue>?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { auth = FirebaseDiagnostics.authInfo() }

    fun launchOp(tag: String, block: suspend () -> Pair<Boolean, String>) {
        if (busy != null) return
        busy = tag
        message = null
        scope.launch {
            message = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false to (e.message ?: e.javaClass.simpleName)
            }
            auth = FirebaseDiagnostics.authInfo()
            busy = null
        }
    }

    fun sessionMessage(code: String): Pair<Boolean, String> = when {
        code == "TOKEN_REFRESHED" -> true to "تم تجديد رمز الدخول بنجاح"
        code == "SESSION_CREATED" -> true to "تم إنشاء جلسة دخول جديدة"
        code == "SESSION_RECREATED" -> true to "فشل تجديد الرمز فأُعيد إنشاء الجلسة بنجاح"
        else -> false to "تعذّر إصلاح الجلسة: $code"
    }

    fun report(): String = buildString {
        appendLine("تقرير Firebase")
        val a = auth
        if (a != null) {
            appendLine("الجلسة: ${if (a.hasSession) "نشطة" else "غير موجودة"} | ${if (a.anonymous) "مجهول" else "حساب"} | uid=${a.uid.take(8)} | الرمز=${a.detail} | عمره ${a.tokenAgeMinutes ?: "—"} د")
        }
        probes?.forEach { p ->
            appendLine("${p.collection}: عدد=${p.count ?: "—"} | قراءة=${p.readError ?: "OK"} | كتابة=${p.writeState}")
        }
        issues?.let { list ->
            appendLine("المستندات الناقصة: ${list.size}")
            list.take(50).forEach { appendLine("${it.collection}/${it.docId} | ${it.label} | ${it.problem}") }
        }
        WriteErrorLog.all(context).take(20).forEach { e ->
            appendLine("${e.source} | ${e.operation} | ${e.code} | ${e.message} | ${e.detail}")
        }
    }

    AdminSection(title = "جلسة Firebase والصلاحيات", icon = Icons.Default.Lock) {
        val a = auth
        val ok = a != null && a.hasSession && a.tokenOk
        AdminGroup(
            { shape ->
                InfoRow(
                    "جلسة الدخول",
                    when {
                        a == null -> "…"
                        !a.hasSession -> "غير موجودة"
                        a.tokenOk -> "نشطة"
                        else -> "رمز غير صالح (${a.detail})"
                    },
                    shape
                )
            },
            { shape -> InfoRow("نوع الحساب", if (a == null || !a.hasSession) "—" else if (a.anonymous) "مجهول" else "حساب مسجّل", shape) },
            { shape -> InfoRow("المعرّف", if (a == null || !a.hasSession) "—" else a.uid.take(8) + "…", shape) },
            { shape -> InfoRow("عمر رمز الدخول", a?.tokenAgeMinutes?.let { "$it دقيقة" } ?: "—", shape) }
        )
        AdminGroup(
            { shape ->
                ActionRow(
                    shape = shape,
                    title = "تجديد جلسة الدخول",
                    subtitle = "يجدّد الرمز، وإن فشل يعيد إنشاء الدخول المجهول من جديد.",
                    busy = busy == "session",
                    onClick = { launchOp("session") { sessionMessage(FirebaseDiagnostics.repairSession()) } }
                )
            },
            { shape ->
                ActionRow(
                    shape = shape,
                    title = "فحص الصلاحيات (قراءة وكتابة)",
                    subtitle = "يقرأ كل مجموعة من الخادم ويجرّب كتابة بلا تغيير في أول مستند، ويبيّن أي مجموعة ترفضها القواعد.",
                    busy = busy == "probe",
                    onClick = {
                        launchOp("probe") {
                            val result = FirebaseDiagnostics.probeCollections()
                            probes = result
                            val bad = result.count { !it.healthy }
                            if (result.isEmpty()) false to "Firebase غير جاهز بعد"
                            else if (bad == 0) true to "كل المجموعات (${result.size}) تقرأ وتكتب بشكل سليم"
                            else false to "يوجد $bad مجموعة فيها مشكلة — التفاصيل في القائمة أدناه"
                        }
                    }
                )
            }
        )
        probes?.takeIf { it.isNotEmpty() }?.let { list ->
            AdminGroup(
                *list.map { p ->
                    val row: @Composable (androidx.compose.ui.graphics.Shape) -> Unit = { shape ->
                        val value = if (p.readError != null) "قراءة مرفوضة (${p.readError})"
                        else "${p.count ?: "—"} مستند • ${FirebaseDiagnostics.writeStateLabel(p.writeState)}"
                        InfoRow(p.label, value, shape)
                    }
                    row
                }.toTypedArray()
            )
        }
        message?.takeIf { busy == null }?.let { (success, text) ->
            StatusLine(text, if (success) semantic.success else semantic.danger)
        }
        if (!ok && a != null) {
            StatusLine("لا توجد جلسة صالحة الآن؛ أي كتابة في هذه الحالة سترفضها القواعد.", semantic.danger)
        }
        AppFootnote(
            "إذا ظهرت مجموعة بكتابة مرفوضة وكانت الجلسة نشطة، فالقواعد المنشورة في Firebase أقدم من ملف firestore.rules الموجود في المشروع. " +
                "انسخ الملف إلى Firebase Console ← Firestore Database ← Rules ثم اضغط Publish."
        )
    }

    AdminSection(title = "صيانة Firebase", icon = Icons.Default.Storage) {
        val found = issues
        AdminGroup(
            { shape ->
                ActionRow(
                    shape = shape,
                    title = "فحص المستندات الناقصة",
                    subtitle = "يقرأ المواد والأسعار والعملاء والديون والملاحظات ويبحث عن حقول ناقصة أو بقيم غير صالحة تسبب رفض التعديل.",
                    busy = busy == "scan",
                    onClick = {
                        launchOp("scan") {
                            val result = FirebaseDiagnostics.scanIssues()
                            val list = result.getOrNull()
                            if (list == null) {
                                false to "تعذّر الفحص: ${FirebaseDiagnostics.errorCode(result.exceptionOrNull())}"
                            } else {
                                issues = list
                                if (list.isEmpty()) true to "لا توجد مستندات ناقصة" else false to "وُجد ${list.size} مستند فيه مشكلة"
                            }
                        }
                    }
                )
            },
            { shape ->
                ActionRow(
                    shape = shape,
                    title = if (found.isNullOrEmpty()) "إصلاح المستندات الناقصة" else "إصلاح المستندات الناقصة (${found.size})",
                    subtitle = "يكمل الحقول الناقصة بقيم افتراضية آمنة ويقصّ القيم الزائدة. نفّذ الفحص أولاً.",
                    busy = busy == "repair",
                    onClick = {
                        val list = issues
                        if (list.isNullOrEmpty()) {
                            message = false to "نفّذ «فحص المستندات الناقصة» أولاً"
                        } else {
                            launchOp("repair") {
                                val result = FirebaseDiagnostics.repairIssues(list)
                                val done = result.getOrNull()
                                if (done == null) {
                                    false to "تعذّر الإصلاح: ${FirebaseDiagnostics.errorCode(result.exceptionOrNull())}"
                                } else {
                                    issues = emptyList()
                                    true to "تم إصلاح $done مستند"
                                }
                            }
                        }
                    }
                )
            },
            { shape ->
                ActionRow(
                    shape = shape,
                    title = "التحقق من وصول الكتابات المعلّقة",
                    subtitle = "ينتظر حتى 8 ثوانٍ ليرى إن كانت كل الكتابات المحلية وصلت إلى الخادم.",
                    busy = busy == "pending",
                    onClick = {
                        launchOp("pending") {
                            if (FirebaseDiagnostics.waitForPendingWrites()) true to "كل الكتابات وصلت إلى الخادم"
                            else false to "ما زالت هناك كتابات معلّقة: غالباً لا يوجد إنترنت أو رفضتها القواعد"
                        }
                    }
                )
            },
            { shape ->
                ActionRow(
                    shape = shape,
                    title = "إعادة اتصال Firestore",
                    subtitle = "يقطع الاتصال بالخادم ثم يعيده دون المساس بالبيانات.",
                    busy = busy == "reconnect",
                    onClick = {
                        launchOp("reconnect") {
                            val result = FirebaseDiagnostics.reconnect()
                            if (result.isSuccess) true to "أُعيد الاتصال بنجاح"
                            else false to "تعذّرت إعادة الاتصال: ${FirebaseDiagnostics.errorCode(result.exceptionOrNull())}"
                        }
                    }
                )
            },
            { shape ->
                ActionRow(
                    shape = shape,
                    title = if (confirmClear) "اضغط مرة أخرى للتأكيد" else "مسح كاش Firestore المحلي وإعادة التشغيل",
                    subtitle = "يحذف النسخة المخزّنة على الجهاز وتُعاد من الخادم. أي كتابة لم تصل بعد إلى الخادم ستضيع.",
                    busy = busy == "clear",
                    onClick = {
                        if (!confirmClear) {
                            confirmClear = true
                        } else {
                            confirmClear = false
                            launchOp("clear") {
                                val result = FirebaseDiagnostics.clearLocalCache()
                                if (result.isSuccess) {
                                    val relaunch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                    relaunch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    if (relaunch != null) context.startActivity(relaunch)
                                    android.os.Process.killProcess(android.os.Process.myPid())
                                    true to "تم مسح الكاش"
                                } else {
                                    false to "تعذّر مسح الكاش: ${FirebaseDiagnostics.errorCode(result.exceptionOrNull())}"
                                }
                            }
                        }
                    }
                )
            }
        )
        if (found != null && found.isNotEmpty()) {
            AdminGroup(
                *found.take(8).map { issue ->
                    val row: @Composable (androidx.compose.ui.graphics.Shape) -> Unit = { shape ->
                        InfoRow("${FirebaseDiagnostics.labelOf(issue.collection)}: ${issue.label}", issue.problem, shape)
                    }
                    row
                }.toTypedArray()
            )
            if (found.size > 8) AppFootnote("و ${found.size - 8} مستند آخر؛ تظهر كلها في التقرير المنسوخ.")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppPillButton(
                label = "نسخ تقرير Firebase",
                tonal = true,
                icon = Icons.Default.ContentCopy,
                onClick = { onCopyReport(report()) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
