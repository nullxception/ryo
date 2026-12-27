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
import androidx.annotation.StringRes
import com.android.geto.domain.model.AppSetting
import com.android.geto.domain.model.AppSettingTemplate
import com.android.geto.domain.model.GetoShortcutInfoCompat
import com.android.geto.domain.model.SecureSetting

data class AppSettingsUiState(
    val isLoading: Boolean = true,
    val appSettings: List<AppSetting> = emptyList(),
    val activityIcon: Bitmap? = null,
    val appSettingTemplates: List<AppSettingTemplate> = emptyList(),
    val secureSettings: List<SecureSetting> = emptyList(),
    val pinShortcutDialog: PinShortcutDialog? = null,
)

sealed interface PinShortcutDialog {
    data object Request : PinShortcutDialog

    data class Update(val shortcut: GetoShortcutInfoCompat) : PinShortcutDialog
}

sealed interface AppSettingsEvent {
    data class ShowMessage(@param:StringRes val messageRes: Int) : AppSettingsEvent

    data object AppSettingsApplied : AppSettingsEvent

    data object RequestWriteSecureSettings : AppSettingsEvent
}
