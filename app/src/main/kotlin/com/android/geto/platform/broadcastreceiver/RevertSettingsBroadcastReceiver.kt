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
package com.android.geto.platform.broadcastreceiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.android.geto.R
import com.android.geto.domain.model.AppSettingsResult
import com.android.geto.domain.platform.NotificationManagerWrapper
import com.android.geto.domain.platform.NotificationManagerWrapper.Companion.NOTIFICATION_EXTRA_COMPONENT_NAME
import com.android.geto.domain.platform.NotificationManagerWrapper.Companion.NOTIFICATION_EXTRA_NOTIFICATION_ID
import com.android.geto.domain.usecase.AppSettingsUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class RevertSettingsBroadcastReceiver @Inject constructor() : BroadcastReceiver() {

    @Inject
    lateinit var appSettingsUseCase: AppSettingsUseCase

    @Inject
    lateinit var notificationManagerWrapper: NotificationManagerWrapper

    override fun onReceive(context: Context?, intent: Intent?) {
        val nonNullContext = context ?: return
        val componentName = intent?.extras?.getString(NOTIFICATION_EXTRA_COMPONENT_NAME) ?: return

        val notificationId = intent.extras?.getInt(NOTIFICATION_EXTRA_NOTIFICATION_ID) ?: return

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.Default).launch {
            try {
                val result = appSettingsUseCase.revert(componentName = componentName)

                withContext(Dispatchers.Main) {
                    val messageResId = when (result) {
                        AppSettingsResult.Success -> R.string.revert_success
                        AppSettingsResult.Failure -> R.string.revert_failure
                        AppSettingsResult.NoPermission -> R.string.no_permission
                        AppSettingsResult.InvalidValues -> R.string.settings_has_invalid_values
                        AppSettingsResult.EmptyAppSettings -> R.string.empty_app_settings_list
                        AppSettingsResult.DisabledAppSettings -> R.string.app_settings_disabled
                    }
                    Toast.makeText(nonNullContext, messageResId, Toast.LENGTH_SHORT).show()
                }

                if (result == AppSettingsResult.Success) {
                    notificationManagerWrapper.cancel(notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
