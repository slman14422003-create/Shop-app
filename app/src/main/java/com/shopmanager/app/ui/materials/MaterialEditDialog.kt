package com.shopmanager.app.ui.materials

import com.shopmanager.app.data.materials.display
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.shopmanager.app.ui.common.Text
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.MaterialUnit
import com.shopmanager.app.data.materials.level
import com.shopmanager.app.data.materials.isPackaging
import com.shopmanager.app.data.materials.takesQuantity
import com.shopmanager.app.data.materials.unitPriceKey
import com.shopmanager.app.data.materials.linePrice
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.Formatters
import androidx.compose.animation.AnimatedVisibility
import com.shopmanager.app.ui.common.AppGroupLargeRadius
import com.shopmanager.app.ui.common.AppSectionTitle
import com.shopmanager.app.ui.common.AppTextField
import com.shopmanager.app.ui.common.AppFormSheet
import com.shopmanager.app.ui.common.PrioritySelector
import com.shopmanager.app.ui.common.appAccent
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color
import com.shopmanager.app.data.performance.MotionSpecs

@Composable
fun MaterialEditDialog(
    initial: Material?,
    isSaving: Boolean = false,
    prices: Map<String, Double> = emptyMap(),
    onSaveUnitPrice: (name: String, unit: String, price: Double) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: Double, unit: String, notes: String, level: Int) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var quantity by remember {
        mutableStateOf((initial?.quantity?.toInt() ?: 1).coerceAtLeast(1))
    }
    var unit by remember { mutableStateOf(MaterialUnit.fromLabel(initial?.unit ?: MaterialUnit.KG.label)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var level by remember { mutableStateOf(initial?.level ?: 0) }
    var error by remember { mutableStateOf<String?>(null) }
    var unitPriceText by remember { mutableStateOf<String?>(null) }

    val levelTone = com.shopmanager.app.ui.common.priorityColor(level)
    var showNote by remember { mutableStateOf(notes.isNotBlank()) }
    AppFormSheet(
        title = if (initial == null) "إضافة نقص" else "تعديل النقص",
        subtitle = when (level) { 2 -> "مادة هامة جداً"; 1 -> "مادة هامة"; else -> "قائمة النواقص" },
        headerIcon = if (level > 0) Icons.Filled.Star else Icons.Filled.Spa,
        emphasisColor = if (level > 0) levelTone else Color.Unspecified,
        isSaving = isSaving,
        onDismiss = onDismiss,
        onConfirm = {
            when {
                name.isBlank() -> error = "يرجى إدخال اسم المادة"
                quantity <= 0 -> error = "يرجى إدخال كمية صحيحة"
                else -> {
                    error = null
                    val finalName = (initial?.name ?: name).trim()
                    commitUnitPrice(finalName, unit, unitPriceText, prices, onSaveUnitPrice)
                    onSave(finalName, quantity.toDouble(), unit.label, notes.trim(), level)
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            AppTextField(
                value = name, onValueChange = { if (initial == null) name = it }, enabled = initial == null && !isSaving,
                label = "اسم المادة", modifier = Modifier.fillMaxWidth()
            )
            ShortageFormFields(
                name = (initial?.name ?: name),
                quantity = quantity,
                previewQuantity = quantity,
                onQuantity = { quantity = it },
                unit = unit,
                onUnit = {
                    unit = it
                    if (!it.takesQuantity) quantity = 1
                },
                level = level,
                onLevel = { level = it },
                notes = notes,
                onNotes = { notes = it },
                showNote = showNote,
                onShowNote = { showNote = true },
                prices = prices,
                unitPriceText = unitPriceText,
                onUnitPriceText = { unitPriceText = it },
                enabled = !isSaving,
                error = error
            )
        }
    }
}

internal fun commitUnitPrice(
    name: String,
    unit: MaterialUnit,
    text: String?,
    prices: Map<String, Double>,
    save: (String, String, Double) -> Unit
) {
    if (!unit.isPackaging || text == null) return
    val v = text.toPriceOrNull() ?: return
    if (v <= 0.0 || v == prices[unitPriceKey(name, unit)]) return
    save(name, unit.label, v)
}

@Composable
internal fun ShortageFormFields(
    name: String,
    quantity: Int,
    previewQuantity: Int,
    onQuantity: (Int) -> Unit,
    unit: MaterialUnit,
    onUnit: (MaterialUnit) -> Unit,
    level: Int,
    onLevel: (Int) -> Unit,
    notes: String,
    onNotes: (String) -> Unit,
    showNote: Boolean,
    onShowNote: () -> Unit,
    prices: Map<String, Double>,
    unitPriceText: String?,
    onUnitPriceText: (String) -> Unit,
    enabled: Boolean,
    error: String?
) {
    val savedUnitPrice = prices[unitPriceKey(name, unit)]
    val shownPrice = unitPriceText ?: savedUnitPrice?.toEditText().orEmpty()
    val typedPrice = if (unit.isPackaging) shownPrice.toPriceOrNull() else null
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FormSection("الوحدة") {
            UnitPicker(selected = unit, enabled = enabled, onSelected = onUnit)
        }
        AnimatedVisibility(visible = unit.takesQuantity, enter = MotionSpecs.expandEnter(), exit = MotionSpecs.expandExit()) {
            FormSection("الكمية") {
                QuantityStepper(
                    value = quantity,
                    unitLabel = unit.display,
                    enabled = enabled,
                    onValueChange = { onQuantity(it.coerceAtLeast(1)) }
                )
            }
        }
        AnimatedVisibility(visible = unit.isPackaging, enter = MotionSpecs.expandEnter(), exit = MotionSpecs.expandExit()) {
            FormSection(if (unit == MaterialUnit.CARD) "سعر الكرت" else "سعر البكج") {
                AppTextField(
                    value = shownPrice,
                    onValueChange = { v -> onUnitPriceText(v.filter { c -> c.isDigit() || c == '.' || c == ',' || c == '٫' }) },
                    label = "السعر (${AppSettingsState.currencySymbol})",
                    enabled = enabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        TotalPreview(name = name, quantity = previewQuantity, unit = unit, prices = prices, typedUnitPrice = typedPrice)
        FormSection("الأهمية") {
            PrioritySelector(level = level, onLevelChange = onLevel, enabled = enabled)
        }
        NoteField(notes = notes, onChange = onNotes, expanded = showNote, onExpand = onShowNote, enabled = enabled)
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

@Composable
private fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppSectionTitle(title)
        content()
    }
}

@Composable
private fun TotalPreview(name: String, quantity: Int, unit: MaterialUnit, prices: Map<String, Double>, typedUnitPrice: Double?) {
    if (name.isBlank()) return
    val merged = if (unit.isPackaging && typedUnitPrice != null) prices + (unitPriceKey(name, unit) to typedUnitPrice) else prices
    val total = Material(name = name.trim(), quantity = quantity.toDouble(), unit = unit.label).linePrice(merged) ?: return
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppGroupLargeRadius))
            .background(cs.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("الإجمالي المتوقع", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(
            "${Formatters.number(total)} ${AppSettingsState.currencySymbol}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface
        )
    }
}

@Composable
internal fun NoteField(notes: String, onChange: (String) -> Unit, expanded: Boolean, onExpand: () -> Unit, enabled: Boolean) {
    if (expanded) {
        AppTextField(
            value = notes, onValueChange = onChange, enabled = enabled,
            label = "ملاحظة (اختياري)",
            singleLine = false, minLines = 1, maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Row(
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(enabled = enabled, role = Role.Button, onClick = onExpand)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("إضافة ملاحظة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * عدّاد الكمية (أعداد صحيحة فقط): صفٌّ مسطّح بلغة صفوف الإعدادات، اسم الوحدة
 * المختارة في البداية (مثل "2 نص كيلو") وأزرار [-] الرقم [+] في النهاية. الرقم
 * قابل للكتابة المباشرة وتُحذف منه كل الرموز غير الرقمية، فلا طريق لقيمة عشرية.
 *
 * FIX: الكمية والوحدة لا تُدمجان أبداً في نص واحد: الحقل يحمل أرقام الكمية فقط،
 * واسم الوحدة نص منفصل غير قابل للتعديل (ويختفي لـ [MaterialUnit.NONE] لأن
 * تسميته فارغة).
 */
@Composable
fun QuantityStepper(
    value: Int,
    unitLabel: String,
    enabled: Boolean = true,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppGroupLargeRadius)
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(cs.surfaceContainerHighest)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StepButton(
            icon = Icons.Default.Remove,
            contentDescription = "إنقاص",
            enabled = enabled && value > 1,
            filled = false,
            onClick = { onValueChange(value - 1) }
        )

        Column(
            Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BasicTextField(
                value = value.toString(),
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }
                    onValueChange(digitsOnly.toIntOrNull() ?: 0)
                },
                modifier = Modifier.width(96.dp),
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(cs.onSurface),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            if (unitLabel.isNotBlank()) {
                Text(
                    unitLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        StepButton(
            icon = Icons.Default.Add,
            contentDescription = "زيادة",
            enabled = enabled,
            filled = true,
            onClick = { onValueChange(value + 1) }
        )
    }
}

@Composable
private fun StepButton(icon: ImageVector, contentDescription: String, enabled: Boolean, filled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val accent = appAccent()
    val bg = if (filled) accent.copy(alpha = if (enabled) 1f else 0.4f) else cs.surface
    val tint = if (filled) Color.White else cs.onSurface.copy(alpha = if (enabled) 1f else 0.35f)
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * The text shown ON the picker pill for each unit. Every weight unit shows
 * its own label as-is; [MaterialUnit.NONE] has an empty stored label (so a
 * saved quantity like "6" has nothing appended to it - see
 * [com.shopmanager.app.data.materials.quantityLabel]), but the pill itself
 * still needs something to display, hence "بدون" here instead of the blank
 * stored value.
 */
private val MaterialUnit.pickerLabel: String
    get() = if (this == MaterialUnit.NONE) "بدون" else display

@Composable
fun UnitPicker(selected: MaterialUnit, enabled: Boolean = true, onSelected: (MaterialUnit) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        UnitGroup(
            title = "وزن",
            options = listOf(
                MaterialUnit.KG, MaterialUnit.HALF_KG, MaterialUnit.QUARTER_KG,
                MaterialUnit.OKE, MaterialUnit.HALF_OKE, MaterialUnit.QUARTER_OKE
            ),
            selected = selected,
            enabled = enabled,
            onSelected = onSelected
        )
        UnitGroup(
            title = "عبوة وعدد",
            options = listOf(MaterialUnit.CARD, MaterialUnit.PACK, MaterialUnit.NONE),
            selected = selected,
            enabled = enabled,
            onSelected = onSelected
        )
    }
}

@Composable
private fun UnitGroup(title: String, options: List<MaterialUnit>, selected: MaterialUnit, enabled: Boolean, onSelected: (MaterialUnit) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        options.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    UnitPill(
                        option = option,
                        isSelected = option == selected,
                        enabled = enabled,
                        onSelected = onSelected,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun UnitPill(option: MaterialUnit, isSelected: Boolean, enabled: Boolean = true, onSelected: (MaterialUnit) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val accent = appAccent()
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) accent else cs.surfaceContainerHighest,
        animationSpec = MotionSpecs.contentTween(), label = "unitPillBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else cs.onSurface,
        animationSpec = MotionSpecs.contentTween(), label = "unitPillText"
    )

    Box(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(enabled = enabled, role = Role.Button, onClick = { onSelected(option) })
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            option.pickerLabel,
            color = textColor,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
