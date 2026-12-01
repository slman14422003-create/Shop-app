package com.shopmanager.app.ui.debts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.debts.Debt
import com.shopmanager.app.ui.common.AppAmountHeroSize
import com.shopmanager.app.ui.common.AppAmountRowSize
import com.shopmanager.app.ui.common.AppCaptionLargeSize
import com.shopmanager.app.ui.common.AppCardLargeRadius
import com.shopmanager.app.ui.common.AppColorPillButton
import com.shopmanager.app.ui.common.AppGroupLargeRadius
import com.shopmanager.app.ui.common.AppMinTouchTarget
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.AppTextField
import com.shopmanager.app.ui.common.Text
import com.shopmanager.app.ui.common.appAccent
import com.shopmanager.app.ui.common.appAmountStyle
import com.shopmanager.app.ui.common.appOnAccent
import com.shopmanager.app.ui.common.tabular
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal fun plainAmount(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return ""
    return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}

private fun utcDayFormat(): SimpleDateFormat =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

private fun parseUtcDay(value: String): Long? =
    runCatching { utcDayFormat().parse(value.trim())?.time }.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDebtSheet(
    debt: Debt,
    onDismiss: () -> Unit,
    onSave: (amount: Double, date: String, note: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val currency = AppSettingsState.currencySymbol
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    var amountText by remember(debt.id) { mutableStateOf(plainAmount(debt.amount)) }
    var date by remember(debt.id) { mutableStateOf(debt.date) }
    var note by remember(debt.id) { mutableStateOf(debt.note) }
    var showDatePicker by remember { mutableStateOf(false) }

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val canSave = amount > 0 && date.isNotBlank()
    val amountStyle = appAmountStyle(AppAmountHeroSize)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = AppCardLargeRadius, topEnd = AppCardLargeRadius)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = AppScreenPadding, end = AppScreenPadding, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "تعديل الدين",
                modifier = Modifier.padding(horizontal = 6.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppGroupLargeRadius))
                    .background(cs.surfaceContainerHighest)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
                    BasicTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it in '0'..'9' || it == '.' }
                            if (filtered.count { it == '.' } <= 1 && filtered.length <= 15) amountText = filtered
                        },
                        singleLine = true,
                        textStyle = amountStyle.copy(color = cs.onSurface, textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(cs.onSurface),
                        modifier = Modifier.widthIn(min = 48.dp).width(IntrinsicSize.Min),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.Center) {
                                if (amountText.isEmpty()) {
                                    Text("0", style = amountStyle, color = cs.onSurfaceVariant)
                                }
                                inner()
                            }
                        }
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        currency,
                        style = appAmountStyle(AppAmountRowSize),
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier
                        .heightIn(min = AppMinTouchTarget)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .clickable(role = Role.Button) { showDatePicker = true }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        date,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = AppCaptionLargeSize).tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1
                    )
                }
            }

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "ملاحظة (اختياري)",
                leadingIcon = Icons.Default.Notes,
                singleLine = false,
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            AppColorPillButton(
                label = "حفظ التعديل",
                onClick = {
                    if (canSave) {
                        onSave(amount, date, note.trim())
                        close()
                    }
                },
                containerColor = appAccent(),
                contentColor = appOnAccent(),
                enabled = canSave,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth()
            )

            TextButton(
                onClick = close,
                modifier = Modifier.fillMaxWidth().heightIn(min = AppMinTouchTarget)
            ) {
                Text(
                    "إلغاء",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = parseUtcDay(date))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let { date = utcDayFormat().format(java.util.Date(it)) }
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = AppMinTouchTarget)
                ) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = AppMinTouchTarget)
                ) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
