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

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.android.geto.R
import com.android.geto.domain.model.AppSetting
import com.android.geto.domain.model.AppSettingsResult
import com.android.geto.domain.model.SettingType
import com.android.geto.domain.platform.AssetManagerWrapper
import com.android.geto.domain.platform.PackageManagerWrapper
import com.android.geto.domain.platform.SecureSettingsWrapper
import com.android.geto.domain.platform.ShortcutManagerCompatWrapper
import com.android.geto.domain.repository.AppSettingsRepository
import com.android.geto.domain.usecase.AppSettingsUseCase
import com.android.geto.feature.appsettings.navigation.AppSettingsRouteData
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AppSettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val appSettingsRepository: AppSettingsRepository,
    private val packageManagerWrapper: PackageManagerWrapper,
    private val appSettingsUseCase: AppSettingsUseCase,
    private val assetManagerWrapper: AssetManagerWrapper,
    private val secureSettingsWrapper: SecureSettingsWrapper,
    private val shortcutManagerCompatWrapper: ShortcutManagerCompatWrapper,
) : ViewModel() {
    private val componentName = savedStateHandle.toRoute<AppSettingsRouteData>().componentName

    private val _uiState = MutableStateFlow(AppSettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<AppSettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            appSettingsRepository.getAppSettingsFlowByComponentName(componentName = componentName).collect { appSettings ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        appSettings = appSettings,
                    )
                }
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(activityIcon = packageManagerWrapper.getActivityIcon(componentName = componentName))
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(appSettingTemplates = assetManagerWrapper.getAppSettingTemplates())
            }
        }
    }

    fun applyAppSettings() {
        viewModelScope.launch {
            when (appSettingsUseCase.apply(componentName = componentName)) {
                AppSettingsResult.Success -> _events.send(AppSettingsEvent.AppSettingsApplied)
                AppSettingsResult.Failure -> _events.send(AppSettingsEvent.ShowMessage(R.string.apply_failure))
                AppSettingsResult.NoPermission -> _events.send(AppSettingsEvent.RequestWriteSecureSettings)
                AppSettingsResult.InvalidValues -> _events.send(AppSettingsEvent.ShowMessage(R.string.settings_has_invalid_values))
                AppSettingsResult.EmptyAppSettings -> _events.send(AppSettingsEvent.ShowMessage(R.string.empty_app_settings_list))
                AppSettingsResult.DisabledAppSettings -> _events.send(AppSettingsEvent.ShowMessage(R.string.app_settings_disabled))
            }
        }
    }

    fun revertAppSettings() {
        viewModelScope.launch {
            when (appSettingsUseCase.revert(componentName = componentName)) {
                AppSettingsResult.Success -> _events.send(AppSettingsEvent.ShowMessage(R.string.revert_success))
                AppSettingsResult.Failure -> _events.send(AppSettingsEvent.ShowMessage(R.string.revert_failure))
                AppSettingsResult.NoPermission -> _events.send(AppSettingsEvent.RequestWriteSecureSettings)
                AppSettingsResult.InvalidValues -> _events.send(AppSettingsEvent.ShowMessage(R.string.settings_has_invalid_values))
                AppSettingsResult.EmptyAppSettings -> _events.send(AppSettingsEvent.ShowMessage(R.string.empty_app_settings_list))
                AppSettingsResult.DisabledAppSettings -> _events.send(AppSettingsEvent.ShowMessage(R.string.app_settings_disabled))
            }
        }
    }

    fun checkAppSetting(appSetting: AppSetting) {
        viewModelScope.launch {
            appSettingsRepository.upsertAppSetting(appSetting = appSetting)
        }
    }

    fun deleteAppSetting(appSetting: AppSetting) {
        viewModelScope.launch {
            appSettingsRepository.deleteAppSetting(appSetting = appSetting)
        }
    }

    fun addAppSetting(appSetting: AppSetting) {
        viewModelScope.launch {
            val keys = appSettingsRepository.getAppSettingsByComponentName(componentName = componentName).map { it.key }

            if (appSetting.key !in keys) {
                appSettingsRepository.upsertAppSetting(appSetting = appSetting)

                _events.send(AppSettingsEvent.ShowMessage(R.string.app_setting_added_successfully))
            } else {
                _events.send(AppSettingsEvent.ShowMessage(R.string.app_setting_already_exists))
            }
        }
    }

    fun getSecureSettingsByName(settingType: SettingType, text: String) {
        viewModelScope.launch {
            val secureSettings = secureSettingsWrapper.getSecureSettings(settingType = settingType)
                .filter { it.name?.contains(text) == true }
                .take(20)

            _uiState.update {
                it.copy(secureSettings = secureSettings)
            }
        }
    }

    fun getPinShortcut() {
        viewModelScope.launch {
            if (!shortcutManagerCompatWrapper.isRequestPinShortcutSupported()) {
                _events.send(AppSettingsEvent.ShowMessage(R.string.unsupported_launcher))
                return@launch
            }

            val shortcut = shortcutManagerCompatWrapper.getShortcuts().find { it.id == componentName }

            _uiState.update {
                it.copy(
                    pinShortcutDialog = if (shortcut != null) {
                        PinShortcutDialog.Update(shortcut = shortcut)
                    } else {
                        PinShortcutDialog.Request
                    },
                )
            }
        }
    }

    fun requestPinShortcut(icon: Bitmap?, shortLabel: String, longLabel: String) {
        viewModelScope.launch {
            val supported = shortcutManagerCompatWrapper.isRequestPinShortcutSupported() &&
                shortcutManagerCompatWrapper.requestPinShortcut(
                    componentName = componentName,
                    icon = icon,
                    id = componentName,
                    shortLabel = shortLabel,
                    longLabel = longLabel,
                )

            _events.send(
                AppSettingsEvent.ShowMessage(
                    if (supported) R.string.shortcut_added else R.string.unsupported_launcher,
                ),
            )
        }
    }

    fun updatePinShortcut(icon: Bitmap?, shortLabel: String, longLabel: String) {
        viewModelScope.launch {
            if (!shortcutManagerCompatWrapper.isRequestPinShortcutSupported()) {
                _events.send(AppSettingsEvent.ShowMessage(R.string.unsupported_launcher))
                return@launch
            }

            val shortcut = shortcutManagerCompatWrapper.getShortcuts().find { it.id == componentName }
                ?: return@launch

            val messageRes = try {
                val updated = shortcutManagerCompatWrapper.updateShortcuts(
                    componentName = componentName,
                    icon = icon,
                    id = shortcut.id,
                    shortLabel = shortLabel,
                    longLabel = longLabel,
                )

                if (updated) R.string.shortcut_update_success else R.string.shortcut_update_failed
            } catch (_: IllegalArgumentException) {
                R.string.shortcut_update_immutable_shortcuts
            }

            _events.send(AppSettingsEvent.ShowMessage(messageRes))
        }
    }

    fun dismissPinShortcutDialog() {
        _uiState.update {
            it.copy(pinShortcutDialog = null)
        }
    }
}
