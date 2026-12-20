package com.shopmanager.app.ui.debts

import com.shopmanager.app.data.performance.MotionSpecs
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import android.view.ViewTreeObserver
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import kotlin.math.abs
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Add
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import com.shopmanager.app.ui.common.avatarColorFor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.shopmanager.app.ui.common.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shopmanager.app.data.debts.Person
import com.shopmanager.app.ui.common.AppAmountHeroSize
import com.shopmanager.app.ui.common.AppAmountRowSize
import com.shopmanager.app.ui.common.AppCaptionLargeSize
import com.shopmanager.app.ui.common.AppCardLargeRadius
import com.shopmanager.app.ui.common.AppColorPillButton
import com.shopmanager.app.ui.common.AppMinTouchTarget
import com.shopmanager.app.ui.common.AppPillChip
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.AppTextField
import com.shopmanager.app.ui.common.rememberSmartSearch
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.appAccent
import com.shopmanager.app.ui.common.appAmountStyle
import com.shopmanager.app.ui.common.appOnAccent
import com.shopmanager.app.ui.common.tabular
import com.shopmanager.app.ui.theme.LocalSemanticColors
import com.shopmanager.app.util.DateFormats
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale

enum class QuickAddMode { DEBT, PAY }

data class QuickAddRequest(val mode: QuickAddMode, val personId: String? = null)

private const val MAX_DIGITS = 12

private fun todayString(): String = DateFormats.get("yyyy-MM-dd", Locale.US).format(Date())

private fun amountLabel(a: Double): String? = when {
    a > 0 -> Formatters.number(a)
    a < 0 -> "له " + Formatters.number(-a)
    else -> null
}

