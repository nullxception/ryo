/*
 *
 *   Copyright 2023 Einstein Blanco
 *   Copyright 2026 Chaldealabs
 *
 *   Licensed under the GNU General Public License v3.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       https://www.gnu.org/licenses/gpl-3.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 *
 */
package com.android.geto.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.android.geto.feature.home.navigation.HomeDestination
import com.android.geto.navigation.enterSlideTransition
import com.android.geto.navigation.exitSlideTransition
import com.android.geto.navigation.isForwardTransition
import kotlin.reflect.KClass
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun HomeRoute(
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState,
    topLevelDestinations: List<HomeDestination>,
    startDestination: KClass<*>,
    onClickHomeDestination: (NavHostController, HomeDestination) -> Unit,
    builder: NavGraphBuilder.() -> Unit,
) {
    HomeScreen(
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        topLevelDestinations = topLevelDestinations,
        startDestination = startDestination,
        onClickHomeDestination = onClickHomeDestination,
        builder = builder,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState,
    topLevelDestinations: List<HomeDestination>,
    startDestination: KClass<*>,
    onClickHomeDestination: (NavHostController, HomeDestination) -> Unit,
    builder: NavGraphBuilder.() -> Unit,
) {
    val navController = rememberNavController()
    val currentDestination = navController.currentBackStackEntryAsState().value?.destination

    val backdrop = rememberLayerBackdrop()

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .layerBackdrop(backdrop)
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues),
            ) {
                NavHost(
                    modifier = Modifier.weight(1f),
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = {
                        val forward = isForwardTransition(initialState.destination, targetState.destination)
                        enterSlideTransition(forward)
                    },
                    exitTransition = {
                        val forward = isForwardTransition(initialState.destination, targetState.destination)
                        exitSlideTransition(forward)
                    },
                    popEnterTransition = {
                        val forward = isForwardTransition(initialState.destination, targetState.destination, isPop = true)
                        enterSlideTransition(forward)
                    },
                    popExitTransition = {
                        val forward = isForwardTransition(initialState.destination, targetState.destination, isPop = true)
                        exitSlideTransition(forward)
                    },
                    predictivePopEnterTransition = {
                        val forward = isForwardTransition(initialState.destination, targetState.destination, isPop = true)
                        enterSlideTransition(forward)
                    },
                    predictivePopExitTransition = {
                        val forward = isForwardTransition(initialState.destination, targetState.destination, isPop = true)
                        exitSlideTransition(forward)
                    },
                    builder = builder,
                )
            }
        }

        LiquidBottomNavigationBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            destinations = topLevelDestinations,
            selectedIndex = topLevelDestinations.indexOfFirst { destination ->
                currentDestination.isTopLevelDestinationInHierarchy(destination.route)
            }.coerceAtLeast(0),
            backdrop = backdrop,
            onSelect = { destination -> onClickHomeDestination(navController, destination) },
        )
    }
}

@Composable
private fun LiquidBottomNavigationBar(
    modifier: Modifier = Modifier,
    destinations: List<HomeDestination>,
    selectedIndex: Int,
    backdrop: Backdrop,
    onSelect: (HomeDestination) -> Unit,
) {
    if (destinations.isEmpty()) return

    var isDragging by remember { mutableStateOf(false) }
    var isSettling by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var settledIndex by remember { mutableIntStateOf(selectedIndex) }
    val interactionSources = remember(destinations.size) {
        List(destinations.size) { MutableInteractionSource() }
    }
    val pressedItems = interactionSources.map { it.collectIsPressedAsState().value }
    val isPressed = pressedItems.any { it }

    LaunchedEffect(selectedIndex) {
        dragPosition = selectedIndex.toFloat()
        if (isSettling && selectedIndex == settledIndex) {
            isSettling = false
        }
    }

    val animatedIndex by animateFloatAsState(
        targetValue = when {
            isDragging -> dragPosition
            isSettling -> settledIndex.toFloat()
            else -> selectedIndex.toFloat()
        },
        animationSpec = spring(stiffness = 360f, dampingRatio = 0.68f),
        label = "bottom navigation selection",
    )
    val dragProgress by animateFloatAsState(
        targetValue = if (isDragging || isPressed) 1f else 0f,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.7f),
        label = "bottom navigation drag progress",
    )
    val indicatorScaleX by animateFloatAsState(
        targetValue = 1f + 0.3f * dragProgress,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.62f),
        label = "bottom navigation drag stretch",
    )
    val indicatorScaleY by animateFloatAsState(
        targetValue = 1f + 0.2f * dragProgress,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.62f),
        label = "bottom navigation drag squash",
    )
    val shape = RoundedCornerShape(50)
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    val selectedSurfaceColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 260.dp)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(60.dp),
    ) {
        val itemWidth = maxWidth / destinations.size
        val density = LocalDensity.current
        val itemWidthPx = with(density) { itemWidth.toPx() }
        val dragState = rememberDraggableState { dragAmount ->
            if (itemWidthPx > 0f) {
                dragPosition = (dragPosition + dragAmount / itemWidthPx)
                    .coerceIn(0f, (destinations.size - 1).toFloat())
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(3.dp.toPx())
                        lens(28.dp.toPx(), 46.dp.toPx(), chromaticAberration = true)
                    },
                    onDrawSurface = { drawRect(surfaceColor) },
                ),
        )

        Box(
            modifier = Modifier
                .offset(x = itemWidth * animatedIndex)
                .width(itemWidth)
                .fillMaxHeight()
                .padding(4.dp)
                .graphicsLayer {
                    scaleX = indicatorScaleX
                    scaleY = indicatorScaleY
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(2.dp.toPx())
                        lens(20.dp.toPx(), 34.dp.toPx(), chromaticAberration = true)
                    },
                    onDrawSurface = { drawRect(selectedSurfaceColor) },
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        dragPosition = animatedIndex
                        isSettling = false
                        isDragging = true
                    },
                    onDragStopped = {
                        val targetIndex = dragPosition.roundToInt()
                            .coerceIn(0, destinations.lastIndex)
                        settledIndex = targetIndex
                        isDragging = false
                        isSettling = targetIndex != selectedIndex
                        onSelect(destinations[targetIndex])
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, destination ->
                val selected = index == selectedIndex
                val label = stringResource(id = destination.label)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSources[index],
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(destination) }
                        .semantics { this.selected = selected }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.graphicsLayer {
                            val capsuleProximity =
                                (1f - abs(animatedIndex - index)).coerceIn(0f, 1f)
                            val iconProgress = maxOf(
                                dragProgress * capsuleProximity,
                                if (pressedItems[index]) 1f else 0f,
                            )
                            val iconScale = 1f + 0.3f * iconProgress
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    )
                }
            }
        }
    }
}


private fun NavDestination?.isTopLevelDestinationInHierarchy(route: KClass<*>) = this?.hierarchy?.any {
    it.hasRoute(route)
} ?: false
