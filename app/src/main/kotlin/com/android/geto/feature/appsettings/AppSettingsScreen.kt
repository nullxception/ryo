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
package com.android.geto.feature.appsettings

import android.app.Notification
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarDefaults.enterAlwaysScrollBehavior
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.geto.R
import com.android.geto.domain.model.AddAppSettingResult
import com.android.geto.domain.model.AppSetting
import com.android.geto.domain.model.AppSettingTemplate
import com.android.geto.domain.model.AppSettingsResult
import com.android.geto.domain.model.GetPinShortcutResult
import com.android.geto.domain.model.RequestPinShortcutResult
import com.android.geto.domain.model.SecureSetting
import com.android.geto.domain.model.SettingType
import com.android.geto.domain.model.UpdatePinShortcutResult
import com.android.geto.feature.appsettings.dialog.AppSettingDialog
import com.android.geto.feature.appsettings.dialog.RequestPinShortcutDialog
import com.android.geto.feature.appsettings.dialog.TemplateDialog
import com.android.geto.feature.appsettings.dialog.UpdatePinShortcutDialog
import com.android.geto.feature.appsettings.dialog.WriteSecureSettingsDialog
import com.android.geto.feature.appsettings.navigation.AppSettingsRouteData
import com.android.geto.platform.broadcastreceiver.RevertSettingsBroadcastReceiver
import com.android.geto.platform.notificationmanager.AndroidNotificationManagerWrapper
import com.android.geto.platform.notificationmanager.AndroidNotificationManagerWrapper.Companion.ACTION_REVERT_SETTINGS
import com.android.geto.platform.notificationmanager.AndroidNotificationManagerWrapper.Companion.NOTIFICATION_EXTRA_COMPONENT_NAME
import com.android.geto.platform.notificationmanager.AndroidNotificationManagerWrapper.Companion.NOTIFICATION_EXTRA_NOTIFICATION_ID
import com.android.geto.ui.local.LocalLauncherApps
import com.android.geto.ui.local.LocalNotificationManager
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.FlowPreview

@Composable
internal fun AppSettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: AppSettingsViewModel = hiltViewModel(),
    appSettingsRouteData: AppSettingsRouteData,
    onNavigationIconClick: () -> Unit,
) {
    val appSettingsUiState by viewModel.appSettingsUiState.collectAsStateWithLifecycle()

    val secureSettings by viewModel.secureSettings.collectAsStateWithLifecycle()

    val applyAppSettingsResult by viewModel.applyAppSettingsResult.collectAsStateWithLifecycle()

    val revertAppSettingsResult by viewModel.revertAppSettingsResult.collectAsStateWithLifecycle()

    val addAppSettingResult by viewModel.addAppSettingsResult.collectAsStateWithLifecycle()

    val activityIcon by viewModel.activityIcon.collectAsStateWithLifecycle()

    val requestPinShortcutResult by viewModel.requestPinShortcutResult.collectAsStateWithLifecycle()

    val appSettingTemplates by viewModel.appSettingTemplates.collectAsStateWithLifecycle()

    val getPinShortcutResult by viewModel.getPinShortcutResult.collectAsStateWithLifecycle()

    val updatePinShortcutResult by viewModel.updatePinShortcutResult.collectAsStateWithLifecycle()

    AppSettingsScreen(
        modifier = modifier,
        appSettingsRouteData = appSettingsRouteData,
        appSettingsUiState = appSettingsUiState,
        activityIcon = activityIcon,
        secureSettings = secureSettings,
        addAppSettingResult = addAppSettingResult,
        applyAppSettingsResult = applyAppSettingsResult,
        revertAppSettingsResult = revertAppSettingsResult,
        requestPinShortcutResult = requestPinShortcutResult,
        appSettingTemplates = appSettingTemplates,
        updatePinShortcutResult = updatePinShortcutResult,
        onApplyAppSettings = viewModel::applyAppSettings,
        onRevertAppSettings = viewModel::revertAppSettings,
        onCheckAppSetting = viewModel::checkAppSetting,
        onDeleteAppSetting = viewModel::deleteAppSetting,
        onAddAppSetting = viewModel::addAppSetting,
        onRequestPinShortcut = viewModel::requestPinShortcut,
        onGetSecureSettingsByName = viewModel::getSecureSettingsByName,
        onResetApplyAppSettingsResult = viewModel::resetApplyAppSettingsResult,
        onResetRequestPinShortcutResult = viewModel::resetRequestPinShortcutResult,
        onResetRevertAppSettingsResult = viewModel::resetRevertAppSettingsResult,
        onResetAddAppSettingResult = viewModel::resetAddAppSettingResult,
        onNavigationIconClick = onNavigationIconClick,
        getPinShortcutResult = getPinShortcutResult,
        onGetPinShortcut = viewModel::getPinShorcut,
        onResetGetPinShortcutResult = viewModel::resetGetPinShortcutResult,
        onUpdatePinShortcut = viewModel::updatePinShorcut,
        onResetUpdatePinShortcutResult = viewModel::resetUpdatePinShortcutResult,
    )
}

