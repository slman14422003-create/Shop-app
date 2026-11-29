package com.shopmanager.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import com.shopmanager.app.ui.theme.ClaudeOrangeDark
import com.shopmanager.app.ui.theme.ClaudeOrangeLight
import com.shopmanager.app.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.Surface
import com.shopmanager.app.ui.common.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.PerformanceTier

// ============================================================================
// لغة التصميم الموحّدة (مأخوذة من شاشة الإعدادات الجديدة):
//  - كل عنصر قائمة صفٌّ مسطّح على surfaceContainerHigh بلا حدود ولا ظلال.
//  - صفوف المجموعة الواحدة متلاصقة بفاصل صغير (3dp): الأول فقط بزوايا علوية
//    كبيرة، والأخير فقط بزوايا سفلية كبيرة، وما بينهما زوايا صغيرة جداً.
//  - بين المجموعات فاصل أكبر (14dp).
//  - شريط علوي بلا خلفية: زر في الطرف، عنوان سيريف في المنتصف.
//  - الأزرار الرئيسية "حبّة" بلون onSurface ونص بلون surface.
// كل الشاشات تستعمل هذه المكوّنات حتى تبقى متطابقة مع الإعدادات.
// ============================================================================

val AppGroupLargeRadius = 20.dp
val AppGroupSmallRadius = 4.dp
val AppGroupGap = 3.dp
val AppSectionGap = 14.dp
val AppScreenPadding = 14.dp
val AppMinTouchTarget = 48.dp
val AppSpace2 = 2.dp
val AppSpace6 = 6.dp
val AppSpace10 = 10.dp
val AppSpace20 = 20.dp
val AppSpaceXs = 4.dp
val AppSpaceSm = 8.dp
val AppSpaceMd = 12.dp
val AppSpaceLg = 16.dp
val AppSpaceXl = 24.dp

val AppCardRadius = 22.dp
val AppCardLargeRadius = 24.dp
val AppBorderWidth = 1.dp
val AppAmountHeroSize = 40.sp
val AppAmountLargeSize = 32.sp
val AppAmountRowSize = 17.sp
val AppTitleSize = 17.sp
val AppTitleLargeSize = 24.sp
val AppBodySize = 15.sp
val AppBodyLargeSize = 16.sp
val AppCaptionSize = 12.sp
val AppCaptionLargeSize = 13.sp
const val AppTabularFeature = "tnum"

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = AppTabularFeature)

@Composable
fun appAmountStyle(size: TextUnit): TextStyle =
    MaterialTheme.typography.titleMedium.copy(
        fontSize = size,
        lineHeight = size * 1.2f,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
        fontFeatureSettings = AppTabularFeature
    )

@Composable
fun appAccent(): Color = if (LocalIsDarkTheme.current) ClaudeOrangeDark else ClaudeOrangeLight

@Composable
fun appOnAccent(): Color = MaterialTheme.colorScheme.onPrimary

@Composable
fun appBorderColor(): Color = MaterialTheme.colorScheme.outlineVariant

/** شكل صف داخل مجموعة عمودية: أول/وسط/أخير. */
fun groupedRowShape(index: Int, lastIndex: Int): Shape {
    val top = if (index == 0) AppGroupLargeRadius else AppGroupSmallRadius
    val bottom = if (index == lastIndex) AppGroupLargeRadius else AppGroupSmallRadius
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/** شكل بلاطة داخل مجموعة أفقية (شريط إحصاءات): أول/وسط/أخير. */
fun groupedTileShape(index: Int, lastIndex: Int): Shape {
    val start = if (index == 0) AppGroupLargeRadius else AppGroupSmallRadius
    val end = if (index == lastIndex) AppGroupLargeRadius else AppGroupSmallRadius
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

/**
 * LOW: سطح مسطّح بخلفية بشكل مباشر بدل Surface — Surface يقصّ محتواه بمسار مستدير (clip)
 * وهو مكلف على معالج رسوميات قديم؛ الصفوف هنا لا يتجاوز محتواها الزوايا فالنتيجة واحدة.
 */
@Composable
private fun FlatSurface(
    shape: Shape,
    modifier: Modifier,
    color: Color,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides contentColorFor(color)) {
        Box(modifier.background(color, shape), propagateMinConstraints = true) { content() }
    }
}

/** صفٌّ مسطّح (قابل للّمس اختيارياً) بنفس تعبئة صفوف الإعدادات. */
@Composable
fun AppRowSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            shape = shape,
            color = color,
            interactionSource = interaction,
            modifier = modifier.fillMaxWidth().pressScale(interaction),
            content = content
        )
    } else if (LocalPerformanceTier.current == PerformanceTier.LOW) {
        FlatSurface(shape, modifier.fillMaxWidth(), color, content)
    } else {
        Surface(
            shape = shape,
            color = color,
            modifier = modifier.fillMaxWidth(),
            content = content
        )
    }
}

