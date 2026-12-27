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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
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

private fun NavDestination?.isTopLevelDestinationInHierarchy(route: KClass<*>) = this?.hierarchy?.any {
    it.hasRoute(route)
} ?: false
