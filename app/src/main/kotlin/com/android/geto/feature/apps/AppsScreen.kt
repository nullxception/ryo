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
package com.android.geto.feature.apps

import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarDefaults.enterAlwaysScrollBehavior
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.android.geto.R
import com.android.geto.designsystem.component.WriteSecureSettingsWarning
import com.android.geto.domain.model.LauncherAppsActivityInfo
import com.android.geto.domain.model.LauncherAppsActivityInfoData
import com.android.geto.domain.model.SortLauncherAppsActivityInfo
import com.android.geto.domain.model.SortOrderLauncherAppsActivityInfo
import com.android.geto.feature.apps.dialog.SortLauncherAppsActivityInfoDialog
import com.android.geto.ui.local.LocalLauncherApps
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach

@Composable
internal fun AppsRoute(
    modifier: Modifier = Modifier,
    viewModel: AppsViewModel = hiltViewModel(),
    onClickApp: (
        componentName: String,
        activityLabel: String,
    ) -> Unit,
) {
    val appListUiState by viewModel.appsUiState.collectAsStateWithLifecycle()

    AppsScreen(
        modifier = modifier,
        appsUiState = appListUiState,
        onClickApp = onClickApp,
        onSearch = viewModel::search,
        onUpdateSortLauncherAppsActivityInfo = viewModel::updateSortLauncherAppsActivityInfo,
        onUpdateSortOrderLauncherAppsActivityInfo = viewModel::updateSortOrderLauncherAppsActivityInfo,
        onUpdateShowSystem = viewModel::updateShowSystem,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@VisibleForTesting
@Composable
internal fun AppsScreen(
    modifier: Modifier = Modifier,
    appsUiState: AppsUiState,
    onClickApp: (
        componentName: String,
        activityLabel: String,
    ) -> Unit,
    onSearch: (String) -> Unit,
    onUpdateSortLauncherAppsActivityInfo: (SortLauncherAppsActivityInfo) -> Unit,
    onUpdateSortOrderLauncherAppsActivityInfo: (SortOrderLauncherAppsActivityInfo) -> Unit,
    onUpdateShowSystem: (Boolean) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (appsUiState) {
            AppsUiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            is AppsUiState.Success -> {
                Success(
                    modifier = modifier,
                    launcherAppsActivityInfoData = appsUiState.launcherAppsActivityInfoData,
                    onClickApp = onClickApp,
                    onSearch = onSearch,
                    onUpdateSortLauncherAppsActivityInfo = onUpdateSortLauncherAppsActivityInfo,
                    onUpdateSortOrderLauncherAppsActivityInfo = onUpdateSortOrderLauncherAppsActivityInfo,
                    onUpdateShowSystem = onUpdateShowSystem,
                )
            }
        }
    }
}

@OptIn(FlowPreview::class, ExperimentalMaterial3Api::class)
@Composable
private fun Success(
    modifier: Modifier = Modifier,
    launcherAppsActivityInfoData: LauncherAppsActivityInfoData,
    onClickApp: (
        componentName: String,
        activityLabel: String,
    ) -> Unit,
    onSearch: (String) -> Unit,
    onUpdateSortLauncherAppsActivityInfo: (SortLauncherAppsActivityInfo) -> Unit,
    onUpdateSortOrderLauncherAppsActivityInfo: (SortOrderLauncherAppsActivityInfo) -> Unit,
    onUpdateShowSystem: (Boolean) -> Unit,
) {
    val topAppBarScrollBehavior = enterAlwaysScrollBehavior()
    val hazeState = rememberHazeState()
    var searching by remember { mutableStateOf(false) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val hazeStyle = remember(surfaceColor, surfaceContainerColor, searching) {
        HazeBlurStyle {
            val containerColor = lerp(
                surfaceColor,
                surfaceContainerColor,
                if (searching) 1f else topAppBarScrollBehavior.state.collapsedFraction,
            )
            blurRadius(24.dp)
            backgroundColor(containerColor)
            colorEffects(
                listOf(HazeColorEffect.tint(containerColor.copy(alpha = if (containerColor.luminance() >= 0.5f) 0.6f else 0.65f))),
            )
        }
    }
    val hazeBlurModifier = Modifier.hazeBlur(input = HazeInput.Backdrop(hazeState), style = hazeStyle)
    val textFieldState = rememberTextFieldState()
    val searchBarState = rememberSearchBarState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val topContentPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
        if (searching) {
            TopAppBarDefaults.TopAppBarExpandedHeight
        } else {
            TopAppBarDefaults.LargeAppBarExpandedHeight
        }
    var showSortLauncherAppsActivityInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(searching) {
        if (searching) {
            delay(240.milliseconds)
            focusRequester.requestFocus()
        } else {
            keyboardController?.hide()
        }
    }

    LaunchedEffect(key1 = textFieldState) {
        snapshotFlow { textFieldState.text }.debounce(500.milliseconds)
            .distinctUntilChanged()
            .onEach {
                onSearch(it.toString())
            }.collect()
    }

    Scaffold(
        modifier = modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AnimatedContent(
                targetState = searching,
                label = "appsSearchAppBar",
                transitionSpec = {
                    (fadeIn(tween(180)) + expandVertically(tween(220))) togetherWith
                        (fadeOut(tween(120)) + shrinkVertically(tween(220)))
                },
            ) { isSearching ->
                if (isSearching) {
                    TopAppBar(
                        modifier = hazeBlurModifier,
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                        title = {
                            SearchBarDefaults.InputField(
                                modifier = Modifier.focusRequester(focusRequester).height(56.dp),
                                textFieldState = textFieldState,
                                searchBarState = searchBarState,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                colors = SearchBarDefaults.inputFieldColors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                ),
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (textFieldState.text.isNotEmpty()) {
                                        IconButton(onClick = { textFieldState.edit { replace(0, length, "") } }) {
                                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.clear_search))
                                        }
                                    }
                                },
                                onSearch = {},
                                placeholder = { Text(stringResource(R.string.search)) },
                            )
                        },
                        actions = {
                            IconButton(onClick = {
                                searching = false
                                textFieldState.edit { replace(0, length, "") }
                            }) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_search)) }
                            IconButton(onClick = { showSortLauncherAppsActivityInfoDialog = true }) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.sort))
                            }
                        },
                    )
                } else {
                    LargeTopAppBar(
                        modifier = hazeBlurModifier,
                        title = { Text(stringResource(R.string.app_name)) },
                        actions = {
                            IconButton(onClick = { searching = true }) {
                                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                            }
                            IconButton(onClick = { showSortLauncherAppsActivityInfoDialog = true }) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.sort))
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                        scrollBehavior = topAppBarScrollBehavior,
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .hazeSource(hazeState),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(300.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = topContentPadding,
                        bottom = 80.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    ),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        WriteSecureSettingsWarning()
                    }

                    val configuredApps = launcherAppsActivityInfoData.launcherAppsActivityInfos.filter {
                        it.componentName in launcherAppsActivityInfoData.configuredComponentNames
                    }
                    val otherApps = launcherAppsActivityInfoData.launcherAppsActivityInfos.filterNot {
                        it.componentName in launcherAppsActivityInfoData.configuredComponentNames
                    }
                    if (configuredApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                                text = stringResource(R.string.configured),
                            )
                        }
                        items(items = configuredApps, key = { it.componentName }) { launcherAppsActivityInfo ->
                            AppItem(launcherAppsActivityInfo = launcherAppsActivityInfo, onClickApp = onClickApp)
                        }
                    }
                    if (otherApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                                text = stringResource(R.string.all_apps),
                            )
                        }
                        items(items = otherApps, key = { it.componentName }) { launcherAppsActivityInfo ->
                            AppItem(
                                launcherAppsActivityInfo = launcherAppsActivityInfo,
                                onClickApp = onClickApp,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortLauncherAppsActivityInfoDialog) {
        SortLauncherAppsActivityInfoDialog(
            sortLauncherAppsActivityInfo = launcherAppsActivityInfoData.userData.sortLauncherAppsActivityInfo,
            sortOrderLauncherAppsActivityInfo = launcherAppsActivityInfoData.userData.sortOrderLauncherAppsActivityInfo,
            showSystem = launcherAppsActivityInfoData.userData.showSystem,
            onDismissRequest = {
                showSortLauncherAppsActivityInfoDialog = false
            },
            onUpdateSortLauncherAppsActivityInfo = onUpdateSortLauncherAppsActivityInfo,
            onUpdateSortOrderLauncherAppsActivityInfo = onUpdateSortOrderLauncherAppsActivityInfo,
            onUpdateShowSystem = onUpdateShowSystem,
        )
    }
}

