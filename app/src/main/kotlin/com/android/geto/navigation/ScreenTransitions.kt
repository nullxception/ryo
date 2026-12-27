/*
 *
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
package com.android.geto.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.android.geto.feature.apps.navigation.AppsRouteData
import com.android.geto.feature.appsettings.navigation.AppSettingsRouteData
import com.android.geto.feature.home.navigation.HomeRouteData
import com.android.geto.feature.settings.navigation.SettingsRouteData

internal fun getRouteOrder(destination: NavDestination?): Float = when {
    destination?.hasRoute(AppsRouteData::class) == true -> 0f
    destination?.hasRoute(HomeRouteData::class) == true -> 0f
    destination?.hasRoute(SettingsRouteData::class) == true -> 1f
    destination?.hasRoute(AppSettingsRouteData::class) == true -> 1f
    else -> 0f
}

internal fun isForwardTransition(
    initialDestination: NavDestination?,
    targetDestination: NavDestination?,
    isPop: Boolean = false,
): Boolean {
    val initialOrder = getRouteOrder(initialDestination)
    val targetOrder = getRouteOrder(targetDestination)
    return if (isPop) targetOrder > initialOrder else targetOrder >= initialOrder
}

internal fun enterSlideTransition(forward: Boolean): EnterTransition = slideInHorizontally(
    initialOffsetX = { if (forward) it else -it },
    animationSpec = tween(300, easing = if (forward) FastOutSlowInEasing else EaseInOutCubic),
)

internal fun exitSlideTransition(forward: Boolean): ExitTransition = slideOutHorizontally(
    targetOffsetX = { if (forward) -it else it },
    animationSpec = tween(300, easing = if (forward) FastOutSlowInEasing else EaseInOutCubic),
)