private fun keyLabel(key: String): String =
    key.map { Formatters.number((it - '0').toDouble()) }.joinToString("")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    viewModel: DebtsViewModel,
    request: QuickAddRequest,
    onDismiss: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantic = LocalSemanticColors.current
    val currency = AppSettingsState.currencySymbol
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    var mode by remember { mutableStateOf(request.mode) }
    var selectedId by remember { mutableStateOf(request.personId) }
    // الفتح من شاشة عميل معيّن: العملية مرتبطة به فقط — لا قائمة أشخاص ولا «+ جديد».
    val personLocked = request.personId != null
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var digits by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var nameFocused by remember { mutableStateOf(false) }
    var noteFocused by remember { mutableStateOf(false) }
    // padForced: الضغط على «لوحة الأرقام» (أو إخفاء الكيبورد) يُظهر لوحتنا فوراً حتى لو بقي التركيز على الحقل
    // (clearFocus وحده لا يكفي داخل نافذة الـ sheet)؛ يُلغى عند لمس أي حقل نصي من جديد.
    var padForced by remember { mutableStateOf(false) }
    val typing = (nameFocused || noteFocused) && !padForced
    val keyboardController = LocalSoftwareKeyboardController.current
    val showPad: () -> Unit = {
        padForced = true
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }
    val hostView = LocalView.current
    var imeOpen by remember { mutableStateOf(false) }
    val composeImeVisible = WindowInsets.isImeVisible
    DisposableEffect(hostView) {
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            imeOpen = ViewCompat.getRootWindowInsets(hostView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        hostView.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose { hostView.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }
    var imeWasShown by remember { mutableStateOf(false) }
    val imeNow = imeOpen || composeImeVisible
    LaunchedEffect(imeNow, typing) {
        if (!typing) imeWasShown = false
        else if (imeNow) imeWasShown = true
        else if (imeWasShown) {
            // الكيبورد انغلق (رجوع/سحب/زر النظام): اعرض لوحة الأرقام
            imeWasShown = false
            showPad()
        }
    }

    val recents = remember(state.persons, state.debts) { recentPersons(state.persons, state.debts) }
    val selected = state.persons.firstOrNull { it.id == selectedId }
    val candidates = recents
    val pinned = selected
    val recentChips = remember(candidates, selectedId) { candidates.filter { it.id != selectedId }.take(4) }
    val allCount = remember(candidates, pinned) { candidates.size + if (pinned != null && candidates.none { it.id == pinned.id }) 1 else 0 }

    BackHandler(enabled = showPicker) { showPicker = false }

    val amount = digits.toDoubleOrNull() ?: 0.0
    val before = if (creating) 0.0 else selected?.amount ?: 0.0
    val after = if (mode == QuickAddMode.DEBT) before + amount else before - amount
    val creditAfter = after < -0.000001
    val accent = if (mode == QuickAddMode.DEBT) appAccent() else semantic.success
    val canSave = !saving && when (mode) {
        QuickAddMode.DEBT -> if (creating) newName.isNotBlank() else selected != null && amount > 0
        QuickAddMode.PAY -> selected != null && amount > 0
    }
    val hasTarget = creating || selected != null

    fun press(key: String) {
        if (digits.isEmpty() && key.all { it == '0' }) return
        if (digits.length + key.length > MAX_DIGITS) return
        digits += key
    }

    fun save() {
        if (!canSave) return
        val date = todayString()
        when (mode) {
            QuickAddMode.DEBT -> if (creating) {
                saving = true
                viewModel.savePerson(null, newName.trim(), amount, date, note.trim(), "") { ok ->
                    saving = false
                    if (ok) close()
                }
            } else {
                viewModel.addOrUpdateDebt(null, selected!!.id, amount, date, note.trim())
                close()
            }
            QuickAddMode.PAY -> {
                val person = selected!!
                if (person.amount > 0.000001 && abs(amount - person.amount) < 0.000001) viewModel.markPersonAsPaid(person, note.trim())
                else viewModel.payPartial(person, amount, note.trim())
                close()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = AppCardLargeRadius, topEnd = AppCardLargeRadius)
    ) {
        Crossfade(targetState = showPicker, animationSpec = MotionSpecs.contentTween(), label = "personPicker") { picking ->
        if (picking) {
            PersonPickerPanel(
                persons = candidates,
                showNew = mode == QuickAddMode.DEBT,
                currency = currency,
                onNew = { showPicker = false; creating = true; selectedId = null },
                onPick = { person -> selectedId = person.id; creating = false; showPicker = false }
            )
        } else Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = AppScreenPadding, end = AppScreenPadding, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModeSwitch(
                mode = mode,
                debtColor = appAccent(),
                payColor = semantic.success,
                onModeChange = { next ->
                    mode = next
                    if (next == QuickAddMode.PAY) creating = false
                }
            )

            if (!personLocked) Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pinned != null) {
                    PersonChip(
                        name = pinned.name,
                        subtitle = amountLabel(pinned.amount),
                        isNew = false,
                        selected = !creating,
                        accent = accent, onAccent = appOnAccent(),
                        onClick = { creating = false; selectedId = pinned.id }
                    )
                }
                if (mode == QuickAddMode.DEBT) {
                    PersonChip(
                        name = "جديد", subtitle = null, isNew = true, selected = creating,
                        accent = accent, onAccent = appOnAccent(),
                        onClick = { creating = !creating; if (creating) selectedId = null }
                    )
                }
                for (person in recentChips) {
                    PersonChip(
                        name = person.name,
                        subtitle = amountLabel(person.amount),
                        isNew = false,
                        selected = false,
                        accent = accent, onAccent = appOnAccent(),
                        onClick = { creating = false; selectedId = person.id }
                    )
                }
                AppPillChip(label = "الكل ($allCount)", selected = false, onClick = { showPicker = true })
            }

            if (creating) {
                AppTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "اسم العميل",
                    enabled = !saving,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { showPad() }),
                    modifier = Modifier.fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); padForced = false }
                    }
                    .onFocusChanged { nameFocused = it.hasFocus; if (it.hasFocus) padForced = false }
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showPad() },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
                    Text(
                        if (digits.isEmpty()) Formatters.number(0.0) else Formatters.number(amount),
                        style = appAmountStyle(AppAmountHeroSize),
                        color = if (digits.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        currency,
                        style = appAmountStyle(AppAmountRowSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        !hasTarget -> "اختر عميلاً"
                        creditAfter -> "له عندي: ${Formatters.number(-after)} $currency"
                        else -> "الرصيد بعد العملية: ${Formatters.number(after)} $currency"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = AppCaptionLargeSize).tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        !hasTarget -> MaterialTheme.colorScheme.onSurfaceVariant
                        creditAfter -> DebtColorCredit
                        mode == QuickAddMode.PAY || after <= 0.0 -> semantic.success
                        else -> semantic.danger
                    },
                    textAlign = TextAlign.Center
                )
            }

            AppTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = if (mode == QuickAddMode.DEBT) "ملاحظة الدين (اختياري)" else "ملاحظة التسديد (اختياري)",
                enabled = !saving,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { showPad() }),
                modifier = Modifier.fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); padForced = false }
                    }
                .onFocusChanged { noteFocused = it.hasFocus; if (it.hasFocus) padForced = false }
            )

            AnimatedVisibility(
                visible = typing,
                enter = com.shopmanager.app.data.performance.MotionSpecs.expandEnter(),
                exit = com.shopmanager.app.data.performance.MotionSpecs.expandExit()
            ) {
                TextButton(
                    onClick = { showPad() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppMinTouchTarget)
                ) {
                    Icon(Icons.Filled.Dialpad, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("لوحة الأرقام", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }

            AnimatedVisibility(
                visible = !typing,
                enter = com.shopmanager.app.data.performance.MotionSpecs.expandEnter(),
                exit = com.shopmanager.app.data.performance.MotionSpecs.expandExit()
            ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("000", "0", "back")
                    ).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { key ->
                                NumKey(
                                    modifier = Modifier.weight(1f),
                                    onClick = { if (key == "back") digits = digits.dropLast(1) else press(key) }
                                ) {
                                    if (key == "back") {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "حذف",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Text(
                                            keyLabel(key),
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp).tabular(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            AppColorPillButton(
                label = "حفظ",
                onClick = { save() },
                containerColor = accent,
                contentColor = appOnAccent(),
                enabled = canSave,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
        }
    }
}

@Composable
private fun PersonPickerPanel(
    persons: List<Person>,
    showNew: Boolean,
    currency: String,
    onNew: () -> Unit,
    onPick: (Person) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val filtered = rememberSmartSearch(persons, query) { it.name }
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = AppScreenPadding, end = AppScreenPadding, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppTextField(
            value = query,
            onValueChange = { query = it },
            label = "بحث عن عميل",
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showNew) item(key = "new", contentType = "new") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = onNew)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(cs.onSurface.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Add, null, tint = cs.onSurface, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.size(12.dp))
                    Text("+ جديد", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            items(filtered, key = { it.id }, contentType = { "person" }) { person ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { onPick(person) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(avatarColorFor(person.name)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            person.name.trim().take(1),
                            color = androidx.compose.ui.graphics.Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        person.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        (amountLabel(person.amount) ?: Formatters.number(0.0)) + " $currency",
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = if (person.amount < 0) DebtColorCredit else cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSwitch(
    mode: QuickAddMode,
    debtColor: androidx.compose.ui.graphics.Color,
    payColor: androidx.compose.ui.graphics.Color,
    onModeChange: (QuickAddMode) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        listOf(
            Triple(QuickAddMode.DEBT, "دين جديد", debtColor),
            Triple(QuickAddMode.PAY, "تسديد", payColor)
        ).forEach { (value, label, color) ->
            val active = mode == value
            Box(
                Modifier
                    .weight(1f)
                    .height(AppMinTouchTarget)
                    .clip(CircleShape)
                    .background(if (active) color else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(role = Role.Tab) { onModeChange(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (active) appOnAccent() else cs.onSurface
                )
            }
        }
    }
}

@Composable
private fun NumKey(
    modifier: Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun PersonChip(
    name: String,
    subtitle: String?,
    isNew: Boolean,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onAccent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) accent else cs.surfaceContainerHigh, animationSpec = MotionSpecs.contentTween(), label = "chipBg")
    val fg = if (selected) onAccent else cs.onSurface
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected) onAccent.copy(alpha = 0.22f) else if (isNew) cs.onSurface.copy(alpha = 0.10f) else avatarColorFor(name)),
            contentAlignment = Alignment.Center
        ) {
            if (isNew) Icon(Icons.Filled.Add, null, tint = fg, modifier = Modifier.size(18.dp))
            else Text(
                name.trim().take(1),
                color = if (selected) onAccent else androidx.compose.ui.graphics.Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Column(Modifier.padding(start = 8.dp).widthIn(max = 140.dp)) {
            Text(
                name,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = AppCaptionLargeSize),
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp).tabular(),
                color = fg.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}