@Composable
private fun AppItem(
    modifier: Modifier = Modifier,
    launcherAppsActivityInfo: LauncherAppsActivityInfo,
    onClickApp: (
        componentName: String,
        activityLabel: String,
    ) -> Unit,
) {
    val launcherApps = LocalLauncherApps.current
    var activityIcon by remember(launcherAppsActivityInfo.componentName, launcherAppsActivityInfo.lastUpdateTime) {
        mutableStateOf(launcherAppsActivityInfo.activityIcon)
    }

    LaunchedEffect(launcherApps, launcherAppsActivityInfo.componentName, launcherAppsActivityInfo.lastUpdateTime) {
        if (activityIcon == null) {
            activityIcon = launcherApps.getActivityIcon(launcherAppsActivityInfo.componentName)
        }
    }

    ListItem(
        modifier = modifier
            .clickable {
                onClickApp(
                    launcherAppsActivityInfo.componentName,
                    launcherAppsActivityInfo.activityLabel,
                )
            },
        supportingContent = {
            Text(
                text = launcherAppsActivityInfo.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingContent = {
            AsyncImage(
                modifier = Modifier.size(50.dp),
                model = activityIcon,
                contentDescription = null,
            )
        },
    ) {
        Text(text = launcherAppsActivityInfo.activityLabel)
    }
}