@VisibleForTesting
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppSettingsScreen(
    modifier: Modifier = Modifier,
    appSettingsRouteData: AppSettingsRouteData,
    appSettingsUiState: AppSettingsUiState,
    activityIcon: ByteArray?,
    secureSettings: List<SecureSetting>,
    addAppSettingResult: AddAppSettingResult?,
    applyAppSettingsResult: AppSettingsResult?,
    revertAppSettingsResult: AppSettingsResult?,
    requestPinShortcutResult: RequestPinShortcutResult?,
    appSettingTemplates: List<AppSettingTemplate>,
    getPinShortcutResult: GetPinShortcutResult?,
    updatePinShortcutResult: UpdatePinShortcutResult?,
    onApplyAppSettings: () -> Unit,
    onRevertAppSettings: () -> Unit,
    onCheckAppSetting: (appSetting: AppSetting) -> Unit,
    onDeleteAppSetting: (appSetting: AppSetting) -> Unit,
    onAddAppSetting: (AppSetting) -> Unit,
    onRequestPinShortcut: (
        icon: ByteArray?,
        shortLabel: String,
        longLabel: String,
    ) -> Unit,
    onGetSecureSettingsByName: (settingType: SettingType, text: String) -> Unit,
    onResetApplyAppSettingsResult: () -> Unit,
    onResetRequestPinShortcutResult: () -> Unit,
    onResetRevertAppSettingsResult: () -> Unit,
    onResetAddAppSettingResult: () -> Unit,
    onNavigationIconClick: () -> Unit,
    onGetPinShortcut: () -> Unit,
    onResetGetPinShortcutResult: () -> Unit,
    onUpdatePinShortcut: (
        icon: ByteArray?,
        shortLabel: String,
        longLabel: String,
    ) -> Unit,
    onResetUpdatePinShortcutResult: () -> Unit,
) {
    var showAppSettingDialog by remember { mutableStateOf(false) }

    var showTemplateDialog by remember { mutableStateOf(false) }

    var showWriteSecureSettingsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val topAppBarScrollBehavior = enterAlwaysScrollBehavior()
    val hazeState = rememberHazeState()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val hazeStyle = remember(surfaceColor, surfaceContainerColor) {
        HazeBlurStyle {
            val containerColor = lerp(
                surfaceColor,
                surfaceContainerColor,
                topAppBarScrollBehavior.state.collapsedFraction,
            )
            blurRadius(24.dp)
            backgroundColor(containerColor)
            colorEffects(
                listOf(HazeColorEffect.tint(containerColor.copy(alpha = if (containerColor.luminance() >= 0.5f) 0.6f else 0.65f))),
            )
        }
    }
    val hazeBlurModifier = Modifier.hazeBlur(input = HazeInput.Backdrop(hazeState), style = hazeStyle)
    val topContentPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
        TopAppBarDefaults.LargeAppBarExpandedHeight

    AppSettingsLaunchedEffects(
        appSettingsRouteData = appSettingsRouteData,
        snackbarHostState = snackbarHostState,
        activityIcon = activityIcon,
        addAppSettingResult = addAppSettingResult,
        applyAppSettingsResult = applyAppSettingsResult,
        revertAppSettingsResult = revertAppSettingsResult,
        requestPinShortcutResult = requestPinShortcutResult,
        getPinShortcutResult = getPinShortcutResult,
        updatePinShortcutResult = updatePinShortcutResult,
        onResetApplyAppSettingsResult = onResetApplyAppSettingsResult,
        onResetRevertAppSettingsResult = onResetRevertAppSettingsResult,
        onResetRequestPinShortcutResult = onResetRequestPinShortcutResult,
        onResetAddAppSettingResult = onResetAddAppSettingResult,
        onShowWriteSecureSettingsDialog = {
            showWriteSecureSettingsDialog = true
        },
        onResetGetPinShortcutResult = onResetGetPinShortcutResult,
        onResetUpdatePinShortcutResult = onResetUpdatePinShortcutResult,
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val stacked = maxWidth < 340.dp
        val floatingBarClearance = (if (stacked) 148.dp else 80.dp) +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    AppSettingsTopAppBar(
                        modifier = hazeBlurModifier,
                        title = appSettingsRouteData.activityLabel,
                        scrollBehavior = topAppBarScrollBehavior,
                        onNavigationIconClick = onNavigationIconClick,
                    )
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = floatingBarClearance),
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding)
                        .hazeSource(hazeState),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = topContentPadding,
                                bottom = floatingBarClearance,
                            ),
                    ) {
                        when (appSettingsUiState) {
                            AppSettingsUiState.Loading -> {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }

                            is AppSettingsUiState.Success -> {
                                if (appSettingsUiState.appSettings.isNotEmpty()) {
                                    Success(
                                        appSettingsUiState = appSettingsUiState,
                                        onCheckAppSetting = onCheckAppSetting,
                                        onDeleteAppSettingsItem = onDeleteAppSetting,
                                    )
                                } else {
                                    Empty(
                                        title = stringResource(R.string.no_settings_found),
                                        subtitle = stringResource(R.string.add_your_first_settings),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AppSettingsFloatingBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                hazeState = hazeState,
                stacked = stacked,
                onRefreshIconClick = onRevertAppSettings,
                onSettingsIconClick = {
                    showAppSettingDialog = true
                },
                onShortcutIconClick = onGetPinShortcut,
                onSettingsSuggestIconClick = {
                    showTemplateDialog = true
                },
                onApplyClick = onApplyAppSettings,
            )
        }
    }

    if (showAppSettingDialog) {
        AppSettingDialog(
            componentName = appSettingsRouteData.componentName,
            secureSettings = secureSettings,
            onAddAppSetting = onAddAppSetting,
            onDismissRequest = {
                showAppSettingDialog = false
            },
            onGetSecureSettingsByName = onGetSecureSettingsByName,
        )
    }

    if (showTemplateDialog) {
        TemplateDialog(
            appSettingTemplates = appSettingTemplates,
            componentName = appSettingsRouteData.componentName,
            onAddAppSetting = onAddAppSetting,
            onDismissRequest = {
                showTemplateDialog = false
            },
        )
    }

    if (showWriteSecureSettingsDialog) {
        WriteSecureSettingsDialog(
            onDismissRequest = {
                showWriteSecureSettingsDialog = false
            },
        )
    }

    when (getPinShortcutResult) {
        GetPinShortcutResult.RequestPinShortcut -> {
            RequestPinShortcutDialog(
                icon = activityIcon,
                initialLabel = appSettingsRouteData.activityLabel,
                onDismissRequest = onResetGetPinShortcutResult,
                onRequestPinShortcut = onRequestPinShortcut,
            )
        }

        is GetPinShortcutResult.UpdatePinShortcut -> {
            UpdatePinShortcutDialog(
                icon = activityIcon,
                getoShortcutInfoCompat = getPinShortcutResult.getoShortcutInfoCompat,
                onDismissRequest = onResetGetPinShortcutResult,
                onUpdatePinShortcut = onUpdatePinShortcut,
            )
        }

        GetPinShortcutResult.UnsupportedLauncher, null -> Unit
    }
}

@OptIn(FlowPreview::class)
@Composable
private fun AppSettingsLaunchedEffects(
    appSettingsRouteData: AppSettingsRouteData,
    snackbarHostState: SnackbarHostState,
    activityIcon: ByteArray?,
    addAppSettingResult: AddAppSettingResult?,
    applyAppSettingsResult: AppSettingsResult?,
    revertAppSettingsResult: AppSettingsResult?,
    requestPinShortcutResult: RequestPinShortcutResult?,
    getPinShortcutResult: GetPinShortcutResult?,
    updatePinShortcutResult: UpdatePinShortcutResult?,
    onResetApplyAppSettingsResult: () -> Unit,
    onResetRevertAppSettingsResult: () -> Unit,
    onResetRequestPinShortcutResult: () -> Unit,
    onResetAddAppSettingResult: () -> Unit,
    onShowWriteSecureSettingsDialog: () -> Unit,
    onResetGetPinShortcutResult: () -> Unit,
    onResetUpdatePinShortcutResult: () -> Unit,
) {
    val context = LocalContext.current

    val androidLauncherAppsWrapper = LocalLauncherApps.current

    val androidNotificationManagerWrapper = LocalNotificationManager.current

    val appSettingsDisabled = stringResource(id = R.string.app_settings_disabled)

    val emptyAppSettingsList = stringResource(id = R.string.empty_app_settings_list)

    val getoSettings = stringResource(id = R.string.ryo_settings)

    val applySuccess = stringResource(id = R.string.apply_success)

    val applyFailure = stringResource(id = R.string.apply_failure)

    val revertFailure = stringResource(id = R.string.revert_failure)

    val revertSuccess = stringResource(id = R.string.revert_success)

    val shortcutUpdateImmutableShortcuts =
        stringResource(id = R.string.shortcut_update_immutable_shortcuts)

    val shortcutUpdateFailed = stringResource(id = R.string.shortcut_update_failed)

    val shortcutUpdateSuccess = stringResource(id = R.string.shortcut_update_success)

    val supportedLauncher = stringResource(id = R.string.supported_launcher)

    val unsupportedLauncher = stringResource(id = R.string.unsupported_launcher)

    val invalidValues = stringResource(R.string.settings_has_invalid_values)

    val appSettingAddSuccess = stringResource(R.string.app_setting_added_successfully)

    val appSettingAddFailed = stringResource(R.string.app_setting_already_exists)

    LaunchedEffect(key1 = applyAppSettingsResult) {
        when (applyAppSettingsResult) {
            AppSettingsResult.DisabledAppSettings -> {
                snackbarHostState.showSnackbar(message = appSettingsDisabled)

                onResetApplyAppSettingsResult()
            }

            AppSettingsResult.EmptyAppSettings -> {
                snackbarHostState.showSnackbar(message = emptyAppSettingsList)

                onResetApplyAppSettingsResult()
            }

            AppSettingsResult.Failure -> {
                snackbarHostState.showSnackbar(message = applyFailure)

                onResetApplyAppSettingsResult()
            }

            AppSettingsResult.NoPermission -> {
                onShowWriteSecureSettingsDialog()

                onResetApplyAppSettingsResult()
            }

            AppSettingsResult.Success -> {
                val notificationId = appSettingsRouteData.componentName.hashCode()

                androidNotificationManagerWrapper.notify(
                    id = notificationId,
                    notification = getNotification(
                        context = context,
                        notificationId = notificationId,
                        componentName = appSettingsRouteData.componentName,
                        icon = activityIcon,
                        contentTitle = getoSettings,
                        contentText = applySuccess,
                    ),
                )

                androidLauncherAppsWrapper.startMainActivity(componentName = appSettingsRouteData.componentName)

                onResetApplyAppSettingsResult()
            }

            AppSettingsResult.InvalidValues -> {
                snackbarHostState.showSnackbar(message = invalidValues)

                onResetApplyAppSettingsResult()
            }

            null -> Unit
        }
    }

    LaunchedEffect(key1 = revertAppSettingsResult) {
        when (revertAppSettingsResult) {
            AppSettingsResult.DisabledAppSettings -> {
                snackbarHostState.showSnackbar(message = appSettingsDisabled)
            }

            AppSettingsResult.EmptyAppSettings -> {
                snackbarHostState.showSnackbar(message = emptyAppSettingsList)

                onResetRevertAppSettingsResult()
            }

            AppSettingsResult.Failure -> {
                snackbarHostState.showSnackbar(message = revertFailure)

                onResetRevertAppSettingsResult()
            }

            AppSettingsResult.NoPermission -> {
                onShowWriteSecureSettingsDialog()

                onResetRevertAppSettingsResult()
            }

            AppSettingsResult.Success -> {
                snackbarHostState.showSnackbar(message = revertSuccess)

                onResetRevertAppSettingsResult()
            }

            AppSettingsResult.InvalidValues -> {
                snackbarHostState.showSnackbar(message = invalidValues)

                onResetRevertAppSettingsResult()
            }

            null -> Unit
        }
    }

    LaunchedEffect(key1 = requestPinShortcutResult) {
        when (requestPinShortcutResult) {
            RequestPinShortcutResult.SupportedLauncher -> {
                snackbarHostState.showSnackbar(message = supportedLauncher)

                onResetRequestPinShortcutResult()
            }

            RequestPinShortcutResult.UnsupportedLauncher -> {
                snackbarHostState.showSnackbar(message = unsupportedLauncher)

                onResetRequestPinShortcutResult()
            }

            null -> Unit
        }
    }

    LaunchedEffect(key1 = addAppSettingResult) {
        when (addAppSettingResult) {
            AddAppSettingResult.Success -> {
                snackbarHostState.showSnackbar(message = appSettingAddSuccess)

                onResetAddAppSettingResult()
            }

            AddAppSettingResult.Failed -> {
                snackbarHostState.showSnackbar(message = appSettingAddFailed)

                onResetAddAppSettingResult()
            }

            null -> Unit
        }
    }

    LaunchedEffect(key1 = getPinShortcutResult) {
        if (getPinShortcutResult == GetPinShortcutResult.UnsupportedLauncher) {
            snackbarHostState.showSnackbar(message = unsupportedLauncher)

            onResetGetPinShortcutResult()
        }
    }

    LaunchedEffect(key1 = updatePinShortcutResult) {
        when (updatePinShortcutResult) {
            UpdatePinShortcutResult.UnsupportedLauncher -> {
                snackbarHostState.showSnackbar(message = unsupportedLauncher)

                onResetUpdatePinShortcutResult()
            }

            UpdatePinShortcutResult.UpdateSuccess -> {
                snackbarHostState.showSnackbar(message = shortcutUpdateSuccess)

                onResetUpdatePinShortcutResult()
            }

            UpdatePinShortcutResult.UpdateFailure -> {
                snackbarHostState.showSnackbar(message = shortcutUpdateFailed)

                onResetUpdatePinShortcutResult()
            }

            UpdatePinShortcutResult.UpdateImmutableShortcuts -> {
                snackbarHostState.showSnackbar(message = shortcutUpdateImmutableShortcuts)

                onResetUpdatePinShortcutResult()
            }

            null -> Unit
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSettingsTopAppBar(
    modifier: Modifier = Modifier,
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    onNavigationIconClick: () -> Unit,
) {
    LargeTopAppBar(
        modifier = modifier,
        title = {
            Text(text = title, maxLines = 1)
        },
        navigationIcon = {
            IconButton(onClick = onNavigationIconClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun AppSettingsFloatingBar(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    stacked: Boolean,
    onRefreshIconClick: () -> Unit,
    onSettingsIconClick: () -> Unit,
    onShortcutIconClick: () -> Unit,
    onSettingsSuggestIconClick: () -> Unit,
    onApplyClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (stacked) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppSettingsFloatingActionsCapsule(
                    hazeState = hazeState,
                    onRefreshIconClick = onRefreshIconClick,
                    onSettingsIconClick = onSettingsIconClick,
                    onShortcutIconClick = onShortcutIconClick,
                    onSettingsSuggestIconClick = onSettingsSuggestIconClick,
                )
                AppSettingsApplyButton(
                    hazeState = hazeState,
                    onClick = onApplyClick,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppSettingsFloatingActionsCapsule(
                    hazeState = hazeState,
                    onRefreshIconClick = onRefreshIconClick,
                    onSettingsIconClick = onSettingsIconClick,
                    onShortcutIconClick = onShortcutIconClick,
                    onSettingsSuggestIconClick = onSettingsSuggestIconClick,
                )
                AppSettingsApplyButton(
                    hazeState = hazeState,
                    onClick = onApplyClick,
                )
            }
        }
    }
}

@Composable
private fun AppSettingsFloatingActionsCapsule(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    onRefreshIconClick: () -> Unit,
    onSettingsIconClick: () -> Unit,
    onShortcutIconClick: () -> Unit,
    onSettingsSuggestIconClick: () -> Unit,
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val capsuleStyle = rememberCapsuleHazeStyle(tintColor = containerColor)
    val rimBrush = rememberCapsuleRimBrush()

    HazeCapsuleSurface(
        modifier = modifier.height(56.dp),
        hazeState = hazeState,
        style = capsuleStyle,
        rimBrush = rimBrush,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onRefreshIconClick) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.revert))
            }
            IconButton(onClick = onSettingsIconClick) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.add_app_setting))
            }
            IconButton(onClick = onShortcutIconClick) {
                Icon(Icons.Default.AppShortcut, contentDescription = stringResource(R.string.add_shortcut))
            }
            IconButton(onClick = onSettingsSuggestIconClick) {
                Icon(Icons.Default.SettingsSuggest, contentDescription = stringResource(R.string.templates))
            }
        }
    }
}

