package com.example.data

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import android.util.LruCache
import com.example.service.ForceStopAccessibilityService
import java.io.File

object SystemHelper {

    private val iconCache = LruCache<String, Bitmap>(160)

    private val bloatwareKeywords = listOf(
        "bixby",
        "knox",
        "spage",
        "samsung.android.app.cocktailbarservice",
        "samsung.android.app.watchmanager",
        "samsung.android.game",
        "samsung.android.arzone",
        "samsung.android.aremoji",
        "samsung.android.svoice",
        "samsung.android.visionintelligence",
        "samsung.android.authfw",
        "samsung.android.samsungpass",
        "samsung.android.samsungpay",
        "samsung.android.messaging",
        "samsung.android.app.notes",
        "samsung.android.app.tips",
        "samsung.android.kidsinstaller",
        "samsung.android.easysetup",
        "samsung.android.beaconmanager",
        "samsung.android.fmm",
        "samsung.android.rubin",
        "samsung.android.stickercenter",
        "samsung.android.livestickers",
        "samsung.android.mateagent",
        "samsung.android.wellbeing",
        "samsung.android.mobileservice",
        "sec.android.app.sbrowser",
        "sec.android.app.shealth",
        "sec.android.app.samsungapps",
        "sec.android.app.billing",
        "sec.android.app.magnifier",
        "sec.android.app.fm",
        "sec.android.easyonehand",
        "sec.android.daemonapp",
        "facebook.katana",
        "facebook.system",
        "facebook.appmanager",
        "facebook.services",
        "microsoft.skydrive",
        "linkedin.android",
        "hiya",
        "flipboard",
        "dti.",
        "att.",
        "vzw.",
        "tmobile."
    )

    fun getRamInfo(context: Context): RamInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val total = mi.totalMem / (1024L * 1024L)
        val avail = mi.availMem / (1024L * 1024L)
        val threshold = mi.threshold / (1024L * 1024L)
        return RamInfo(
            totalMb = total,
            availableMb = avail,
            usedMb = (total - avail).coerceAtLeast(0L),
            thresholdMb = threshold,
            isLowMemory = mi.lowMemory
        )
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (ForceStopAccessibilityService.instance != null) return true
        val expected = ComponentName(context, ForceStopAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val component = splitter.next()
            if (component.equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun isDeviceRooted(): Boolean {
        val paths = arrayOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/data/local/su",
            "/su/bin/su"
        )
        return paths.any { File(it).exists() }
    }

    fun loadAllInstalledApps(context: Context, excludedPackages: Set<String>): List<AppItem> {
        val pm = context.packageManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        // 1. Active running services & app processes visible to ActivityManager
        val runningProcessMap = mutableMapOf<String, String>()
        try {
            @Suppress("DEPRECATION")
            val runningServices = am.getRunningServices(250)
            runningServices?.forEach { srv ->
                val pkg = srv.service.packageName
                if (!runningProcessMap.containsKey(pkg)) {
                    runningProcessMap[pkg] = srv.process
                }
            }
        } catch (_: Exception) {
        }

        try {
            am.runningAppProcesses?.forEach { proc ->
                proc.pkgList?.forEach { pkg ->
                    if (!runningProcessMap.containsKey(pkg)) {
                        runningProcessMap[pkg] = proc.processName
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 2. Recently active background apps via UsageStats (last 12 hours)
        val recentlyUsedMap = mutableMapOf<String, Long>()
        if (hasUsageStatsPermission(context)) {
            try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val now = System.currentTimeMillis()
                val stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    now - 12L * 3600L * 1000L,
                    now
                )
                stats?.forEach { stat ->
                    if (stat.lastTimeUsed > 0L) {
                        val prev = recentlyUsedMap[stat.packageName] ?: 0L
                        if (stat.lastTimeUsed > prev) {
                            recentlyUsedMap[stat.packageName] = stat.lastTimeUsed
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val result = ArrayList<AppItem>(installedApps.size)

        for (appInfo in installedApps) {
            if (appInfo.packageName == context.packageName) continue

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isRunning = runningProcessMap.containsKey(appInfo.packageName) ||
                recentlyUsedMap.containsKey(appInfo.packageName)

            val label = try {
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                appInfo.packageName
            }

            val versionName = try {
                pm.getPackageInfo(appInfo.packageName, 0).versionName ?: "1.0"
            } catch (_: Exception) {
                "-"
            }

            val apkSizeMb = try {
                val sizeBytes = appInfo.sourceDir?.let { File(it).length() } ?: 0L
                sizeBytes / (1024f * 1024f)
            } catch (_: Exception) {
                0f
            }

            val lowerPkg = appInfo.packageName.lowercase()
            val isBloatware = bloatwareKeywords.any { lowerPkg.contains(it) }

            result.add(
                AppItem(
                    packageName = appInfo.packageName,
                    appName = label,
                    versionName = versionName,
                    apkSizeMb = apkSizeMb,
                    isSystemApp = isSystem,
                    isRunningProcess = isRunning,
                    isLikelyBloatware = isBloatware,
                    processName = runningProcessMap[appInfo.packageName],
                    lastUsedTimestamp = recentlyUsedMap[appInfo.packageName] ?: 0L,
                    isExcluded = excludedPackages.contains(appInfo.packageName)
                )
            )
        }

        return result.sortedWith(
            compareByDescending<AppItem> { it.isRunningProcess }
                .thenByDescending { it.lastUsedTimestamp }
                .thenBy { it.appName.lowercase() }
        )
    }

    fun getAppIconBitmap(context: Context, packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawableToBitmap(drawable)
            iconCache.put(packageName, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val sizePx = 96
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun performOneClickRamRefresh(context: Context): RamRefreshResult {
        val beforeRam = getRamInfo(context).availableMb
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val prefs = PrefsManager(context)
        val excluded = prefs.getExcludedPackages()
        val useRoot = prefs.forceStopMode == ForceStopMode.ROOT

        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        var killedCount = 0

        for (app in apps) {
            if (app.packageName == context.packageName) continue
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

            if (!isSystem && !excluded.contains(app.packageName)) {
                if (useRoot) {
                    runRootCommand("am force-stop ${app.packageName}")
                } else {
                    try {
                        am.killBackgroundProcesses(app.packageName)
                    } catch (_: Exception) {
                    }
                }
                killedCount++
            }
        }

        System.gc()
        try {
            Thread.sleep(250L)
        } catch (_: InterruptedException) {
        }

        val afterRam = getRamInfo(context).availableMb
        val freed = (afterRam - beforeRam).coerceAtLeast(0L)
        prefs.recordRefresh(killedCount, freed)
        return RamRefreshResult(
            killedCount = killedCount,
            freedMb = freed,
            afterAvailableMb = afterRam
        )
    }

    fun killPackageStandard(context: Context, packageName: String) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        try {
            am.killBackgroundProcesses(packageName)
        } catch (_: Exception) {
        }
    }

    fun runRootCommand(command: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun buildAdbDebloatScript(packageNames: List<String>): String {
        return packageNames.joinToString("\n") { pkg ->
            "adb shell pm uninstall -k --user 0 $pkg"
        }
    }

    fun formatRelativeTime(timestampMs: Long): String? {
        if (timestampMs <= 0L) return null
        val diffMin = ((System.currentTimeMillis() - timestampMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "Just now"
            diffMin < 60L -> "${diffMin}m ago"
            else -> "${diffMin / 60L}h ago"
        }
    }
}
