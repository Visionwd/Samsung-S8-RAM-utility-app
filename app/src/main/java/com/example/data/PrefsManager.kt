package com.example.data

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "ram_utility_prefs"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_EXCLUDED_APPS = "excluded_apps"
        private const val KEY_FORCE_STOP_MODE = "force_stop_mode"
        private const val KEY_AUTO_REFRESH = "auto_refresh"
        private const val KEY_LAST_FREED_MB = "last_freed_mb"
        private const val KEY_LAST_KILLED_COUNT = "last_killed_count"
        private const val KEY_LAST_REFRESH_TIME = "last_refresh_time"
    }

    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()
        }

    var forceStopMode: ForceStopMode
        get() {
            val raw = prefs.getString(KEY_FORCE_STOP_MODE, ForceStopMode.STANDARD.name)
            return ForceStopMode.entries.firstOrNull { it.name == raw } ?: ForceStopMode.STANDARD
        }
        set(value) {
            prefs.edit().putString(KEY_FORCE_STOP_MODE, value.name).apply()
        }

    var autoRefreshRam: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REFRESH, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_REFRESH, value).apply()
        }

    var lastFreedMb: Long
        get() = prefs.getLong(KEY_LAST_FREED_MB, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_FREED_MB, value).apply()
        }

    var lastKilledCount: Int
        get() = prefs.getInt(KEY_LAST_KILLED_COUNT, 0)
        set(value) {
            prefs.edit().putInt(KEY_LAST_KILLED_COUNT, value).apply()
        }

    var lastRefreshTime: Long
        get() = prefs.getLong(KEY_LAST_REFRESH_TIME, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_REFRESH_TIME, value).apply()
        }

    fun getExcludedPackages(): Set<String> {
        return prefs.getStringSet(KEY_EXCLUDED_APPS, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleExcluded(packageName: String): Set<String> {
        val updated = getExcludedPackages().toMutableSet()
        if (!updated.add(packageName)) {
            updated.remove(packageName)
        }
        prefs.edit().putStringSet(KEY_EXCLUDED_APPS, updated).apply()
        return updated
    }

    fun clearAllExclusions() {
        prefs.edit().putStringSet(KEY_EXCLUDED_APPS, emptySet()).apply()
    }

    fun recordRefresh(killedCount: Int, freedMb: Long) {
        prefs.edit()
            .putInt(KEY_LAST_KILLED_COUNT, killedCount)
            .putLong(KEY_LAST_FREED_MB, freedMb)
            .putLong(KEY_LAST_REFRESH_TIME, System.currentTimeMillis())
            .apply()
    }
}
