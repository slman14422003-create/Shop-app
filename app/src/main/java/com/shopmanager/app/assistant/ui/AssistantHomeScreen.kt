package com.shopmanager.app.assistant.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shopmanager.app.assistant.AssistantCard
import com.shopmanager.app.assistant.AssistantMessage
import com.shopmanager.app.assistant.AssistantViewModel
import com.shopmanager.app.data.learning.HomeSuggestion
import com.shopmanager.app.data.learning.SuggestionKind
import com.shopmanager.app.data.performance.LocalPerformanceTier
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.data.performance.PerformanceTier
import com.shopmanager.app.data.performance.allowsRichMotion
import com.shopmanager.app.ui.common.AnimatedCounterText
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppPillButton
import com.shopmanager.app.ui.common.AppRowSurface
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.Text
import com.shopmanager.app.ui.common.avatarColorFor
import com.shopmanager.app.ui.common.groupedRowShape
import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import com.shopmanager.app.ui.common.rememberComputed
import com.shopmanager.app.ui.materials.MaterialsViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private const val REPLY_VISIBLE_MS = 30_000L
private const val STAGGER_LIMIT = 2

private fun autoHides(m: AssistantMessage): Boolean {
    val c = m.card
    return c == null || c is AssistantCard.Result || c is AssistantCard.Answer
}

