// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.utils

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import com.labibrafat.sidekick.domain.model.AppSelection
import com.labibrafat.sidekick.domain.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppUtil {
    private const val TAG = "AppUtil"
    private const val ICON_SIZE = 64
    private const val MAX_ICON_CACHE_ENTRIES = 160

    private val iconCache = LruCache<String, Bitmap>(MAX_ICON_CACHE_ENTRIES)

    fun hasSystemFlag(
        context: Context,
        packageName: String,
    ): Boolean =
        try {
            (context.packageManager.getApplicationInfo(packageName, 0).flags and ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (_: Exception) {
            false
        }

    suspend fun getLaunchableApps(context: Context, includeSelf: Boolean = false): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(launcherIntent, 0)
                val seenPackages = HashSet<String>(resolved.size)
                resolved.mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if ((!includeSelf && pkg == context.packageName) || !seenPackages.add(pkg)) {
                        return@mapNotNull null
                    }
                    val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
                    val isSystemApp =
                        (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    InstalledAppInfo(
                        packageName = pkg,
                        appName = runCatching { info.loadLabel(pm).toString() }.getOrElse { pm.getApplicationLabel(appInfo).toString() },
                        isEnabled = false,
                        icon = getLowQualityIcon(context, pkg).asImageBitmap(),
                        isSystemApp = isSystemApp,
                        lastUpdated = 0L,
                    )
                }.sortedBy { it.appName.lowercase() }
            } catch (e: Exception) {
                Log.e(TAG, "Error querying launchable apps: ${e.message}")
                emptyList()
            }
        }

    suspend fun getInstalledApps(context: Context, includeSelf: Boolean = false): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val allApps =
                    pm.getInstalledApplications(0).filter { appInfo ->
                        includeSelf || appInfo.packageName != context.packageName
                    }

                allApps.mapNotNull { appInfo ->
                    try {
                        val flags = appInfo.flags
                        val isSystemApp =
                            (flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                                (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

                        InstalledAppInfo(
                            packageName = appInfo.packageName,
                            appName = pm.getApplicationLabel(appInfo).toString(),
                            isEnabled = false,
                            icon = getLowQualityIcon(context, appInfo.packageName).asImageBitmap(),
                            isSystemApp = isSystemApp,
                            lastUpdated = System.currentTimeMillis(),
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Error loading app ${appInfo.packageName}: ${e.message}")
                        null
                    }
                }.sortedBy { it.appName.lowercase() }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting installed apps: ${e.message}")
                emptyList()
            }
        }

    fun mergeWithSavedApps(
        installedApps: List<InstalledAppInfo>,
        savedSelections: List<AppSelection>,
        defaultEnabled: Boolean = false,
    ): List<InstalledAppInfo> {
        val savedSelectionsMap = savedSelections.associateBy { it.packageName }

        return installedApps
            .map { installedApp ->
                val savedSelection = savedSelectionsMap[installedApp.packageName]
                installedApp.copy(isEnabled = savedSelection?.isEnabled ?: defaultEnabled)
            }.sortedBy { it.appName.lowercase() }
    }

    private fun getLowQualityIcon(
        context: Context,
        packageName: String,
    ): Bitmap {
        iconCache.get(packageName)?.let { return it }

        val drawable =
            try {
                context.packageManager.getApplicationIcon(packageName)
            } catch (_: Exception) {
                context.packageManager.defaultActivityIcon
            }

        val bitmap =
            when (drawable) {
                is BitmapDrawable -> {
                    val b = drawable.bitmap
                    if (b.width > ICON_SIZE || b.height > ICON_SIZE) {
                        Bitmap.createScaledBitmap(b, ICON_SIZE, ICON_SIZE, true)
                    } else {
                        b
                    }
                }

                else -> {
                    val bmp = createBitmap(ICON_SIZE, ICON_SIZE)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, ICON_SIZE, ICON_SIZE)
                    drawable.draw(canvas)
                    bmp
                }
            }

        iconCache.put(packageName, bitmap)
        return bitmap
    }
}
