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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.geto.data.preferences.UserPreferences
import com.android.geto.domain.model.LauncherAppsActivityInfo
import com.android.geto.domain.model.LauncherAppsActivityInfoData
import com.android.geto.domain.model.SortLauncherAppsActivityInfo
import com.android.geto.domain.model.SortOrderLauncherAppsActivityInfo
import com.android.geto.domain.platform.LauncherAppsWrapper
import com.android.geto.domain.repository.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AppsViewModel @Inject constructor(
    launcherAppsWrapper: LauncherAppsWrapper,
    private val userPreferences: UserPreferences,
    appSettingsRepository: AppSettingsRepository,
) : ViewModel() {
    private val _textFlow = MutableStateFlow<String?>(null)

    private val filterOptionsFlow = userPreferences.userData.map {
        AppsFilterOptions(
            sort = it.sortLauncherAppsActivityInfo,
            sortOrder = it.sortOrderLauncherAppsActivityInfo,
            showSystem = it.showSystem,
        )
    }.distinctUntilChanged()

    private val partitionedAppsFlow =
        combine(
            _textFlow,
            launcherAppsWrapper.getActivityListFlow(),
            filterOptionsFlow,
            appSettingsRepository.appSettingsFlow,
        ) { text, launcherAppsActivityInfos, filterOptions, appSettings ->
            val comparator = when (filterOptions.sort) {
                SortLauncherAppsActivityInfo.Name -> {
                    compareBy(String.CASE_INSENSITIVE_ORDER) { it.activityLabel }
                }

                SortLauncherAppsActivityInfo.UpdateTime -> {
                    compareBy<LauncherAppsActivityInfo> { it.lastUpdateTime }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.activityLabel }
                }

                SortLauncherAppsActivityInfo.InstallTime -> {
                    compareBy<LauncherAppsActivityInfo> { it.firstInstallTime }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.activityLabel }
                }
            }

            val filteredLauncherAppsActivityInfos = if (filterOptions.showSystem) {
                launcherAppsActivityInfos
            } else {
                launcherAppsActivityInfos.filterNot { it.isSystem }
            }

            val sortedLauncherAppsActivityInfos = filteredLauncherAppsActivityInfos.sortedWith(
                if (filterOptions.sortOrder == SortOrderLauncherAppsActivityInfo.Ascending) {
                    comparator
                } else {
                    comparator.reversed()
                },
            )

            val searchedApps = if (text.isNullOrEmpty()) {
                sortedLauncherAppsActivityInfos
            } else {
                sortedLauncherAppsActivityInfos.filter {
                    it.activityLabel.contains(
                        other = text,
                        ignoreCase = true,
                    )
                }
            }

            val configuredComponentNames = appSettings.mapTo(mutableSetOf()) { it.componentName }
            searchedApps.partition { it.componentName in configuredComponentNames }
        }.flowOn(Dispatchers.Default)

    val appsUiState =
        combine(
            partitionedAppsFlow,
            userPreferences.userData,
        ) { partitionedApps, userData ->
            AppsUiState.Success(
                LauncherAppsActivityInfoData(
                    configuredApps = partitionedApps.first,
                    otherApps = partitionedApps.second,
                    userData = userData,
                ),
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppsUiState.Loading,
        )

    private data class AppsFilterOptions(
        val sort: SortLauncherAppsActivityInfo,
        val sortOrder: SortOrderLauncherAppsActivityInfo,
        val showSystem: Boolean,
    )

    fun search(text: String) {
        _textFlow.update { text }
    }

    fun updateSortLauncherAppsActivityInfo(sortLauncherAppsActivityInfo: SortLauncherAppsActivityInfo) {
        viewModelScope.launch {
            userPreferences.updateSortLauncherAppsActivityInfo(sortLauncherAppsActivityInfo = sortLauncherAppsActivityInfo)
        }
    }

    fun updateSortOrderLauncherAppsActivityInfo(sortOrderLauncherAppsActivityInfo: SortOrderLauncherAppsActivityInfo) {
        viewModelScope.launch {
            userPreferences.updateSortOrderLauncherAppsActivityInfo(
                sortOrderLauncherAppsActivityInfo = sortOrderLauncherAppsActivityInfo,
            )
        }
    }

    fun updateShowSystem(showSystem: Boolean) {
        viewModelScope.launch {
            userPreferences.updateShowSystem(showSystem = showSystem)
        }
    }
}