@Composable
fun AssistantHomeScreen(
    assistant: AssistantViewModel,
    materialsViewModel: MaterialsViewModel,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenChat: () -> Unit,
    onNavigateToDebts: () -> Unit,
    onNavigateToMaterials: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onNewDebt: () -> Unit,
    onPayDebt: () -> Unit,
    onNewMaterial: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, materialsViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) materialsViewModel.onAppEntered()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val data by assistant.data.collectAsStateWithLifecycle()
    val settings by assistant.settings.collectAsStateWithLifecycle()
    val log by assistant.actionLog.collectAsStateWithLifecycle()
    val messages by assistant.messages.collectAsStateWithLifecycle()
    val undoable by assistant.undoable.collectAsStateWithLifecycle()
    val suggestions by materialsViewModel.homeSuggestions.collectAsStateWithLifecycle()
    val draft by assistant.draft.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    LaunchedEffect(draft) { if (draft.isNotEmpty()) { input = draft; assistant.setDraft("") } }

    val rich = LocalPerformanceTier.current.allowsRichMotion
    val colors = MaterialTheme.colorScheme
    val flashProgress = remember { Animatable(0f) }
    val pulse = remember { Animatable(1f) }
    val seenLog = remember { intArrayOf(log.size) }
    LaunchedEffect(log.size) {
        val grew = log.size > seenLog[0]
        seenLog[0] = log.size
        if (grew && rich) {
            coroutineScope {
                launch {
                    flashProgress.snapTo(1f)
                    flashProgress.animateTo(0f, tween(MotionSpecs.burstMs, easing = MotionSpecs.claudeEasing))
                }
                launch {
                    pulse.snapTo(1f)
                    pulse.animateTo(1.02f, tween(MotionSpecs.normalMs, easing = MotionSpecs.claudeEasing))
                    pulse.animateTo(1f, tween(MotionSpecs.normalMs, easing = MotionSpecs.claudeEasing))
                }
            }
        }
    }
    val borderBase = colors.outlineVariant.copy(alpha = 0.35f)
    val borderFlash = colors.primary

    val cur = data.currency
    val withDebtState = rememberComputed(data.persons) { data.persons.filter { it.amount > 0 } }
    val topState = rememberComputed(data.persons) { data.persons.filter { it.amount > 0 }.sortedByDescending { it.amount }.take(3) }
    val debtTotalState = rememberComputed(data.persons) { data.persons.filter { it.amount > 0 }.sumOf { it.amount } }
    val withDebt = withDebtState.value ?: emptyList()
    val top = topState.value ?: emptyList()
    val debtTotal = debtTotalState.value ?: 0.0
    val shortages = data.materials
    val pricedCount = data.prices.size
    val shortageNames = remember(shortages) { shortages.sortedByDescending { it.updatedAt }.take(2).joinToString("، ") { it.name } }

    val lastReply = messages.lastOrNull()?.takeIf { !it.fromUser }
    val replyKey = lastReply?.id to lastReply?.time
    var expired by remember(replyKey) {
        mutableStateOf(lastReply != null && autoHides(lastReply) && System.currentTimeMillis() - lastReply.time >= REPLY_VISIBLE_MS)
    }
    LaunchedEffect(replyKey) {
        if (lastReply != null && autoHides(lastReply) && !expired) {
            val left = REPLY_VISIBLE_MS - (System.currentTimeMillis() - lastReply.time)
            if (left > 0) delay(left)
            expired = true
        }
    }
    val shownReply = lastReply?.takeIf { !expired && (it.text.isNotBlank() || it.card != null) }
    var heldReply by remember { mutableStateOf<AssistantMessage?>(null) }
    LaunchedEffect(shownReply) { if (shownReply != null) heldReply = shownReply }
    val greeting = remember { homeGreeting() }

    fun send(text: String) { val t = text.trim(); if (t.isNotEmpty()) { assistant.send(t); input = "" } }

    val topBarScroll = rememberAppTopBarScroll()
    Column(Modifier.fillMaxSize().imePadding().nestedScroll(topBarScroll.connection)) {
        AppTopBar(
            title = "إدارة المحل",
            subtitle = greeting,
            large = true,
            scroll = topBarScroll,
            actions = listOf(
                com.shopmanager.app.ui.common.TopBarAction(Icons.Default.StickyNote2, "الملاحظات", onOpenNotes),
                com.shopmanager.app.ui.common.TopBarAction(Icons.Default.Settings, "الإعدادات", onOpenSettings),
                com.shopmanager.app.ui.common.TopBarAction(Icons.Default.AdminPanelSettings, "إعدادات المسؤول", onOpenAdmin)
            )
        )
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = AppScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (rich) {
                val replyState = remember { MutableTransitionState(false) }
                replyState.targetState = shownReply != null
                AnimatedVisibility(
                    visibleState = replyState,
                    enter = com.shopmanager.app.data.performance.MotionSpecs.expandEnter(),
                    exit = com.shopmanager.app.data.performance.MotionSpecs.expandExit()
                ) {
                    val m = shownReply ?: heldReply
                    if (m != null) ReplyCard(m, assistant, undoable)
                }
            } else if (shownReply != null) {
                ReplyCard(shownReply, assistant, undoable)
            }

            Staggered(0) {
                Surface(
                    onClick = onNavigateToDebts,
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().flashBorder(flashProgress, borderBase, borderFlash, 28.dp)
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp)) }
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text("إجمالي الديون", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value },
                                verticalAlignment = Alignment.Bottom
                            ) {
                                HomeCounter(debtTotal, debtTotalState.value != null, MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp))
                                Text(" $cur", Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            }
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "${Formatters.number(withDebt.size.toDouble())} عميل",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                            )
                        }
                    }
                }
            }

            Staggered(1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeAction("دين جديد", Icons.Filled.Add, Modifier.weight(1f), true, onNewDebt)
                    HomeAction("تسديد", Icons.Filled.Payments, Modifier.weight(1f), false, onPayDebt)
                    HomeAction("مادة جديدة", Icons.Filled.Inventory2, Modifier.weight(1f), false, onNewMaterial)
                }
            }

            Staggered(2) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().flashBorder(flashProgress, borderBase, borderFlash, 24.dp)
                ) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        Column(
                            Modifier.weight(1f).clickable(onClick = onNavigateToMaterials).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Inventory2, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("  النواقص", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HomeCounter(shortages.size.toDouble(), true, MaterialTheme.typography.headlineSmall)
                            Text(
                                shortageNames.ifBlank { "ما في نواقص" },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)))
                        Column(
                            Modifier.weight(1f).clickable(onClick = onNavigateToMaterials).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Sell, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("  الأسعار", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HomeCounter(pricedCount.toDouble(), true, MaterialTheme.typography.headlineSmall)
                            Text("مواد لها سعر", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }

            if (top.isNotEmpty()) Staggered(3) {
                val topAmount = top.maxOf { it.amount }
                val firstEntrance = remember { !homeEntrancePlayed }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppGroupGap)) {
                    Text("أكبر الديون", Modifier.padding(horizontal = 4.dp, vertical = 6.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    top.forEachIndexed { i, p ->
                        val target = if (topAmount > 0.0) (p.amount / topAmount).toFloat().coerceIn(0f, 1f) else 0f
                        AppRowSurface(groupedRowShape(i, top.lastIndex), onClick = { onOpenPerson(p.id) }) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(34.dp).clip(CircleShape).background(avatarColorFor(p.name)), contentAlignment = Alignment.Center) {
                                    Text(p.name.trim().take(1), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                }
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(p.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    DebtBar(target, rich && firstEntrance)
                                }
                                Text("${Formatters.number(p.amount)} $cur", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Staggered(4) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppGroupGap)) {
                    LinkRow(Icons.Filled.Description, "الملاحظات", groupedRowShape(0, 1), onOpenNotes)
                    LinkRow(Icons.Filled.Forum, "محادثة المساعد", groupedRowShape(1, 1), onOpenChat)
                }
            }

            if (settings.proactiveSuggestions) {
                suggestions.take(1).forEach { s -> Staggered(5) { SuggestionRow(s) { cmd -> send(cmd) } } }
            }
            Spacer(Modifier.height(4.dp))
        }
        UndoBarView(assistant)
        InputBar(input, { input = it }, { send(input) }, Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}

private fun Modifier.flashBorder(
    progress: Animatable<Float, AnimationVector1D>,
    base: Color,
    flash: Color,
    radius: Dp
): Modifier = drawBehind {
    val stroke = 3.dp.toPx()
    drawRoundRect(
        color = lerp(base, flash, progress.value),
        size = size,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = stroke)
    )
}

@Composable
private fun ReplyCard(m: AssistantMessage, assistant: AssistantViewModel, undoable: Set<Long>) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (m.text.isNotBlank()) Text(m.text, style = MaterialTheme.typography.bodyMedium)
            m.card?.let { AssistantCardView(m, it, assistant, undoable) }
        }
    }
}

