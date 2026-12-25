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
import androidx.compose.runtime.rememberUpdatedState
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
import com.android.geto.domain.model.AppSetting
import com.android.geto.domain.model.AppSettingTemplate
import com.android.geto.domain.model.SecureSetting
import com.android.geto.domain.model.SettingType
import com.android.geto.domain.platform.NotificationManagerWrapper
import com.android.geto.domain.platform.NotificationManagerWrapper.Companion.ACTION_REVERT_SETTINGS
import com.android.geto.domain.platform.NotificationManagerWrapper.Companion.NOTIFICATION_EXTRA_COMPONENT_NAME
import com.android.geto.domain.platform.NotificationManagerWrapper.Companion.NOTIFICATION_EXTRA_NOTIFICATION_ID
import com.android.geto.feature.appsettings.dialog.AppSettingDialog
import com.android.geto.feature.appsettings.dialog.RequestPinShortcutDialog
import com.android.geto.feature.appsettings.dialog.TemplateDialog
import com.android.geto.feature.appsettings.dialog.UpdatePinShortcutDialog
import com.android.geto.feature.appsettings.dialog.WriteSecureSettingsDialog
import com.android.geto.feature.appsettings.navigation.AppSettingsRouteData
import com.android.geto.platform.broadcastreceiver.RevertSettingsBroadcastReceiver
import com.android.geto.ui.local.LocalLauncherApps
import com.android.geto.ui.local.LocalNotificationManager
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.Flow

@Composable
internal fun AppSettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: AppSettingsViewModel = hiltViewModel(),
    appSettingsRouteData: AppSettingsRouteData,
    onNavigationIconClick: () -> Unit,
) {
    val appSettingsUiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showWriteSecureSettingsDialog by remember { mutableStateOf(false) }

    AppSettingsEvents(
        events = viewModel.events,
        snackbarHostState = snackbarHostState,
        componentName = appSettingsRouteData.componentName,
        activityIcon = appSettingsUiState.activityIcon,
        onRequestWriteSecureSettings = {
            showWriteSecureSettingsDialog = true
        },
    )

    AppSettingsScreen(
        modifier = modifier,
        appSettingsRouteData = appSettingsRouteData,
        appSettingsUiState = appSettingsUiState,
        snackbarHostState = snackbarHostState,
        onApplyAppSettings = viewModel::applyAppSettings,
        onRevertAppSettings = viewModel::revertAppSettings,
        onCheckAppSetting = viewModel::checkAppSetting,
        onDeleteAppSetting = viewModel::deleteAppSetting,
        onAddAppSetting = viewModel::addAppSetting,
        onRequestPinShortcut = viewModel::requestPinShortcut,
        onGetSecureSettingsByName = viewModel::getSecureSettingsByName,
        onGetPinShortcut = viewModel::getPinShortcut,
        onDismissPinShortcutDialog = viewModel::dismissPinShortcutDialog,
        onUpdatePinShortcut = viewModel::updatePinShortcut,
        onNavigationIconClick = onNavigationIconClick,
    )

    if (showWriteSecureSettingsDialog) {
        WriteSecureSettingsDialog(
            onDismissRequest = {
                showWriteSecureSettingsDialog = false
            },
        )
    }
}

@Composable
private fun AppSettingsEvents(
    events: Flow<AppSettingsEvent>,
    snackbarHostState: SnackbarHostState,
    componentName: String,
    activityIcon: ByteArray?,
    onRequestWriteSecureSettings: () -> Unit,
) {
    val context = LocalContext.current

    val launcherApps = LocalLauncherApps.current

    val notificationManager = LocalNotificationManager.current

    val currentActivityIcon by rememberUpdatedState(activityIcon)

    val currentOnRequestWriteSecureSettings by rememberUpdatedState(onRequestWriteSecureSettings)

    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is AppSettingsEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(message = context.getString(event.messageRes))
                }

                AppSettingsEvent.AppSettingsApplied -> {
                    val notificationId = componentName.hashCode()

                    notificationManager.notify(
                        id = notificationId,
                        notification = getNotification(
                            context = context,
                            notificationId = notificationId,
                            componentName = componentName,
                            icon = currentActivityIcon,
                            contentTitle = context.getString(R.string.ryo_settings),
                            contentText = context.getString(R.string.apply_success),
                        ),
                    )

                    launcherApps.startMainActivity(componentName = componentName)
                }

                AppSettingsEvent.RequestWriteSecureSettings -> {
                    currentOnRequestWriteSecureSettings()
                }
            }
        }
    }
}

@VisibleForTesting
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppSettingsScreen(
    modifier: Modifier = Modifier,
    appSettingsRouteData: AppSettingsRouteData,
    appSettingsUiState: AppSettingsUiState,
    snackbarHostState: SnackbarHostState,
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
    onGetPinShortcut: () -> Unit,
    onDismissPinShortcutDialog: () -> Unit,
    onUpdatePinShortcut: (
        icon: ByteArray?,
        shortLabel: String,
        longLabel: String,
    ) -> Unit,
    onNavigationIconClick: () -> Unit,
) {
    var showAppSettingDialog by remember { mutableStateOf(false) }

    var showTemplateDialog by remember { mutableStateOf(false) }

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
                        when {
                            appSettingsUiState.isLoading -> {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }

                            appSettingsUiState.appSettings.isNotEmpty() -> {
                                Success(
                                    appSettings = appSettingsUiState.appSettings,
                                    onCheckAppSetting = onCheckAppSetting,
                                    onDeleteAppSettingsItem = onDeleteAppSetting,
                                )
                            }

                            else -> {
                                Empty(
                                    title = stringResource(R.string.no_settings_found),
                                    subtitle = stringResource(R.string.add_your_first_settings),
                                )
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
            secureSettings = appSettingsUiState.secureSettings,
            onAddAppSetting = onAddAppSetting,
            onDismissRequest = {
                showAppSettingDialog = false
            },
            onGetSecureSettingsByName = onGetSecureSettingsByName,
        )
    }

    if (showTemplateDialog) {
        TemplateDialog(
            appSettingTemplates = appSettingsUiState.appSettingTemplates,
            componentName = appSettingsRouteData.componentName,
            onAddAppSetting = onAddAppSetting,
            onDismissRequest = {
                showTemplateDialog = false
            },
        )
    }

    when (val pinShortcutDialog = appSettingsUiState.pinShortcutDialog) {
        PinShortcutDialog.Request -> {
            RequestPinShortcutDialog(
                icon = appSettingsUiState.activityIcon,
                initialLabel = appSettingsRouteData.activityLabel,
                onDismissRequest = onDismissPinShortcutDialog,
                onRequestPinShortcut = onRequestPinShortcut,
            )
        }

        is PinShortcutDialog.Update -> {
            UpdatePinShortcutDialog(
                icon = appSettingsUiState.activityIcon,
                getoShortcutInfoCompat = pinShortcutDialog.shortcut,
                onDismissRequest = onDismissPinShortcutDialog,
                onUpdatePinShortcut = onUpdatePinShortcut,
            )
        }

        null -> Unit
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
    appSettings: List<AppSetting>,
    onCheckAppSetting: (AppSetting) -> Unit,
    onDeleteAppSettingsItem: (AppSetting) -> Unit,
) {
    LazyColumn(modifier = modifier) {
        items(items = appSettings, key = { it.id }) { appSettings ->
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
        NotificationManagerWrapper.NOTIFICATION_CHANNEL_ID,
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
