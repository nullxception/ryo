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
package com.android.geto.platform.assetmanager

import android.content.Context
import com.android.geto.domain.model.AppSettingTemplate
import com.android.geto.domain.platform.AssetManagerWrapper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

internal class DefaultAssetManagerWrapper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AssetManagerWrapper {
    override suspend fun getAppSettingTemplates(): List<AppSettingTemplate> = withContext(Dispatchers.IO) {
        val jsonString = try {
            context.assets
                .open("AppSettingTemplates.json")
                .bufferedReader()
                .use { it.readText() }
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        runCatching {
            Json.decodeFromString<List<AppSettingTemplate>>(jsonString)
        }.getOrDefault(emptyList())
    }
}
