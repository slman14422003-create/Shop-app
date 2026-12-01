package com.shopmanager.app.ui.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import kotlinx.coroutines.withTimeoutOrNull

/** نافذة "تراجع" الافتراضية بعد الحذف السريع (~5 ثوانٍ). */
const val UNDO_WINDOW_MS = 5_000L

/**
 * Snackbar بزر "تراجع" ومدة عرض محددة. المدة يقرؤها [Flash.fromSnackbar] لأن كل رسائل
 * التطبيق تُعرض في كبسولة [FlashHost]؛ والمؤقّت هنا احتياط فقط حتى لا تبقى الرسالة معلّقة.
 */
internal class TimedUndoVisuals(
    override val message: String,
    val holdMs: Long
) : SnackbarVisuals {
    override val actionLabel: String = "تراجع"
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Indefinite
}

suspend fun SnackbarHostState.showWithOptionalUndo(message: String, hasUndo: Boolean, holdMs: Long? = null): Boolean {
    if (!hasUndo) {
        showSnackbar(message)
        return false
    }
    if (holdMs != null) {
        val result = withTimeoutOrNull(holdMs + 1_500L) { showSnackbar(TimedUndoVisuals(message, holdMs)) }
        return result == SnackbarResult.ActionPerformed
    }
    val result = showSnackbar(
        message = message,
        actionLabel = "تراجع",
        duration = SnackbarDuration.Short
    )
    return result == SnackbarResult.ActionPerformed
}
