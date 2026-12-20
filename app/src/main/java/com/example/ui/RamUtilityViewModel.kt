package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppItem
import com.example.data.ForceStopMode
import com.example.data.PrefsManager
import com.example.data.RamInfo
import com.example.data.SystemHelper
import com.example.data.TaskFilterState
import com.example.service.ForceStopAccessibilityService
import com.example.widget.RamWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
    TASKS("Tasks"),
    UNINSTALL("Uninstall"),
    TOOLS("Tools")
}

data class RamUtilityUiState(
    val activeTab: AppTab = AppTab.TASKS,
    val isDarkMode: Boolean = true,
    val forceStopMode: ForceStopMode = ForceStopMode.STANDARD,
    val autoRefreshRam: Boolean = true,
    val hasUsagePermission: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isDeviceRooted: Boolean = false,
    val ramInfo: RamInfo = RamInfo(),
    val isLoadingApps: Boolean = true,
    val isRefreshingRam: Boolean = false,
    val allApps: List<AppItem> = emptyList(),
    val excludedPackages: Set<String> = emptySet(),
    val taskQuery: String = "",
    val taskFilter: TaskFilterState = TaskFilterState(),
    val selectedTaskPackages: Set<String> = emptySet(),
    val uninstallQuery: String = "",
    val uninstallShowSystem: Boolean = false,
    val uninstallBloatwareOnly: Boolean = false,
    val selectedUninstallPackages: Set<String> = emptySet(),
    val lastKilledCount: Int = 0,
    val lastFreedMb: Long = 0L,
    val lastRefreshTime: Long = 0L
)

class RamUtilityViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsManager(application)

    private val _uiState = MutableStateFlow(
        RamUtilityUiState(
            isDarkMode = prefs.isDarkMode,
            forceStopMode = prefs.forceStopMode,
            autoRefreshRam = prefs.autoRefreshRam,
            excludedPackages = prefs.getExcludedPackages(),
            lastKilledCount = prefs.lastKilledCount,
            lastFreedMb = prefs.lastFreedMb,
            lastRefreshTime = prefs.lastRefreshTime
        )
    )
    val uiState: StateFlow<RamUtilityUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _openAccessibilitySettingsEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val openAccessibilitySettingsEvent: SharedFlow<Unit> = _openAccessibilitySettingsEvent.asSharedFlow()

    init {
        refreshAllData()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.isDarkMode
        prefs.isDarkMode = next
        _uiState.update { it.copy(isDarkMode = next) }
    }

    fun setForceStopMode(mode: ForceStopMode) {
        prefs.forceStopMode = mode
        _uiState.update { it.copy(forceStopMode = mode) }
        val label = when (mode) {
            ForceStopMode.STANDARD -> "Standard Quick Kill enabled"
            ForceStopMode.ACCESSIBILITY -> "Deep Accessibility Force-Stop enabled"
            ForceStopMode.ROOT -> "Root Mode (su) enabled"
        }
        _messages.tryEmit(label)
    }

    fun setAutoRefreshRam(enabled: Boolean) {
        prefs.autoRefreshRam = enabled
        _uiState.update { it.copy(autoRefreshRam = enabled) }
    }

    fun refreshRamOnly() {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val ram = SystemHelper.getRamInfo(ctx)
            val usage = SystemHelper.hasUsageStatsPermission(ctx)
            val acc = SystemHelper.isAccessibilityServiceEnabled(ctx)
            _uiState.update {
                it.copy(
                    ramInfo = ram,
                    hasUsagePermission = usage,
                    isAccessibilityEnabled = acc
                )
            }
        }
    }

    fun refreshAllData() {
        val ctx = getApplication<Application>()
        _uiState.update { it.copy(isLoadingApps = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val excluded = prefs.getExcludedPackages()
            val ram = SystemHelper.getRamInfo(ctx)
            val usage = SystemHelper.hasUsageStatsPermission(ctx)
            val acc = SystemHelper.isAccessibilityServiceEnabled(ctx)
            val rooted = SystemHelper.isDeviceRooted()
            val apps = SystemHelper.loadAllInstalledApps(ctx, excluded)
            val validPkgSet = apps.mapTo(HashSet()) { it.packageName }

            _uiState.update { state ->
                state.copy(
                    ramInfo = ram,
                    hasUsagePermission = usage,
                    isAccessibilityEnabled = acc,
                    isDeviceRooted = rooted,
                    allApps = apps,
                    excludedPackages = excluded,
                    isLoadingApps = false,
                    selectedTaskPackages = state.selectedTaskPackages.intersect(validPkgSet),
                    selectedUninstallPackages = state.selectedUninstallPackages.intersect(validPkgSet)
                )
            }
        }
    }

    fun performOneClickRamRefresh() {
        if (_uiState.value.isRefreshingRam) return
        val ctx = getApplication<Application>()
        _uiState.update { it.copy(isRefreshingRam = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = SystemHelper.performOneClickRamRefresh(ctx)
            RamWidgetProvider.updateAllWidgets(ctx)
            val excluded = prefs.getExcludedPackages()
            val ram = SystemHelper.getRamInfo(ctx)
            val apps = SystemHelper.loadAllInstalledApps(ctx, excluded)
            _uiState.update {
                it.copy(
                    isRefreshingRam = false,
                    ramInfo = ram,
                    allApps = apps,
                    lastKilledCount = result.killedCount,
                    lastFreedMb = result.freedMb,
                    lastRefreshTime = prefs.lastRefreshTime
                )
            }
            _messages.tryEmit(
                "RAM Refreshed • ${result.killedCount} apps cleaned (~${result.freedMb} MB freed)"
            )
        }
    }

    fun updateTaskQuery(query: String) {
        _uiState.update { it.copy(taskQuery = query) }
    }

    fun toggleFilterProcesses(checked: Boolean) {
        _uiState.update { state ->
            val updated = state.taskFilter.copy(
                showProcesses = checked,
                showAllAppsAndProcesses = checked &&
                    state.taskFilter.showSystemApps &&
                    state.taskFilter.showAllApps
            )
            state.copy(taskFilter = updated)
        }
    }

    fun toggleFilterSystemApps(checked: Boolean) {
        _uiState.update { state ->
            val updated = state.taskFilter.copy(
                showSystemApps = checked,
                showAllAppsAndProcesses = state.taskFilter.showProcesses &&
                    checked &&
                    state.taskFilter.showAllApps
            )
            state.copy(taskFilter = updated)
        }
    }

    fun toggleFilterAllApps(checked: Boolean) {
        _uiState.update { state ->
            val updated = state.taskFilter.copy(
                showAllApps = checked,
                showAllAppsAndProcesses = state.taskFilter.showProcesses &&
                    state.taskFilter.showSystemApps &&
                    checked
            )
            state.copy(taskFilter = updated)
        }
    }

    fun toggleFilterAllAppsAndProcesses(checked: Boolean) {
        _uiState.update { state ->
            val updated = if (checked) {
                state.taskFilter.copy(
                    showProcesses = true,
                    showSystemApps = true,
                    showAllApps = true,
                    showAllAppsAndProcesses = true
                )
            } else {
                state.taskFilter.copy(
                    showProcesses = true,
                    showSystemApps = false,
                    showAllApps = true,
                    showAllAppsAndProcesses = false
                )
            }
            state.copy(taskFilter = updated)
        }
    }

    fun toggleBloatwareOnly() {
        _uiState.update {
            val next = !it.taskFilter.bloatwareOnly
            it.copy(
                taskFilter = it.taskFilter.copy(
                    bloatwareOnly = next,
                    excludedOnly = if (next) false else it.taskFilter.excludedOnly
                )
            )
        }
    }

    fun toggleExcludedOnly() {
        _uiState.update {
            val next = !it.taskFilter.excludedOnly
            it.copy(
                taskFilter = it.taskFilter.copy(
                    excludedOnly = next,
                    bloatwareOnly = if (next) false else it.taskFilter.bloatwareOnly
                )
            )
        }
    }

    fun toggleExcluded(packageName: String, appName: String) {
        val updatedSet = prefs.toggleExcluded(packageName)
        val nowExcluded = updatedSet.contains(packageName)
        _uiState.update { state ->
            state.copy(
                excludedPackages = updatedSet,
                allApps = state.allApps.map { app ->
                    if (app.packageName == packageName) app.copy(isExcluded = nowExcluded) else app
                }
            )
        }
        _messages.tryEmit(
            if (nowExcluded) "$appName protected from RAM Refresh"
            else "$appName removed from protection"
        )
    }

    fun clearAllExclusions() {
        prefs.clearAllExclusions()
        _uiState.update { state ->
            state.copy(
                excludedPackages = emptySet(),
                allApps = state.allApps.map { it.copy(isExcluded = false) }
            )
        }
        _messages.tryEmit("All exclusions cleared")
    }

    fun toggleTaskSelection(packageName: String) {
        _uiState.update { state ->
            val next = state.selectedTaskPackages.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            state.copy(selectedTaskPackages = next)
        }
    }

    fun selectAllVisibleTasks(visiblePackages: List<String>) {
        _uiState.update { state ->
            state.copy(selectedTaskPackages = state.selectedTaskPackages + visiblePackages)
        }
    }

    fun reverseVisibleTasks(visiblePackages: List<String>) {
        _uiState.update { state ->
            val next = state.selectedTaskPackages.toMutableSet()
            for (pkg in visiblePackages) {
                if (!next.add(pkg)) next.remove(pkg)
            }
            state.copy(selectedTaskPackages = next)
        }
    }

    fun clearTaskSelection() {
        _uiState.update { it.copy(selectedTaskPackages = emptySet()) }
    }

    fun forceCloseSelected(context: Context, visibleSelectedPackages: List<String>) {
        if (visibleSelectedPackages.isEmpty()) return
        val mode = _uiState.value.forceStopMode

        when (mode) {
            ForceStopMode.ROOT -> {
                viewModelScope.launch(Dispatchers.IO) {
                    var okCount = 0
                    visibleSelectedPackages.forEach { pkg ->
                        if (SystemHelper.runRootCommand("am force-stop $pkg")) okCount++
                    }
                    RamWidgetProvider.updateAllWidgets(context)
                    withContext(Dispatchers.Main) {
                        _messages.tryEmit("Root force-stopped $okCount/${visibleSelectedPackages.size} apps")
                        clearTaskSelection()
                        refreshAllData()
                    }
                }
            }

            ForceStopMode.ACCESSIBILITY -> {
                if (ForceStopAccessibilityService.instance == null) {
                    _messages.tryEmit("Enable 'RAM Utility' in Accessibility Settings first")
                    _openAccessibilitySettingsEvent.tryEmit(Unit)
                } else {
                    ForceStopAccessibilityService.startBatchForceStop(context, visibleSelectedPackages)
                    clearTaskSelection()
                }
            }

            ForceStopMode.STANDARD -> {
                viewModelScope.launch(Dispatchers.IO) {
                    visibleSelectedPackages.forEach { pkg ->
                        SystemHelper.killPackageStandard(context, pkg)
                    }
                    RamWidgetProvider.updateAllWidgets(context)
                    val ram = SystemHelper.getRamInfo(context)
                    _uiState.update { it.copy(ramInfo = ram) }
                    _messages.tryEmit("Killed background processes for ${visibleSelectedPackages.size} apps")
                    clearTaskSelection()
                    refreshAllData()
                }
            }
        }
    }

    fun updateUninstallQuery(query: String) {
        _uiState.update { it.copy(uninstallQuery = query) }
    }

    fun toggleUninstallShowSystem(checked: Boolean) {
        _uiState.update { it.copy(uninstallShowSystem = checked) }
    }

    fun toggleUninstallBloatwareOnly() {
        _uiState.update { it.copy(uninstallBloatwareOnly = !it.uninstallBloatwareOnly) }
    }

    fun toggleUninstallSelection(packageName: String) {
        _uiState.update { state ->
            val next = state.selectedUninstallPackages.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            state.copy(selectedUninstallPackages = next)
        }
    }

    fun selectAllVisibleUninstall(visiblePackages: List<String>) {
        _uiState.update { state ->
            state.copy(selectedUninstallPackages = state.selectedUninstallPackages + visiblePackages)
        }
    }

    fun reverseVisibleUninstall(visiblePackages: List<String>) {
        _uiState.update { state ->
            val next = state.selectedUninstallPackages.toMutableSet()
            for (pkg in visiblePackages) {
                if (!next.add(pkg)) next.remove(pkg)
            }
            state.copy(selectedUninstallPackages = next)
        }
    }

    fun clearUninstallSelection() {
        _uiState.update { it.copy(selectedUninstallPackages = emptySet()) }
    }

    fun uninstallSelectedWithRoot(packages: List<String>) {
        if (packages.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            var removed = 0
            packages.forEach { pkg ->
                if (SystemHelper.runRootCommand("pm uninstall $pkg") ||
                    SystemHelper.runRootCommand("pm uninstall --user 0 $pkg")
                ) {
                    removed++
                }
            }
            _messages.tryEmit("Root uninstalled $removed/${packages.size} apps")
            clearUninstallSelection()
            refreshAllData()
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }
}

fun filterTaskApps(
    allApps: List<AppItem>,
    filter: TaskFilterState,
    query: String
): List<AppItem> {
    val q = query.trim().lowercase()
    return allApps.filter { item ->
        val matchesCategory = when {
            filter.excludedOnly -> item.isExcluded
            filter.bloatwareOnly -> item.isLikelyBloatware
            filter.showAllAppsAndProcesses -> true
            else -> {
                var match = false
                if (filter.showAllApps && !item.isSystemApp) match = true
                if (filter.showSystemApps && item.isSystemApp) match = true
                if (filter.showProcesses && item.isRunningProcess) {
                    if (!filter.showSystemApps && !filter.showAllApps) match = true
                    else if (filter.showSystemApps || !item.isSystemApp) match = true
                }
                match
            }
        }
        if (!matchesCategory) return@filter false
        if (q.isEmpty()) true
        else item.appName.lowercase().contains(q) ||
            item.packageName.lowercase().contains(q) ||
            (item.processName?.lowercase()?.contains(q) == true)
    }
}

fun filterUninstallApps(
    allApps: List<AppItem>,
    showSystem: Boolean,
    bloatwareOnly: Boolean,
    query: String
): List<AppItem> {
    val q = query.trim().lowercase()
    return allApps.filter { item ->
        val matchesType = when {
            bloatwareOnly -> item.isLikelyBloatware
            showSystem -> true
            else -> !item.isSystemApp
        }
        if (!matchesType) return@filter false
        if (q.isEmpty()) true
        else item.appName.lowercase().contains(q) ||
            item.packageName.lowercase().contains(q)
    }.sortedWith(
        compareByDescending<AppItem> { it.apkSizeMb }
            .thenBy { it.appName.lowercase() }
    )
}
