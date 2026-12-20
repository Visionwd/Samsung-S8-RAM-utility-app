package com.example.data

data class RamInfo(
    val totalMb: Long = 0L,
    val availableMb: Long = 0L,
    val usedMb: Long = 0L,
    val thresholdMb: Long = 0L,
    val isLowMemory: Boolean = false
) {
    val usedPercent: Int
        get() = if (totalMb > 0L) ((usedMb * 100L) / totalMb).toInt().coerceIn(0, 100) else 0

    val usedFraction: Float
        get() = if (totalMb > 0L) (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AppItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val apkSizeMb: Float,
    val isSystemApp: Boolean,
    val isRunningProcess: Boolean,
    val isLikelyBloatware: Boolean,
    val processName: String? = null,
    val lastUsedTimestamp: Long = 0L,
    val isExcluded: Boolean = false
)

data class RamRefreshResult(
    val killedCount: Int,
    val freedMb: Long,
    val afterAvailableMb: Long
)

enum class ForceStopMode {
    STANDARD,
    ACCESSIBILITY,
    ROOT
}

data class TaskFilterState(
    val showProcesses: Boolean = true,
    val showSystemApps: Boolean = false,
    val showAllApps: Boolean = true,
    val showAllAppsAndProcesses: Boolean = false,
    val bloatwareOnly: Boolean = false,
    val excludedOnly: Boolean = false
)