@Composable
private fun AppSettingsApplyButton(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    onClick: () -> Unit,
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val playTint = lerp(containerColor, MaterialTheme.colorScheme.primaryContainer, 0.4f)
    val playStyle = rememberCapsuleHazeStyle(tintColor = playTint)
    val rimBrush = rememberCapsuleRimBrush()

    HazeCapsuleSurface(
        modifier = modifier
            .size(56.dp)
            .clickable(onClick = onClick, role = Role.Button),
        hazeState = hazeState,
        style = playStyle,
        rimBrush = rimBrush,
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = stringResource(R.string.apply),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun rememberCapsuleHazeStyle(tintColor: Color): HazeBlurStyle {
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val tintAlpha = if (containerColor.luminance() >= 0.5f) 0.6f else 0.65f
    return remember(containerColor, tintColor, tintAlpha) {
        HazeBlurStyle {
            blurRadius(24.dp)
            backgroundColor(containerColor)
            colorEffects(
                listOf(HazeColorEffect.tint(tintColor.copy(alpha = tintAlpha))),
            )
        }
    }
}

@Composable
private fun rememberCapsuleRimBrush(): Brush {
    val isLight = MaterialTheme.colorScheme.surfaceContainer.luminance() >= 0.5f
    return remember(isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.75f else 0.22f),
                Color.White.copy(alpha = if (isLight) 0.2f else 0.06f),
            ),
        )
    }
}

