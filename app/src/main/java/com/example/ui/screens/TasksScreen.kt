package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ForceStopMode
import com.example.data.SystemHelper
import com.example.ui.RamUtilityUiState
import com.example.ui.RamUtilityViewModel
import com.example.ui.components.AppRowCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FilterCheckboxItem
import com.example.ui.components.RamGaugeCard
import com.example.ui.components.SelectionActionBar
import com.example.ui.filterTaskApps
import com.example.ui.theme.LocalTelemetryColors

@Composable
fun TasksScreen(
    uiState: RamUtilityUiState,
    viewModel: RamUtilityViewModel,
    onGrantUsageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val telemetry = LocalTelemetryColors.current

    val visibleApps = remember(uiState.allApps, uiState.taskFilter, uiState.taskQuery) {
        filterTaskApps(uiState.allApps, uiState.taskFilter, uiState.taskQuery)
    }
    val visiblePackages = remember(visibleApps) { visibleApps.map { it.packageName } }
    val selectedVisiblePackages = remember(visiblePackages, uiState.selectedTaskPackages) {
        visiblePackages.filter { it in uiState.selectedTaskPackages }
    }

    val modeBadgeLabel = when (uiState.forceStopMode) {
        ForceStopMode.STANDARD -> "QUICK KILL"
        ForceStopMode.ACCESSIBILITY -> "DEEP STOP"
        ForceStopMode.ROOT -> "ROOT SU"
    }

    val bloatCount = remember(uiState.allApps) { uiState.allApps.count { it.isLikelyBloatware } }
    val activeCount = remember(visibleApps) { visibleApps.count { it.isRunningProcess } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "ram_gauge") {
                RamGaugeCard(
                    ramInfo = uiState.ramInfo,
                    isRefreshing = uiState.isRefreshingRam,
                    lastKilledCount = uiState.lastKilledCount,
                    lastFreedMb = uiState.lastFreedMb,
                    hasUsagePermission = uiState.hasUsagePermission,
                    modeBadgeLabel = modeBadgeLabel,
                    onRefreshRamClick = { viewModel.performOneClickRamRefresh() },
                    onGrantUsageClick = onGrantUsageClick
                )
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = uiState.taskQuery,
                    onValueChange = { viewModel.updateTaskQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasks_search_input"),
                    placeholder = {
                        Text(
                            text = "Search apps, processes, bixby, knox...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.taskQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.updateTaskQuery("") },
                                modifier = Modifier.testTag("tasks_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                )
            }

            item(key = "filter_checkboxes") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterCheckboxItem(
                            label = "Processes",
                            checked = uiState.taskFilter.showProcesses,
                            onCheckedChange = { viewModel.toggleFilterProcesses(it) },
                            testTag = "checkbox_processes",
                            modifier = Modifier.weight(1f)
                        )
                        FilterCheckboxItem(
                            label = "System Apps",
                            checked = uiState.taskFilter.showSystemApps,
                            onCheckedChange = { viewModel.toggleFilterSystemApps(it) },
                            testTag = "checkbox_system_apps",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterCheckboxItem(
                            label = "All Apps",
                            checked = uiState.taskFilter.showAllApps,
                            onCheckedChange = { viewModel.toggleFilterAllApps(it) },
                            testTag = "checkbox_all_apps",
                            modifier = Modifier.weight(1f)
                        )
                        FilterCheckboxItem(
                            label = "All Apps & Proc.",
                            checked = uiState.taskFilter.showAllAppsAndProcesses,
                            onCheckedChange = { viewModel.toggleFilterAllAppsAndProcesses(it) },
                            testTag = "checkbox_all_apps_and_processes",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Quick Filter Pills for Galaxy S8 Bloatware & Exclusions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = uiState.taskFilter.bloatwareOnly,
                            onClick = { viewModel.toggleBloatwareOnly() },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("chip_bloatware_filter"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Bloatware ($bloatCount)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = telemetry.criticalContainer,
                                selectedLabelColor = telemetry.critical,
                                selectedLeadingIconColor = telemetry.critical
                            )
                        )
                        FilterChip(
                            selected = uiState.taskFilter.excludedOnly,
                            onClick = { viewModel.toggleExcludedOnly() },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("chip_excluded_filter"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Protected (${uiState.excludedPackages.size})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = telemetry.healthyContainer,
                                selectedLabelColor = telemetry.healthy,
                                selectedLeadingIconColor = telemetry.healthy
                            )
                        )
                    }
                }
            }

            item(key = "selection_bar") {
                SelectionActionBar(
                    selectedCount = selectedVisiblePackages.size,
                    primaryLabel = "Force Close",
                    isDestructive = false,
                    onSelectAll = { viewModel.selectAllVisibleTasks(visiblePackages) },
                    onReverseSelect = { viewModel.reverseVisibleTasks(visiblePackages) },
                    onClearSelect = { viewModel.clearTaskSelection() },
                    onPrimaryAction = {
                        viewModel.forceCloseSelected(context, selectedVisiblePackages)
                    },
                    primaryTestTag = "force_close_selected_button"
                )
            }

            item(key = "status_summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${visibleApps.size} shown • $activeCount active",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap lock to protect",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "accessibility_warning") {
                AnimatedVisibility(
                    visible = uiState.forceStopMode == ForceStopMode.ACCESSIBILITY &&
                        !uiState.isAccessibilityEnabled
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = telemetry.warningContainer,
                        border = BorderStroke(1.dp, telemetry.warning.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = telemetry.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Accessibility service is off. Force Close will open Settings so you can enable it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (uiState.isLoadingApps && visibleApps.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (visibleApps.isEmpty()) {
                item(key = "empty") {
                    EmptyStatePanel(
                        title = "No matching apps or processes",
                        subtitle = "Enable more filter checkboxes or clear your search query."
                    )
                }
            } else {
                items(
                    items = visibleApps,
                    key = { it.packageName }
                ) { item ->
                    AppRowCard(
                        item = item,
                        isSelected = item.packageName in uiState.selectedTaskPackages,
                        showExcludeButton = true,
                        showApkSize = false,
                        onToggleSelect = { viewModel.toggleTaskSelection(item.packageName) },
                        onToggleExclude = {
                            viewModel.toggleExcluded(item.packageName, item.appName)
                        },
                        onOpenInfo = { SystemHelper.openAppInfo(context, item.packageName) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
