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
package com.android.geto.platform.packagemanager

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import com.android.geto.domain.platform.PackageManagerWrapper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class DefaultPackageManagerWrapper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PackageManagerWrapper {
    private val packageManager = context.packageManager
    private val iconSizePx = (ICON_SIZE_DP * context.resources.displayMetrics.density).roundToInt()
    private val activityIconCache =
        object : LruCache<String, Bitmap>(MAX_ICON_CACHE_KB) {
            override fun sizeOf(
                key: String,
                value: Bitmap,
            ): Int = value.byteCount / 1024
        }

    @Volatile
    private var lastUpdateTimesCache: Map<String, Long>? = null

    override fun getCachedActivityIcon(componentName: String): Bitmap? = activityIconCache.get(componentName)

    override suspend fun getActivityIcon(componentName: String): Bitmap? = activityIconCache.get(componentName) ?: withContext(Dispatchers.IO) {
        try {
            ComponentName.unflattenFromString(componentName)?.let {
                packageManager.getActivityIcon(it)
                    .toBitmap(width = iconSizePx, height = iconSizePx)
                    .also { bitmap ->
                        activityIconCache.put(componentName, bitmap)
                    }
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    @SuppressLint("QueryPermissionsNeeded")
    override suspend fun getLastUpdateTimes(): Map<String, Long> = lastUpdateTimesCache ?: withContext(Dispatchers.IO) {
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            packageManager.getInstalledPackages(0)
        }

        packages.associate { it.packageName to it.lastUpdateTime }.also {
            lastUpdateTimesCache = it
        }
    }

    override fun invalidatePackageCache(packageName: String?) {
        lastUpdateTimesCache = null
        if (packageName == null) {
            activityIconCache.evictAll()
            return
        }
        activityIconCache.snapshot().keys
            .filter { it.startsWith("$packageName/") }
            .forEach(activityIconCache::remove)
    }

    override fun isSystem(flags: Int): Boolean = (flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0

    private companion object {
        const val ICON_SIZE_DP = 50f
        const val MAX_ICON_CACHE_KB = 8 * 1024
    }
}
