package com.shopmanager.app.ui.common

import com.shopmanager.app.data.performance.MotionSpecs
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shopmanager.app.ui.theme.LocalIsDarkTheme

val ImportantRed: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFF5A5F) else Color(0xFFD7263D)

val ImportantYellow: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFFC53D) else Color(0xFFE0A100)

@Composable
fun priorityColor(level: Int): Color = when (level) {
    2 -> ImportantRed
    1 -> ImportantYellow
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun ImportantStarButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 52.dp,
    tone: Color = ImportantYellow
) {
    val cs = MaterialTheme.colorScheme
    val red = tone
    val bg by animateColorAsState(
        targetValue = if (checked) red.copy(alpha = 0.18f) else cs.surfaceContainerHighest,
        animationSpec = MotionSpecs.contentTween(), label = "starBg"
    )
    val tint by animateColorAsState(
        targetValue = if (checked) red else cs.onSurfaceVariant,
        animationSpec = MotionSpecs.contentTween(), label = "starTint"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.12f else 1f,
        animationSpec = com.shopmanager.app.data.performance.MotionSpecs.bounceSpring(),
        label = "starScale"
    )
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Checkbox) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (checked) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = if (checked) "مادة هامة" else "وضع كمادة هامة",
            tint = tint,
            modifier = Modifier.size(size * 0.5f).scale(scale)
        )
    }
}

