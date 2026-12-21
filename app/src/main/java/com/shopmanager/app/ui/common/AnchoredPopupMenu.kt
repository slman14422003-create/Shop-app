package com.shopmanager.app.ui.common

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.shopmanager.app.data.performance.MotionSpecs

private class AnchoredMenuPositionProvider(
    private val offsetX: Int,
    private val offsetY: Int,
    private val margin: Int,
    private val onOrigin: (TransformOrigin) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val w = popupContentSize.width
        val h = popupContentSize.height
        val rtl = layoutDirection == LayoutDirection.Rtl
        val rawX = if (rtl) anchorBounds.right - w - offsetX else anchorBounds.left + offsetX
        val maxX = windowSize.width - w - margin
        val x = if (maxX < margin) margin else rawX.coerceIn(margin, maxX)

        val below = anchorBounds.bottom + offsetY
        val above = anchorBounds.top - h - offsetY
        val fitsBelow = below + h <= windowSize.height - margin
        val y = when {
            fitsBelow -> below
            above >= margin -> above
            else -> (windowSize.height - h - margin).coerceAtLeast(margin)
        }

        val anchorEdge = if (rtl) anchorBounds.right else anchorBounds.left
        val px = if (w > 0) ((anchorEdge - x).toFloat() / w).coerceIn(0f, 1f) else 0.5f
        val py = if (y >= anchorBounds.bottom) 0f else 1f
        onOrigin(TransformOrigin(px, py))
        return IntOffset(x, y)
    }
}

@Composable
fun AnchoredPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    enterMillis: Int = MotionSpecs.normalMs,
    exitMillis: Int = MotionSpecs.fastMs,
    content: @Composable ColumnScope.() -> Unit
) {
    val reduce = MotionSpecs.reduceMotion()
    val progress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }
    val origin = remember { mutableStateOf(TransformOrigin(0f, 0f)) }
    val density = LocalDensity.current

    LaunchedEffect(expanded) {
        if (expanded) {
            visible = true
            if (reduce) progress.snapTo(1f)
            else progress.animateTo(1f, tween(enterMillis, easing = MotionSpecs.claudeEasing))
        } else if (visible) {
            if (reduce) progress.snapTo(0f)
            else progress.animateTo(0f, tween(exitMillis, easing = MotionSpecs.standardEasing))
            visible = false
        }
    }

    val provider = remember(offset, density) {
        with(density) {
            AnchoredMenuPositionProvider(
                offsetX = offset.x.roundToPx(),
                offsetY = offset.y.roundToPx(),
                margin = 8.dp.roundToPx()
            ) { origin.value = it }
        }
    }

    if (!visible) return

    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = expanded)
    ) {
        Surface(
            modifier = modifier.graphicsLayer {
                val p = progress.value
                val s = 0.92f + 0.08f * p
                scaleX = s
                scaleY = s
                alpha = p
                transformOrigin = origin.value
            },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(AppBorderWidth, appBorderColor())
        ) {
            Column(
                Modifier
                    .widthIn(min = 200.dp)
                    .width(IntrinsicSize.Max)
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                content = content
            )
        }
    }
}
