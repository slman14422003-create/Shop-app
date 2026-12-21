package com.shopmanager.app

import androidx.compose.animation.AnimatedContentScope
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import com.shopmanager.app.data.performance.MotionSpecs
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

private const val POP_GUARD_MS = 250L

private const val NAV_SAME_ROUTE_GUARD_MS = 350L

private const val NAV_ANY_ROUTE_GUARD_MS = 120L

internal var lastNavRoute = ""

internal var lastNavAt = 0L

internal var lastPopAt = 0L

internal fun androidx.navigation.NavController.safePopBackStack(force: Boolean = false) {
    if (previousBackStackEntry == null) return
    val now = android.os.SystemClock.uptimeMillis()
    if (!force && now - lastPopAt < POP_GUARD_MS) return
    lastPopAt = now
    popBackStack()
}

internal fun androidx.navigation.NavController.safeNavigate(route: String) {
    val now = android.os.SystemClock.uptimeMillis()
    val window = if (route == lastNavRoute) NAV_SAME_ROUTE_GUARD_MS else NAV_ANY_ROUTE_GUARD_MS
    if (now - lastNavAt < window) return
    if (currentDestination?.route == route) return
    lastNavRoute = route
    lastNavAt = now
    navigate(route)
}

internal fun navigateTopLevel(navController: androidx.navigation.NavController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

internal fun NavGraphBuilder.screen(
    navController: NavController,
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    opaque: Boolean = true,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(route, arguments = arguments) { entry ->
        val scope = this
        val current by navController.currentBackStackEntryAsState()
        val lifecycleState by entry.lifecycle.currentStateFlow.collectAsState()
        val covered = current != null && current?.id != entry.id &&
            lifecycleState == androidx.lifecycle.Lifecycle.State.STARTED
        val dim by animateFloatAsState(
            targetValue = if (covered) 0.12f else 0f,
            animationSpec = MotionSpecs.navPushSpec(),
            label = "navDim"
        )
        if (opaque) {
            BackHandler(enabled = current?.id == entry.id) { navController.safePopBackStack() }
        }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val shadowPx = with(androidx.compose.ui.platform.LocalDensity.current) { 18.dp.toPx() }
        val bg = MaterialTheme.colorScheme.background
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    if (opaque) {
                        val edge = Color.Black.copy(alpha = 0.14f)
                        if (rtl) {
                            drawRect(
                                brush = Brush.horizontalGradient(listOf(edge, Color.Transparent), startX = size.width, endX = size.width + shadowPx),
                                topLeft = Offset(size.width, 0f),
                                size = Size(shadowPx, size.height)
                            )
                        } else {
                            drawRect(
                                brush = Brush.horizontalGradient(listOf(Color.Transparent, edge), startX = -shadowPx, endX = 0f),
                                topLeft = Offset(-shadowPx, 0f),
                                size = Size(shadowPx, size.height)
                            )
                        }
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (dim > 0.001f) drawRect(Color.Black.copy(alpha = dim))
                }
                .then(if (opaque) Modifier.background(bg) else Modifier)
        ) {
            scope.content(entry)
        }
    }
}