@Composable
private fun HazeCapsuleSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    style: HazeBlurStyle,
    rimBrush: Brush,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.12f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .clip(shape)
            .hazeBlur(input = HazeInput.Backdrop(hazeState), style = style)
            .border(1.dp, rimBrush, shape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun Empty(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
) {
    Column(
        modifier = modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            modifier = Modifier.size(100.dp),
            imageVector = Icons.Default.Android,
            contentDescription = null,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(text = title, style = MaterialTheme.typography.titleLarge)

        Spacer(modifier = Modifier.height(10.dp))

        Text(text = subtitle, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Success(
    modifier: Modifier = Modifier,
    appSettingsUiState: AppSettingsUiState.Success,
    onCheckAppSetting: (AppSetting) -> Unit,
    onDeleteAppSettingsItem: (AppSetting) -> Unit,
) {
    LazyColumn(modifier = modifier) {
        items(items = appSettingsUiState.appSettings, key = { it.id }) { appSettings ->
            AppSettingItem(
                appSetting = appSettings,
                onCheckedChange = { check ->
                    onCheckAppSetting(
                        appSettings.copy(enabled = check),
                    )
                },
                onDeleteClick = {
                    onDeleteAppSettingsItem(appSettings)
                },
            )
        }
    }
}

@Composable
private fun LazyItemScope.AppSettingItem(
    modifier: Modifier = Modifier,
    appSetting: AppSetting,
    onCheckedChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
) {
    ListItem(
        modifier = modifier.animateItem(),
        headlineContent = {
            Text(
                text = appSetting.label,
            )
        },
        overlineContent = {
            Text(
                text = appSetting.key,
            )
        },
        supportingContent = {
            Text(
                text = appSetting.settingType.getSettingTypeTitle(),
            )
        },
        leadingContent = {
            Checkbox(
                checked = appSetting.enabled,
                onCheckedChange = onCheckedChange,
            )
        },
        trailingContent = {
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                )
            }
        },
    )
}

private fun getNotification(
    context: Context,
    notificationId: Int,
    componentName: String,
    icon: ByteArray?,
    contentTitle: String,
    contentText: String,
): Notification {
    val revertIntent = Intent(context, RevertSettingsBroadcastReceiver::class.java).apply {
        action = ACTION_REVERT_SETTINGS
        putExtra(NOTIFICATION_EXTRA_COMPONENT_NAME, componentName)
        putExtra(NOTIFICATION_EXTRA_NOTIFICATION_ID, notificationId)
    }

    val revertPendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        revertIntent,
        FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE,
    )

    return NotificationCompat.Builder(
        context,
        AndroidNotificationManagerWrapper.NOTIFICATION_CHANNEL_ID,
    ).apply {
        setSmallIcon(com.android.geto.R.drawable.baseline_settings_24)

        icon?.let {
            setLargeIcon(
                BitmapFactory.decodeByteArray(
                    icon,
                    0,
                    icon.size,
                ),
            )
        }

        setContentTitle(contentTitle)
        setContentText(contentText)
        setPriority(NotificationCompat.PRIORITY_DEFAULT)
        addAction(
            com.android.geto.R.drawable.baseline_settings_24,
            context.getString(com.android.geto.R.string.revert),
            revertPendingIntent,
        )
    }.build()
}

@Composable
internal fun SettingType.getSettingTypeTitle() = when (this) {
    SettingType.SYSTEM -> stringResource(R.string.system)
    SettingType.SECURE -> stringResource(R.string.secure)
    SettingType.GLOBAL -> stringResource(R.string.global)
}
