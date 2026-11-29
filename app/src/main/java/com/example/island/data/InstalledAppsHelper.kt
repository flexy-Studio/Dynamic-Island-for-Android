package com.example.island.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppEntry(
    val packageName: String,
    val appName: String,
    val icon: Bitmap?
)

object InstalledAppsHelper {
    suspend fun loadFilterableApps(
        context: Context,
        extraPackageNames: Set<String> = emptySet()
    ): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        val seen = linkedMapOf<String, InstalledAppEntry>()
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || seen.containsKey(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching {
                BitmapUtils.drawableToBitmap(info.loadIcon(pm), maxSizePx = 72)
            }.getOrNull()
            seen[pkg] = InstalledAppEntry(pkg, label, icon)
        }

        for (pkg in extraPackageNames) {
            if (pkg == selfPkg || seen.containsKey(pkg)) continue
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            val label = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() } ?: pkg
            val icon = runCatching {
                BitmapUtils.drawableToBitmap(pm.getApplicationIcon(pkg), maxSizePx = 72)
            }.getOrNull()
            seen[pkg] = InstalledAppEntry(pkg, label, icon)
        }

        seen.values.sortedBy { it.appName.lowercase() }
    }
}
