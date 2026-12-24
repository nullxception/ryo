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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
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
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.reflect.KClass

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

    val hazeState = rememberHazeState()

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .hazeSource(hazeState)
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues),
            ) {
                NavHost(
                    modifier = Modifier.weight(1f),
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = {
                        val forward =
                            isForwardTransition(initialState.destination, targetState.destination)
                        enterSlideTransition(forward)
                    },
                    exitTransition = {
                        val forward =
                            isForwardTransition(initialState.destination, targetState.destination)
                        exitSlideTransition(forward)
                    },
                    popEnterTransition = {
                        val forward = isForwardTransition(
                            initialState.destination,
                            targetState.destination,
                            isPop = true
                        )
                        enterSlideTransition(forward)
                    },
                    popExitTransition = {
                        val forward = isForwardTransition(
                            initialState.destination,
                            targetState.destination,
                            isPop = true
                        )
                        exitSlideTransition(forward)
                    },
                    predictivePopEnterTransition = {
                        val forward = isForwardTransition(
                            initialState.destination,
                            targetState.destination,
                            isPop = true
                        )
                        enterSlideTransition(forward)
                    },
                    predictivePopExitTransition = {
                        val forward = isForwardTransition(
                            initialState.destination,
                            targetState.destination,
                            isPop = true
                        )
                        exitSlideTransition(forward)
                    },
                    builder = builder,
                )
            }
        }

        HazeBottomNavigationBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            destinations = topLevelDestinations,
            selectedIndex = topLevelDestinations.indexOfFirst { destination ->
                currentDestination.isTopLevelDestinationInHierarchy(destination.route)
            }.coerceAtLeast(0),
            hazeState = hazeState,
            onSelect = { destination -> onClickHomeDestination(navController, destination) },
        )
    }
}

@Composable
private fun HazeBottomNavigationBar(
    modifier: Modifier = Modifier,
    destinations: List<HomeDestination>,
    selectedIndex: Int,
    hazeState: HazeState,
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
    val pressedIndex = pressedItems.indexOfFirst { it }.takeIf { it >= 0 }

    LaunchedEffect(selectedIndex) {
        dragPosition = selectedIndex.toFloat()
        if (isSettling && selectedIndex == settledIndex) {
            isSettling = false
        }
    }

    val animatedIndex by animateFloatAsState(
        targetValue = when {
            isDragging -> dragPosition
            pressedIndex != null -> pressedIndex.toFloat()
            isSettling -> settledIndex.toFloat()
            else -> selectedIndex.toFloat()
        },
        animationSpec = spring(stiffness = 360f, dampingRatio = 0.68f),
        label = "bottom navigation selection",
    )
    val dragProgress by animateFloatAsState(
        targetValue = if (isDragging || pressedIndex != null) 1f else 0f,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.7f),
        label = "bottom navigation drag progress",
    )
    val indicatorScale by animateFloatAsState(
        targetValue = 1f + 0.35f * dragProgress,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.62f),
        label = "bottom navigation drag stretch",
    )

    val shape = RoundedCornerShape(50)
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val isLight = containerColor.luminance() >= 0.5f
    val tintAlpha = if (isLight) 0.6f else 0.65f
    val barStyle = remember(containerColor, isLight, tintAlpha) {
        HazeBlurStyle {
            blurRadius(24.dp)
            backgroundColor(containerColor)
            colorEffects(
                listOf(HazeColorEffect.tint(containerColor.copy(alpha = tintAlpha))),
            )
        }
    }
    val indicatorStyle = remember(isLight) {
        HazeBlurStyle {
            blurRadius(16.dp)
            backgroundColor(Color.Transparent)
            colorEffects(
                listOf(HazeColorEffect.tint(Color.White.copy(alpha = if (isLight) 0.22f else 0.12f))),
            )
        }
    }
    val rimBrush = remember(isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.75f else 0.22f),
                Color.White.copy(alpha = if (isLight) 0.2f else 0.06f),
            ),
        )
    }
    val outlineColor = Color.White.copy(alpha = if (isLight) 0.5f else 0.18f)

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(58.dp),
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
                .shadow(
                    elevation = 8.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.12f),
                    spotColor = Color.Black.copy(alpha = 0.12f),
                )
                .clip(shape)
                .hazeBlur(
                    input = HazeInput.Backdrop(hazeState),
                    style = barStyle,
                )
                .border(1.dp, rimBrush, shape),
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(x = (itemWidth * animatedIndex).roundToPx(), y = 0) }
                .width(itemWidth)
                .fillMaxHeight()
                .padding(6.dp)
                .graphicsLayer {
                    scaleX = indicatorScale
                    scaleY = indicatorScale
                }
                .clip(shape)
                .hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = indicatorStyle,
                )
                .border(1.dp, outlineColor, shape),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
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
                        ) {
                            if (index != selectedIndex) {
                                settledIndex = index
                                isSettling = true
                            }
                            onSelect(destination)
                        }
                        .semantics { this.selected = selected },
                    contentAlignment = Alignment.Center,
                ) {
                    val capsuleProximity =
                        (1f - abs(animatedIndex - index)).coerceIn(0f, 1f)
                    val iconProgress = maxOf(
                        dragProgress * capsuleProximity,
                        if (pressedItems[index]) 1f else 0f,
                    )
                    val contentColor = lerp(
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.colorScheme.onSurface,
                        capsuleProximity,
                    )
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.graphicsLayer {
                            val iconScale = 1f + 0.25f * iconProgress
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
