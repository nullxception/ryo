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
package com.android.geto.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.geto.domain.model.SortLauncherAppsActivityInfo
import com.android.geto.domain.model.SortOrderLauncherAppsActivityInfo
import com.android.geto.domain.model.Theme
import com.android.geto.domain.model.UserData
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

@Singleton
class UserPreferences @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val userData: Flow<UserData> = context.userPreferencesDataStore.data.map { preferences ->
        UserData(
            theme = preferences[Keys.THEME].toEnum(Theme.FOLLOW_SYSTEM),
            dynamicTheme = preferences[Keys.DYNAMIC_THEME] ?: false,
            sortLauncherAppsActivityInfo = preferences[Keys.SORT].toEnum(SortLauncherAppsActivityInfo.Name),
            sortOrderLauncherAppsActivityInfo = preferences[Keys.SORT_ORDER].toEnum(SortOrderLauncherAppsActivityInfo.Ascending),
            showSystem = preferences[Keys.SHOW_SYSTEM] ?: false,
        )
    }

    suspend fun updateTheme(theme: Theme) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.THEME] = theme.name
        }
    }

    suspend fun updateDynamicTheme(dynamicTheme: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.DYNAMIC_THEME] = dynamicTheme
        }
    }

    suspend fun updateSortLauncherAppsActivityInfo(sortLauncherAppsActivityInfo: SortLauncherAppsActivityInfo) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.SORT] = sortLauncherAppsActivityInfo.name
        }
    }

    suspend fun updateSortOrderLauncherAppsActivityInfo(sortOrderLauncherAppsActivityInfo: SortOrderLauncherAppsActivityInfo) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.SORT_ORDER] = sortOrderLauncherAppsActivityInfo.name
        }
    }

    suspend fun updateShowSystem(showSystem: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.SHOW_SYSTEM] = showSystem
        }
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val DYNAMIC_THEME = booleanPreferencesKey("dynamic_theme")
        val SORT = stringPreferencesKey("sort")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val SHOW_SYSTEM = booleanPreferencesKey("show_system")
    }
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T = enumValues<T>().firstOrNull { it.name == this } ?: default
