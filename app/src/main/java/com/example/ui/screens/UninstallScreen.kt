package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.ForceStopMode
import com.example.data.SystemHelper
import com.example.ui.RamUtilityUiState
import com.example.ui.RamUtilityViewModel
import com.example.ui.components.AppRowCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FilterCheckboxItem
import com.example.ui.components.SelectionActionBar
import com.example.ui.filterUninstallApps
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale

@Composable
fun UninstallScreen(
    uiState: RamUtilityUiState,
    viewModel: RamUtilityViewModel,
    onStartUninstallQueue: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val telemetry = LocalTelemetryColors.current
    var showAdbDialog by remember { mutableStateOf(false) }

    val visibleApps = remember(
        uiState.allApps,
        uiState.uninstallShowSystem,
        uiState.uninstallBloatwareOnly,
        uiState.uninstallQuery
    ) {
        filterUninstallApps(
            uiState.allApps,
            uiState.uninstallShowSystem,
            uiState.uninstallBloatwareOnly,
            uiState.uninstallQuery
        )
    }
    val visiblePackages = remember(visibleApps) { visibleApps.map { it.packageName } }
    val selectedApps = remember(visibleApps, uiState.selectedUninstallPackages) {
        visibleApps.filter { it.packageName in uiState.selectedUninstallPackages }
    }
    val selectedPackages = remember(selectedApps) { selectedApps.map { it.packageName } }
    val selectedTotalMb = remember(selectedApps) { selectedApps.sumOf { it.apkSizeMb.toDouble() } }
    val hasSystemSelected = remember(selectedApps) { selectedApps.any { it.isSystemApp } }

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
            item(key = "uninstall_summary") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "BULK UNINSTALLER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${visibleApps.size} apps • sorted by size",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (selectedApps.isEmpty()) "Select multiple apps to remove in sequence"
                                else String.format(
                                    Locale.US,
                                    "Selected: %d apps (~%.1f MB APK)",
                                    selectedApps.size,
                                    selectedTotalMb
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedApps.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                                else telemetry.critical
                            )
                        }
                    }
                }
            }

            item(key = "uninstall_search") {
                OutlinedTextField(
                    value = uiState.uninstallQuery,
                    onValueChange = { viewModel.updateUninstallQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uninstall_search_input"),
                    placeholder = {
                        Text(
                            text = "Search apps to uninstall...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.uninstallQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.updateUninstallQuery("") },
                                modifier = Modifier.testTag("uninstall_search_clear")
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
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

            item(key = "uninstall_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterCheckboxItem(
                        label = "System Apps",
                        checked = uiState.uninstallShowSystem,
                        onCheckedChange = { viewModel.toggleUninstallShowSystem(it) },
                        testTag = "checkbox_uninstall_system",
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = uiState.uninstallBloatwareOnly,
                        onClick = { viewModel.toggleUninstallBloatwareOnly() },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("chip_uninstall_bloatware"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Bloatware",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = telemetry.criticalContainer,
                            selectedLabelColor = telemetry.critical,
                            selectedLeadingIconColor = telemetry.critical
                        )
                    )
                }
            }

            item(key = "uninstall_selection_bar") {
                SelectionActionBar(
                    selectedCount = selectedPackages.size,
                    primaryLabel = "Uninstall",
                    isDestructive = true,
                    onSelectAll = { viewModel.selectAllVisibleUninstall(visiblePackages) },
                    onReverseSelect = { viewModel.reverseVisibleUninstall(visiblePackages) },
                    onClearSelect = { viewModel.clearUninstallSelection() },
                    onPrimaryAction = {
                        if (uiState.forceStopMode == ForceStopMode.ROOT) {
                            viewModel.uninstallSelectedWithRoot(selectedPackages)
                        } else {
                            onStartUninstallQueue(selectedPackages)
                        }
                    },
                    primaryTestTag = "bulk_uninstall_button"
                )
            }

            if (hasSystemSelected && uiState.forceStopMode != ForceStopMode.ROOT) {
                item(key = "adb_helper_banner") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = telemetry.warningContainer,
                        border = BorderStroke(1.dp, telemetry.warning.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = telemetry.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "System apps need Root or ADB to remove on Galaxy S8.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { showAdbDialog = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_adb_script_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("ADB", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (uiState.isLoadingApps && visibleApps.isEmpty()) {
                item(key = "uninstall_loading") {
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
                item(key = "uninstall_empty") {
                    EmptyStatePanel(
                        title = "No apps found",
                        subtitle = "Adjust your search or toggle System Apps to see more packages."
                    )
                }
            } else {
                items(
                    items = visibleApps,
                    key = { it.packageName }
                ) { item ->
                    AppRowCard(
                        item = item,
                        isSelected = item.packageName in uiState.selectedUninstallPackages,
                        showExcludeButton = false,
                        showApkSize = true,
                        onToggleSelect = { viewModel.toggleUninstallSelection(item.packageName) },
                        onOpenInfo = { SystemHelper.openAppInfo(context, item.packageName) }
                    )
                }
            }

            item(key = "uninstall_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAdbDialog) {
        val script = SystemHelper.buildAdbDebloatScript(selectedPackages)
        AlertDialog(
            onDismissRequest = { showAdbDialog = false },
            title = {
                Text(
                    text = "ADB Debloat Commands",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Run these from a PC with USB debugging enabled to remove selected bloatware without root (safe per-user removal):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = script,
                            modifier = Modifier
                                .padding(10.dp)
                                .horizontalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(script))
                        viewModel.emitMessage("Copied ${selectedPackages.size} ADB commands")
                        showAdbDialog = false
                    },
                    modifier = Modifier.testTag("copy_adb_commands_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Script")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdbDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
