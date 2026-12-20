package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ForceStopMode
import com.example.ui.RamUtilityUiState
import com.example.ui.RamUtilityViewModel
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTelemetryColors
import com.example.widget.CompactRamWidgetProvider
import com.example.widget.RamWidgetProvider

@Composable
fun ToolsScreen(
    uiState: RamUtilityUiState,
    viewModel: RamUtilityViewModel,
    onOpenUsageSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val telemetry = LocalTelemetryColors.current

    fun pinWidget(providerClass: Class<*>, label: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, providerClass)
            if (mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(component, null, null)
            } else {
                viewModel.emitMessage("Long-press homescreen → Widgets → add $label")
            }
        } else {
            viewModel.emitMessage("Long-press homescreen → Widgets → add $label")
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: Force-Stop Engine Mode
            item(key = "engine_mode") {
                SectionCard(
                    title = "FORCE-STOP ENGINE",
                    icon = Icons.Rounded.Bolt
                ) {
                    ModeOptionRow(
                        title = "Standard Quick Kill",
                        subtitle = "Instant killBackgroundProcesses(). Zero setup, great for quick boosts.",
                        selected = uiState.forceStopMode == ForceStopMode.STANDARD,
                        onClick = { viewModel.setForceStopMode(ForceStopMode.STANDARD) },
                        testTag = "mode_standard"
                    )
                    ModeOptionRow(
                        title = "Deep Accessibility Force-Stop",
                        subtitle = "Auto-taps Force Stop → OK in App Info. Best for stubborn Samsung bloatware without root.",
                        selected = uiState.forceStopMode == ForceStopMode.ACCESSIBILITY,
                        badgeText = if (uiState.isAccessibilityEnabled) "ACTIVE" else "SETUP",
                        badgeHealthy = uiState.isAccessibilityEnabled,
                        onClick = { viewModel.setForceStopMode(ForceStopMode.ACCESSIBILITY) },
                        testTag = "mode_accessibility"
                    )
                    ModeOptionRow(
                        title = "Root Mode (su)",
                        subtitle = "Runs silent am force-stop & pm uninstall. Requires rooted device.",
                        selected = uiState.forceStopMode == ForceStopMode.ROOT,
                        badgeText = if (uiState.isDeviceRooted) "ROOTED" else "NO SU",
                        badgeHealthy = uiState.isDeviceRooted,
                        onClick = { viewModel.setForceStopMode(ForceStopMode.ROOT) },
                        testTag = "mode_root"
                    )
                }
            }

            // Section 2: Permissions & Service Setup
            item(key = "permissions_card") {
                SectionCard(
                    title = "PERMISSIONS & ACCESS",
                    icon = Icons.Rounded.Security
                ) {
                    PermissionRow(
                        title = "Usage Data Access",
                        subtitle = "Detects recently active background apps & RAM culprits",
                        granted = uiState.hasUsagePermission,
                        actionLabel = "Grant",
                        onClick = onOpenUsageSettings,
                        testTag = "setup_usage_permission"
                    )
                    PermissionRow(
                        title = "Accessibility Service",
                        subtitle = "Enables hands-free batch Force Stop on non-root S8",
                        granted = uiState.isAccessibilityEnabled,
                        actionLabel = "Enable",
                        onClick = onOpenAccessibilitySettings,
                        testTag = "setup_accessibility_service"
                    )
                }
            }

            // Section 3: Homescreen Widgets
            item(key = "widgets_card") {
                SectionCard(
                    title = "HOMESCREEN WIDGETS",
                    icon = Icons.Rounded.AddToHomeScreen
                ) {
                    Text(
                        text = "Add quick-access widgets to monitor free RAM and run 1-tap cleanup without opening the app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                pinWidget(RamWidgetProvider::class.java, "RAM Monitor & Refresh")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pin_bar_widget_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Pin Bar (4×1)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                pinWidget(CompactRamWidgetProvider::class.java, "1-Tap RAM Boost")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pin_compact_widget_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Pin Mini (2×1)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Section 4: Exclusion Whitelist Summary
            item(key = "exclusions_card") {
                SectionCard(
                    title = "PROTECTED EXCLUSIONS",
                    icon = Icons.Rounded.Lock
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${uiState.excludedPackages.size} apps protected",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Protected apps are never closed by 1-Click RAM Refresh or widgets.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (uiState.excludedPackages.isNotEmpty()) {
                            TextButton(
                                onClick = { viewModel.clearAllExclusions() },
                                modifier = Modifier.testTag("clear_all_exclusions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = telemetry.critical
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Clear",
                                    color = telemetry.critical
                                )
                            }
                        }
                    }
                }
            }

            // Section 5: Galaxy S8 4GB RAM Telemetry & Tips
            item(key = "s8_tips_card") {
                SectionCard(
                    title = "GALAXY S8 (4GB RAM) NOTES",
                    icon = Icons.Rounded.PhoneAndroid
                ) {
                    TipItem(
                        icon = Icons.Rounded.Memory,
                        text = "Android intentionally keeps ~1.8–2.2 GB occupied for Linux page cache and One UI core services. Low-memory threshold on this device: ${uiState.ramInfo.thresholdMb} MB."
                    )
                    TipItem(
                        icon = Icons.Rounded.AccessibilityNew,
                        text = "For stubborn apps that restart immediately, switch Force-Stop Engine to Deep Accessibility mode so Android's system Force Stop button is triggered."
                    )
                    TipItem(
                        icon = Icons.Rounded.Terminal,
                        text = "To disable unremovable Samsung bloatware (Bixby, Facebook stubs) without root, filter by Bloatware in the Uninstall tab and tap ADB to copy per-user uninstall commands."
                    )
                }
            }

            item(key = "tools_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun ModeOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    badgeText: String? = null,
    badgeHealthy: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val telemetry = LocalTelemetryColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (badgeText != null) {
                        StatusPill(
                            text = badgeText,
                            containerColor = if (badgeHealthy) telemetry.healthyContainer else telemetry.warningContainer,
                            contentColor = if (badgeHealthy) telemetry.healthy else telemetry.warning
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    val telemetry = LocalTelemetryColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (granted) telemetry.healthy else telemetry.warning,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .height(48.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text(
                text = if (granted) "Open" else actionLabel,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun TipItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
