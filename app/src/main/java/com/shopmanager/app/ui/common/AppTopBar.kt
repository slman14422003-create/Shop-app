package com.shopmanager.app.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.PerformanceTier
import com.shopmanager.app.data.performance.collectDelayedPressedAsState

val AppTopBarHeight: Dp = AppMinTouchTarget + AppSpaceLg
val AppTopBarIconSize: Dp = AppMinTouchTarget - AppSpaceSm
val AppTopBarAvatarSize: Dp = AppMinTouchTarget - AppSpaceMd
private val AppTopBarGlyphSize: Dp = AppSpace20 + AppSpace2
private val AppTopBarTitleSize = 22.sp
private val AppTopBarTitleLineHeight = 28.sp
private const val LargeTitleScale = 1.2f
private val AppTopBarCorner = 28.dp

private fun Modifier.fitScaledWidth(scale: () -> Float): Modifier = layout { measurable, constraints ->
    val s = scale().coerceAtLeast(1f)
    val maxW = if (constraints.hasBoundedWidth) (constraints.maxWidth / s).toInt() else constraints.maxWidth
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxW))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
private const val SearchExpandMs = 150
private const val SearchStartScale = 0.2f

fun ltrIsolate(text: String): String = "\u2066$text\u2069"

private val NumberRun = Regex("[0-9\u0660-\u0669][0-9\u0660-\u0669.,\u066B\u066C]*")

fun isolateNumbers(text: String): String =
    if (text.indexOf('\u2066') >= 0 || !NumberRun.containsMatchIn(text)) text
    else NumberRun.replace(text) { ltrIsolate(it.value) }

@Stable
class AppTopBarScroll {
    var offsetPx by mutableFloatStateOf(0f)
        private set

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (consumed.y != 0f) offsetPx = (offsetPx - consumed.y).coerceAtLeast(0f)
            return Offset.Zero
        }
    }
}

@Composable
fun rememberAppTopBarScroll(): AppTopBarScroll = remember { AppTopBarScroll() }

@Immutable
class TopBarAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val badge: Int? = null,
    val tint: Color? = null,
    val enabled: Boolean = true
)

@Immutable
class TopBarMenuItem(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val tint: Color? = null
)

@Immutable
class TopBarSearch(
    val active: Boolean,
    val onActiveChange: (Boolean) -> Unit,
    val query: String,
    val onQueryChange: (String) -> Unit,
    val placeholder: String,
    val openLabel: String = "بحث",
    val closeLabel: String = "إغلاق البحث"
)

@Composable
fun AppTopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Int? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectDelayedPressedAsState()
    val instant = LocalPerformanceTier.current == PerformanceTier.LOW || MotionSpecs.reduceMotion()
    val pressTarget = MotionSpecs.pressScale()
    val spec = if (instant) snap<Float>() else MotionSpecs.quickSpring<Float>()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !instant) pressTarget else 1f,
        animationSpec = spec,
        label = "appTopBarIconScale"
    )
    val haptics = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .size(AppMinTouchTarget)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(AppTopBarIconSize)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(CircleShape)
                .background(cs.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
                modifier = Modifier.size(AppTopBarGlyphSize)
            )
        }
        if (badge != null) {
            val label = if (badge > 9) "9+" else badge.toString()
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = AppSpace6, end = AppSpace6)
                    .then(
                        if (badge > 0) Modifier.defaultMinSize(minWidth = AppSpaceLg, minHeight = AppSpaceLg)
                        else Modifier.size(AppSpace10)
                    )
                    .border(AppBorderWidth, cs.surfaceContainerHigh, CircleShape)
                    .clip(CircleShape)
                    .background(appAccent()),
                contentAlignment = Alignment.Center
            ) {
                if (badge > 0) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        fontWeight = FontWeight.Bold,
                        color = appOnAccent(),
                        modifier = Modifier.padding(horizontal = AppSpace2)
                    )
                }
            }
        }
    }
}

@Composable
fun AppTopBarBackButton(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "رجوع") {
    AppTopBarIconButton(Icons.AutoMirrored.Filled.ArrowBack, label, onClick, modifier)
}

@Composable
fun AppTopBarMenuButton(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "القائمة") {
    AppTopBarIconButton(Icons.Default.Menu, label, onClick, modifier)
}