/** بطاقة مسطّحة مستقلة (مثل بطاقة الحساب في الإعدادات). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppGroupLargeRadius),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable () -> Unit
) {
    if (LocalPerformanceTier.current == PerformanceTier.LOW) {
        FlatSurface(shape, modifier.fillMaxWidth(), color, content)
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            content = content
        )
    }
}

/**
 * الشريط العلوي الموحّد: زر في البداية، عنوان سيريف في المنتصف، أزرار في النهاية.
 * [reservedIcons] عدد الأزرار الأكبر في أحد الطرفين، يُترك له مكان حتى لا يتداخل العنوان معها.
 */
@Composable
fun ScreenTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    reservedIcons: Int = 1,
    topInset: Boolean = true,
    titleModifier: Modifier = Modifier
) {
    val reserved = reservedIcons.coerceAtLeast(1)
    val titleStyle = MaterialTheme.typography.titleLarge.copy(fontSize = if (reserved >= 2) 22.sp else 24.sp)
    val titleColor = MaterialTheme.colorScheme.onSurface
    Layout(
        content = {
            Box(Modifier.layoutId("nav"), contentAlignment = Alignment.CenterStart) { navigation?.invoke() }
            Row(Modifier.layoutId("actions"), verticalAlignment = Alignment.CenterVertically) { actions?.invoke(this) }
            Text(
                title,
                modifier = Modifier.layoutId("title").then(titleModifier),
                style = titleStyle,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .then(if (topInset) Modifier.statusBarsPadding() else Modifier)
            .height(64.dp)
            .padding(horizontal = 6.dp)
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val loose = Constraints(maxWidth = w, maxHeight = h)
        val nav = measurables.first { it.layoutId == "nav" }.measure(loose)
        val act = measurables.first { it.layoutId == "actions" }.measure(loose)
        val gap = 8.dp.roundToPx()
        val titleMax = (w - nav.width - act.width - 2 * gap).coerceAtLeast(0)
        val titleP = measurables.first { it.layoutId == "title" }.measure(Constraints(maxWidth = titleMax, maxHeight = h))
        val lo = nav.width + gap
        val hi = (w - act.width - gap - titleP.width).coerceAtLeast(lo)
        val titleX = ((w - titleP.width) / 2).coerceIn(lo, hi)
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun xOf(logical: Int, width: Int) = if (rtl) w - logical - width else logical
        layout(w, h) {
            nav.place(xOf(0, nav.width), (h - nav.height) / 2)
            act.place(xOf(w - act.width, act.width), (h - act.height) / 2)
            titleP.place(xOf(titleX, titleP.width), (h - titleP.height) / 2)
        }
    }
}

/** زر أيقونة دائري للشريط العلوي (رجوع/قائمة) بتعبئة صفوف التطبيق. */
@Composable
fun ScreenIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier
            .padding(horizontal = 4.dp)
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** وصف زر داخل [AppActionPill]. */
class ActionSpec(
    val icon: ImageVector,
    val contentDescription: String,
    val tint: Color? = null,
    val onClick: () -> Unit
)

/**
 * كبسولة أزرار موحّدة: عدة أزرار أيقونة داخل حبّة واحدة بفواصل رفيعة، فلا يمكن أن
 * تتلامس أو تتداخل الدوائر. تُستعمل في الشريط العلوي (بحث/مشاركة) وفي صفوف القوائم
 * (تم/تعديل/حذف). مع زر واحد تصير دائرة.
 */
@Composable
fun AppActionPill(
    actions: List<ActionSpec>,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val haptics = LocalHapticFeedback.current
    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Row(
        modifier
            .height(height)
            .clip(CircleShape)
            .background(container),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEachIndexed { index, action ->
            if (index > 0) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(height * 0.45f)
                        .background(divider)
                )
            }
            val actionInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .width(if (actions.size == 1) height else 46.dp)
                    .fillMaxHeight()
                    .pressScale(actionInteraction)
                    .clickable(interactionSource = actionInteraction, indication = androidx.compose.foundation.LocalIndication.current, role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        action.onClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    action.icon,
                    contentDescription = action.contentDescription,
                    tint = action.tint ?: MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** عنوان قسم صغير رمادي فوق مجموعة، مع عنصر اختياري في النهاية. */
@Composable
fun AppSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        trailing?.invoke()
    }
}

/** سطر رمادي صغير (ملاحظة/حالة) مثل SettingsFootnote. */
@Composable
fun AppFootnote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** زر "حبّة": الرئيسي بلون onSurface، والثانوي (tonal) على تعبئة الصفوف. */
@Composable
fun AppPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tonal: Boolean = false,
    height: Dp = 52.dp
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (tonal) cs.surfaceContainerHighest else cs.onSurface,
            contentColor = if (tonal) cs.onSurface else cs.surface,
            disabledContainerColor = cs.onSurface.copy(alpha = 0.12f),
            disabledContentColor = cs.onSurface.copy(alpha = 0.38f)
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
        modifier = modifier.height(height).pressScale(interaction)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (height < 48.dp) 18.dp else 20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontSize = if (height < 48.dp) 15.sp else 16.sp))
    }
}

