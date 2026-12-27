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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.android.geto.feature.home.navigation.HomeDestination
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.launch

private const val INDICATOR_PRESSED_SCALE = 78f / 56f

@Composable
internal fun HazeBottomNavigationBar(
    modifier: Modifier = Modifier,
    destinations: List<HomeDestination>,
    selectedIndex: Int,
    hazeState: HazeState,
    onSelect: (HomeDestination) -> Unit,
) {
    if (destinations.isEmpty()) return

    val shape = CircleShape
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val isLight = containerColor.luminance() >= 0.5f
    val barStyle = remember(containerColor, isLight) {
        GlassStyle.regular.then {
            shape(CircleShape)
            tint(containerColor.copy(alpha = if (isLight) 0.55f else 0.6f))
        }
    }
    val indicatorStyle = remember(isLight) {
        GlassStyle.clear.then {
            shape(CircleShape)
            tint(Color.White.copy(alpha = if (isLight) 0.28f else 0.14f))
            specularIntensity(0.7f)
            interactionLightRadiusFraction(0.7f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(58.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val barHorizontalPadding = 4.dp
        val barHorizontalPaddingPx = with(density) { barHorizontalPadding.toPx() }
        val maxWidthPx = constraints.maxWidth.toFloat()
        val tabWidthPx = (maxWidthPx - barHorizontalPaddingPx * 2f) / destinations.size
        val itemWidth = (maxWidth - barHorizontalPadding * 2) / destinations.size

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, maxWidthPx) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / maxWidthPx.coerceAtLeast(1f))
                    .fastCoerceIn(-1f, 1f)
                with(density) {
                    4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val animationScope = rememberCoroutineScope()
        val currentSelectedIndex by rememberUpdatedState(selectedIndex)
        val currentOnSelect by rememberUpdatedState(onSelect)
        val currentDestinations by rememberUpdatedState(destinations)
        var currentIndex by remember { mutableIntStateOf(selectedIndex) }
        val dampedDragAnimation = remember(animationScope, destinations.size, tabWidthPx, isLtr) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = currentIndex.coerceIn(0, destinations.lastIndex).toFloat(),
                valueRange = 0f..destinations.lastIndex.toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = INDICATOR_PRESSED_SCALE,
                onDragStarted = { position ->
                    if (tabWidthPx > 0f) {
                        val normalizedX = (position.x / tabWidthPx).let {
                            if (isLtr) it else currentDestinations.size - it
                        }
                        val touchedIndex = normalizedX.toInt()
                            .fastCoerceIn(0, currentDestinations.lastIndex)
                        if (touchedIndex != targetValue.fastRoundToInt()) {
                            updateValue(touchedIndex.toFloat())
                        }
                    }
                },
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt()
                        .fastCoerceIn(0, currentDestinations.lastIndex)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(1f, 300f, 0.5f),
                        )
                    }
                    if (targetIndex != currentSelectedIndex) {
                        currentOnSelect(currentDestinations[targetIndex])
                    }
                },
                onDrag = { _, dragAmount ->
                    if (dragAmount.x != 0f) {
                        if (tabWidthPx > 0f) {
                            updateValue(
                                (targetValue + dragAmount.x / tabWidthPx * if (isLtr) 1f else -1f)
                                    .fastCoerceIn(0f, currentDestinations.lastIndex.toFloat()),
                            )
                        }
                        animationScope.launch {
                            offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                        }
                    }
                },
            )
        }

        LaunchedEffect(selectedIndex) {
            if (selectedIndex != currentIndex) {
                currentIndex = selectedIndex
                dampedDragAnimation.animateToValue(selectedIndex.toFloat())
            }
        }

        val interactiveHighlight = remember(animationScope, tabWidthPx, isLtr) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        x = if (isLtr) {
                            (dampedDragAnimation.value + 0.5f) * tabWidthPx + panelOffset
                        } else {
                            size.width - (dampedDragAnimation.value + 0.5f) * tabWidthPx + panelOffset
                        },
                        y = size.height / 2f,
                    )
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = panelOffset
                    val progress = dampedDragAnimation.pressProgress
                    val scale = lerp(1f, 1f + 16.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 8.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.12f),
                    spotColor = Color.Black.copy(alpha = 0.12f),
                )
                .hazeGlass(
                    input = HazeInput.Sources(hazeState),
                    style = barStyle,
                )
                .clip(shape)
                .then(interactiveHighlight.modifier),
        )

        Box(
            modifier = Modifier
                .padding(horizontal = barHorizontalPadding)
                .graphicsLayer {
                    translationX = if (isLtr) {
                        dampedDragAnimation.value * tabWidthPx + panelOffset
                    } else {
                        maxWidthPx - barHorizontalPaddingPx * 2f -
                            (dampedDragAnimation.value + 1f) * tabWidthPx + panelOffset
                    }
                }
                .graphicsLayer {
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                    val velocity = dampedDragAnimation.velocity / 10f
                    scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                    scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                }
                .width(itemWidth)
                .height(50.dp)
                .hazeGlass(
                    input = HazeInput.Sources(hazeState),
                    style = indicatorStyle,
                )
                .clip(shape)
                .drawWithContent {
                    val progress = dampedDragAnimation.pressProgress
                    val restingTint = if (isLight) {
                        Color.Black.copy(alpha = 0.06f)
                    } else {
                        Color.White.copy(alpha = 0.08f)
                    }
                    drawRect(color = restingTint, alpha = 1f - progress)
                    drawRect(color = Color.Black.copy(alpha = 0.03f * progress))
                    drawContent()
                },
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = panelOffset
                }
                .padding(horizontal = barHorizontalPadding)
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, destination ->
                val selected = index == selectedIndex
                val label = stringResource(id = destination.label)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .semantics {
                            role = Role.Tab
                            this.selected = selected
                            onClick {
                                if (index != currentIndex) {
                                    currentIndex = index
                                    dampedDragAnimation.animateToValue(index.toFloat())
                                }
                                onSelect(destination)
                                true
                            }
                        }
                        .graphicsLayer {
                            val iconScale = lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val capsuleProximity =
                        (1f - abs(dampedDragAnimation.value - index)).coerceIn(0f, 1f)
                    val contentColor = lerp(
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.colorScheme.onSurface,
                        capsuleProximity,
                    )
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = label,
                        tint = contentColor,
                    )
                }
            }
        }
    }
}