@Composable
fun AppTopBarAvatar(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(AppTopBarAvatarSize)
            .clip(CircleShape)
            .background(avatarColorFor(name)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "?",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    avatar: (@Composable () -> Unit)? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: List<TopBarAction> = emptyList(),
    menu: List<TopBarMenuItem> = emptyList(),
    search: TopBarSearch? = null,
    scroll: AppTopBarScroll? = null,
    large: Boolean = false,
    maxIcons: Int = 3,
    topInset: Boolean = true,
    titleModifier: Modifier = Modifier,
    endContent: (@Composable () -> Unit)? = null,
    centerContent: (@Composable () -> Unit)? = null,
    subtitleColor: Color = Color.Unspecified
) {
    val cs = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val instant = LocalPerformanceTier.current == PerformanceTier.LOW || MotionSpecs.reduceMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val surfaceColor = cs.surfaceContainer
    val lineColor = cs.outlineVariant
    val bgPx = with(density) { AppSpaceXl.toPx() }
    val collapsePx = with(density) { AppMinTouchTarget.toPx() }

    val searchActive = search?.active == true
    val progress by animateFloatAsState(
        targetValue = if (searchActive) 1f else 0f,
        animationSpec = if (instant) snap<Float>() else tween<Float>(MotionSpecs.alignMs(SearchExpandMs), easing = MotionSpecs.claudeEasing),
        label = "appTopBarSearch"
    )
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val closeSearch: () -> Unit = {
        search?.onQueryChange?.invoke("")
        search?.onActiveChange?.invoke(false)
    }
    BackHandler(enabled = searchActive) { closeSearch() }

    val searchAction = if (search != null) {
        TopBarAction(Icons.Default.Search, search.openLabel, { search.onActiveChange(true) })
    } else null
    val allActions = listOfNotNull(searchAction) + actions
    val limit = maxIcons.coerceIn(2, 3)
    val needsMore = menu.isNotEmpty() || allActions.size > limit
    val shown = if (needsMore) allActions.take(limit - 1) else allActions
    val overflow = if (needsMore) allActions.drop(limit - 1) else emptyList()
    val menuItems = overflow.map { TopBarMenuItem(it.label, it.onClick, it.icon, it.tint) } + menu
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val offset = scroll?.offsetPx ?: 0f
                val f = if (instant) (if (offset > 1f) 1f else 0f) else (offset / bgPx).coerceIn(0f, 1f)
                if (f > 0f) {
                    val r = AppTopBarCorner.toPx()
                    drawRoundRect(
                        color = surfaceColor.copy(alpha = f),
                        topLeft = Offset(0f, -r),
                        size = Size(size.width, size.height + r),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
            }
            .then(if (topInset) Modifier.statusBarsPadding() else Modifier)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(AppTopBarHeight)
                .padding(horizontal = AppSpaceSm)
                .semantics { isTraversalGroup = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searchActive) {
                Box(Modifier.semantics { isTraversalGroup = true; traversalIndex = 0f }) {
                    AppTopBarBackButton(closeSearch, label = search?.closeLabel ?: "")
                }
            } else if (navigation != null) {
                Box(Modifier.semantics { isTraversalGroup = true; traversalIndex = 0f }) { navigation() }
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (progress < 1f) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .then(if (search != null) Modifier.graphicsLayer { alpha = 1f - progress } else Modifier),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (avatar != null) {
                            Box(
                                Modifier
                                    .padding(start = AppSpaceXs, end = AppSpaceSm)
                                    .semantics { isTraversalGroup = true; traversalIndex = 1f }
                            ) { avatar() }
                        }
                        if (centerContent != null) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .padding(start = AppSpaceXs)
                                    .semantics { isTraversalGroup = true; traversalIndex = 2f }
                            ) { centerContent() }
                        } else Column(
                            Modifier
                                .weight(1f)
                                .padding(start = if (navigation == null && avatar == null) AppSpaceSm else AppSpaceXs)
                                .semantics { isTraversalGroup = true; traversalIndex = 2f },
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                isolateNumbers(title),
                                modifier = titleModifier
                                    .fitScaledWidth {
                                        if (!large) 1f else {
                                            val offset = scroll?.offsetPx ?: 0f
                                            val f = if (instant) (if (offset > collapsePx / 2f) 1f else 0f)
                                            else (offset / collapsePx).coerceIn(0f, 1f)
                                            lerp(LargeTitleScale, 1f, f)
                                        }
                                    }
                                    .graphicsLayer {
                                        val s = if (!large) 1f else {
                                            val offset = scroll?.offsetPx ?: 0f
                                            val f = if (instant) (if (offset > collapsePx / 2f) 1f else 0f)
                                            else (offset / collapsePx).coerceIn(0f, 1f)
                                            lerp(LargeTitleScale, 1f, f)
                                        }
                                        scaleX = s
                                        scaleY = s
                                        transformOrigin = TransformOrigin(if (rtl) 1f else 0f, 0.5f)
                                    }
                                    .semantics { heading() },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = AppTopBarTitleSize,
                                    lineHeight = AppTopBarTitleLineHeight
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            if (subtitle != null) {
                                Text(
                                    isolateNumbers(subtitle),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = AppCaptionLargeSize),
                                    color = if (subtitleColor == Color.Unspecified) cs.onSurfaceVariant else subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                        Row(
                            Modifier.semantics { isTraversalGroup = true; traversalIndex = 3f },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            shown.forEach { a ->
                                AppTopBarIconButton(
                                    icon = a.icon,
                                    contentDescription = a.label,
                                    onClick = a.onClick,
                                    badge = a.badge,
                                    tint = a.tint ?: cs.onSurface,
                                    enabled = a.enabled
                                )
                            }
                            endContent?.invoke()
                            if (needsMore) {
                                Box {
                                    AppTopBarIconButton(Icons.Default.MoreVert, "المزيد", { menuOpen = true })
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        menuItems.forEach { item ->
                                            DropdownMenuItem(
                                                text = { Text(item.label, color = item.tint ?: cs.onSurface) },
                                                leadingIcon = if (item.icon != null) {
                                                    { Icon(item.icon, contentDescription = null, tint = item.tint ?: cs.onSurfaceVariant) }
                                                } else null,
                                                onClick = {
                                                    menuOpen = false
                                                    item.onClick()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (search != null && (progress > 0f || searchActive)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                alpha = progress
                                val s = lerp(SearchStartScale, 1f, progress)
                                scaleX = s
                                transformOrigin = TransformOrigin(if (rtl) 0f else 1f, 0.5f)
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        AppSearchBar(
                            query = search.query,
                            onQueryChange = search.onQueryChange,
                            onClose = closeSearch,
                            placeholder = search.placeholder,
                            focusRequester = focusRequester,
                            showBackButton = false,
                            modifier = Modifier.padding(start = AppSpaceXs, end = AppSpaceXs)
                        )
                    }
                }
            }
        }
    }
}
