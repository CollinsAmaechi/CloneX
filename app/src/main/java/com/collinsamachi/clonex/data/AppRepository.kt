package com.collinsamachi.clonex.data

import android.content.Context
import android.content.Intent

class AppRepository(private val context: Context) {
    @Suppress("DEPRECATION")
    fun getLaunchableApps(): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return context.packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { resolve ->
                val info = resolve.activityInfo ?: return@mapNotNull null
                if (info.packageName == context.packageName) return@mapNotNull null
                InstalledApp(
                    label = resolve.loadLabel(context.packageManager).toString(),
                    packageName = info.packageName,
                    isSystemApp = (info.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
