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
package com.android.geto.designsystem.component

import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.android.geto.R
import com.android.geto.platform.shizuku.ShizukuUtils
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

@Composable
fun WriteSecureSettingsDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isGranting by remember { mutableStateOf(false) }

    val notRunningMessage = stringResource(R.string.shizuku_not_running)
    val grantSuccessMessage = stringResource(R.string.grant_success)
    val grantFailedMessage = stringResource(R.string.grant_failed)

    val performGrant: () -> Unit = {
        isGranting = true
        coroutineScope.launch {
            val success = ShizukuUtils.grantWriteSecureSettings(context.packageName)
            isGranting = false
            if (success) {
                Toast.makeText(context, grantSuccessMessage, Toast.LENGTH_SHORT).show()
                onDismissRequest()
            } else {
                Toast.makeText(context, grantFailedMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == 1001 && grantResult == PackageManager.PERMISSION_GRANTED) {
                performGrant()
            }
        }
        ShizukuUtils.addPermissionResultListener(listener)
        onDispose { ShizukuUtils.removePermissionResultListener(listener) }
    }

    DialogContainer(
        modifier = modifier.verticalScroll(rememberScrollState()),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
            ) {
                Text(
                    modifier = Modifier.padding(10.dp),
                    text = stringResource(R.string.permission),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    modifier = Modifier.padding(15.dp),
                    text = stringResource(R.string.write_secure_settings_message),
                )
                SelectionContainer {
                    Text(
                        modifier = Modifier.padding(15.dp),
                        text = "pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text(text = stringResource(R.string.okay))
                    }
                    Button(
                        enabled = !isGranting,
                        onClick = {
                            if (!ShizukuUtils.isShizukuAvailable()) {
                                Toast.makeText(context, notRunningMessage, Toast.LENGTH_SHORT).show()
                            } else if (!ShizukuUtils.isShizukuPermissionGranted()) {
                                ShizukuUtils.requestShizukuPermission(1001)
                            } else {
                                performGrant()
                            }
                        },
                    ) {
                        Text(text = stringResource(R.string.grant_via_shizuku))
                    }
                }
            }
        },
        onDismissRequest = onDismissRequest,
    )
}
