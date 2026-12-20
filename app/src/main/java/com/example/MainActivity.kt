package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.RamUtilityViewModel
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.UninstallScreen
import com.example.ui.theme.RamUtilityTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: RamUtilityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            RamUtilityTheme(darkTheme = uiState.isDarkMode) {
                RamUtilityApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamUtilityApp(viewModel: RamUtilityViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val uninstallQueue = remember { ArrayDeque<String>() }
    val queueLauncherHolder = remember { arrayOfNulls<() -> Unit>(1) }
    val sequentialUninstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        queueLauncherHolder[0]?.invoke()
    }
    queueLauncherHolder[0] = {
        val nextPkg = uninstallQueue.removeFirstOrNull()
        if (nextPkg == null) {
            viewModel.clearUninstallSelection()
            viewModel.refreshAllData()
            viewModel.emitMessage("Batch uninstall finished")
        } else {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$nextPkg")
            }
            sequentialUninstallLauncher.launch(intent)
        }
    }

    fun startUninstallQueue(packages: List<String>) {
        if (packages.isEmpty()) return
        uninstallQueue.clear()
        uninstallQueue.addAll(packages)
        queueLauncherHolder[0]?.invoke()
    }

    val openUsageSettings = {
        try {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        } catch (_: Exception) {
            viewModel.emitMessage("Could not open Usage Access settings")
        }
    }

    val openAccessibilitySettings = {
        try {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            viewModel.emitMessage("Could not open Accessibility settings")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.openAccessibilitySettingsEvent.collect {
            openAccessibilitySettings()
        }
    }

    // Periodic lightweight RAM readout refresh every 4 seconds
    LaunchedEffect(uiState.autoRefreshRam) {
        while (uiState.autoRefreshRam) {
            delay(4_000L)
            viewModel.refreshRamOnly()
        }
    }

    // Refresh permissions & apps when returning from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAllData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = uiState.activeTab != AppTab.TASKS) {
        viewModel.selectTab(AppTab.TASKS)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (uiState.activeTab) {
                                AppTab.TASKS -> "RAM Utility"
                                AppTab.UNINSTALL -> "Bulk Uninstall"
                                AppTab.TOOLS -> "Engine & Tools"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshAllData() },
                        modifier = Modifier.testTag("rescan_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan apps and RAM",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleDarkMode() },
                        modifier = Modifier.testTag("toggle_theme_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isDarkMode) Icons.Rounded.LightMode
                            else Icons.Rounded.DarkMode,
                            contentDescription = if (uiState.isDarkMode) "Switch to light mode"
                            else "Switch to dark mode",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = uiState.activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                        icon = {
                            val icon = when (tab) {
                                AppTab.TASKS -> if (selected) Icons.Rounded.Memory else Icons.Outlined.Memory
                                AppTab.UNINSTALL -> if (selected) Icons.Rounded.DeleteSweep else Icons.Outlined.DeleteSweep
                                AppTab.TOOLS -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
                            }
                            Icon(imageVector = icon, contentDescription = tab.label)
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = uiState.activeTab,
                label = "tab_crossfade"
            ) { tab ->
                when (tab) {
                    AppTab.TASKS -> TasksScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onGrantUsageClick = openUsageSettings
                    )

                    AppTab.UNINSTALL -> UninstallScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onStartUninstallQueue = { startUninstallQueue(it) }
                    )

                    AppTab.TOOLS -> ToolsScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenUsageSettings = openUsageSettings,
                        onOpenAccessibilitySettings = openAccessibilitySettings
                    )
                }
            }
        }
    }
}