@Composable
private fun HomeCounter(value: Double, ready: Boolean, style: TextStyle) {
    val rich = LocalPerformanceTier.current.allowsRichMotion
    val countUp = remember { rich && !homeEntrancePlayed }
    if (countUp) {
        val p = remember { Animatable(0f) }
        LaunchedEffect(ready) {
            if (ready) p.animateTo(1f, tween(MotionSpecs.emphasizedMs, easing = MotionSpecs.claudeEasing))
        }
        val shown = if (ready) Formatters.number(value * p.value) else ""
        Text(shown, style = style, fontWeight = FontWeight.Bold, maxLines = 1)
    } else {
        AnimatedCounterText(value, { Formatters.number(it) }, style = style, fontWeight = FontWeight.Bold, animate = ready)
    }
}

@Composable
private fun DebtBar(target: Float, animateIn: Boolean) {
    var started by remember { mutableStateOf(!animateIn) }
    LaunchedEffect(Unit) { started = true }
    val progress = animateFloatAsState(
        targetValue = if (started) target else 0f,
        animationSpec = if (animateIn) tween(MotionSpecs.normalMs) else tween(0),
        label = "debtBar"
    )
    val fill = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Box(
        Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(track).drawBehind {
            drawRoundRect(
                color = fill,
                size = androidx.compose.ui.geometry.Size(size.width * progress.value, size.height),
                cornerRadius = CornerRadius(size.height / 2f)
            )
        }
    )
}

@Composable
private fun LinkRow(icon: ImageVector, label: String, shape: Shape, onClick: () -> Unit) {
    AppRowSurface(shape, onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun SuggestionRow(s: HomeSuggestion, onAsk: (String) -> Unit) {
    val names = s.names.take(3)
    val (title, command) = when (s.kind) {
        SuggestionKind.PRICES_REVIEW -> "حان وقت مراجعة الأسعار" to null
        SuggestionKind.USUAL_CHECK -> "تفقّد المعتاد: ${names.joinToString("، ")}" to null
        SuggestionKind.STALE_MATERIALS -> "مواد تأخرت عن عادتها: ${names.joinToString("، ")}" to null
        SuggestionKind.RECURRING_BUY -> "قرّبت تخلص: ${names.joinToString("، ")}" to com.shopmanager.app.assistant.engine.HabitSuggestions.addToShortagesCommand(names)
        else -> "مواد تتكرر في النواقص: ${names.joinToString("، ")}" to "ضيف ${names.joinToString(" و")} للنواقص"
    }
    AppRowSurface(RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (command != null && names.isNotEmpty()) {
                AppPillButton("أضفها", { onAsk(command) }, tonal = true, height = 36.dp)
            }
        }
    }
}

private var homeEntrancePlayed = false

private fun homeGreeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 5 -> "سهرانين لهلق؟"
        h < 12 -> "صباح الخير"
        h < 17 -> "أهلاً بك"
        h < 21 -> "مساء الخير"
        else -> "مساء النور"
    }
}

@Composable
private fun Staggered(index: Int, content: @Composable () -> Unit) {
    if (index > STAGGER_LIMIT) {
        Box(Modifier.fillMaxWidth()) { content() }
        return
    }
    val low = LocalPerformanceTier.current == PerformanceTier.LOW
    val skip = low || homeEntrancePlayed
    val p = remember { Animatable(if (skip) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!skip) {
            delay(index * 50L)
            p.animateTo(1f, tween(MotionSpecs.emphasizedMs, easing = MotionSpecs.claudeEasing))
            homeEntrancePlayed = true
        }
    }
    Box(Modifier.fillMaxWidth().graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 28f }) { content() }
}

@Composable
private fun HomeAction(label: String, icon: ImageVector, modifier: Modifier, primary: Boolean, onClick: () -> Unit) {
    val rich = LocalPerformanceTier.current.allowsRichMotion
    val bg = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val fg = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (rich && pressed) 0.97f else 1f,
        animationSpec = if (rich) tween(MotionSpecs.fastMs) else tween(0),
        label = "actionPress"
    )
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.heightIn(min = 72.dp).then(
            if (rich) Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value } else Modifier
        ),
        shape = RoundedCornerShape(22.dp),
        color = bg
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Icon(icon, null, Modifier.size(22.dp), tint = fg)
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
        }
    }
}