/** شريحة تصفية على شكل حبّة: المحددة بلون onSurface. */
@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) cs.onSurface else cs.surfaceContainerHigh,
        modifier = modifier
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) cs.surface else cs.onSurface
        )
    }
}

/** دائرة ملوّنة صغيرة (أفاتار/أيقونة عنصر). */
@Composable
fun AppIconCircle(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** حالة فارغة موحّدة: دائرة بأيقونة + نص رمادي. */
@Composable
fun AppEmptyState(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = appAccent(),
                        modifier = Modifier.size(36.dp).floatingIcon()
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(20.dp))
                AppPillButton(label = actionLabel, onClick = onAction, height = AppMinTouchTarget)
            }
        }
    }
}

data class AppStat(
    val label: String,
    val value: Double,
    val accent: Color? = null,
    val format: (Double) -> String
)

/** شريط إحصاءات: بلاطات مسطّحة متلاصقة أفقياً بنفس منطق زوايا مجموعة الإعدادات. */
@Composable
fun AppStatsStrip(stats: List<AppStat>, modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(AppGroupGap)
    ) {
        stats.forEachIndexed { index, stat ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = groupedTileShape(index, stats.lastIndex),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    Modifier.padding(horizontal = 8.dp, vertical = if (compact) 9.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides (stat.accent ?: MaterialTheme.colorScheme.onSurface)
                    ) {
                        AnimatedCounterText(
                            targetValue = stat.value,
                            format = stat.format,
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(if (compact) 0.dp else 2.dp))
                    Text(
                        stat.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


@Composable
fun AppOutlinedCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppCardRadius),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderColor: Color = appBorderColor(),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth().pressScale(interaction),
            shape = shape,
            color = color,
            border = BorderStroke(AppBorderWidth, borderColor),
            interactionSource = interaction,
            content = content
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            border = BorderStroke(AppBorderWidth, borderColor),
            content = content
        )
    }
}

@Composable
fun AppPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = MaterialTheme.colorScheme.onSurface,
    selectedContentColor: Color = MaterialTheme.colorScheme.surface
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .heightIn(min = AppMinTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .clip(CircleShape)
                .background(if (selected) selectedColor else cs.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = AppCaptionLargeSize),
                fontWeight = FontWeight.SemiBold,
                color = if (selected) selectedContentColor else cs.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AppColorPillButton(
    label: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    outlined: Boolean = false,
    height: Dp = 52.dp
) {
    val cs = MaterialTheme.colorScheme
    val inner: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontSize = AppBodyLargeSize), fontWeight = FontWeight.Bold, maxLines = 1)
    }
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            border = BorderStroke(AppBorderWidth * 1.5f, if (enabled) containerColor else cs.onSurface.copy(alpha = 0.12f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = containerColor,
                disabledContentColor = cs.onSurface.copy(alpha = 0.38f)
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
            modifier = modifier.height(height.coerceAtLeast(AppMinTouchTarget)),
            content = inner
        )
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor,
                disabledContainerColor = cs.onSurface.copy(alpha = 0.12f),
                disabledContentColor = cs.onSurface.copy(alpha = 0.38f)
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
            modifier = modifier.height(height.coerceAtLeast(AppMinTouchTarget)),
            content = inner
        )
    }
}
