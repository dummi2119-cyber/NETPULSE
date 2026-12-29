package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.PortScanScreen
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.NetPulseViewModel
import kotlinx.coroutines.launch

private data class NavItem(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(AppDestination.SCAN, "Scan", Icons.Rounded.Security, Icons.Outlined.Security),
    NavItem(AppDestination.NETWORK, "Network", Icons.Rounded.Radar, Icons.Outlined.Radar),
    NavItem(AppDestination.WATCH, "Watch", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    NavItem(AppDestination.TOOLS, "Tools", Icons.Rounded.Build, Icons.Outlined.Build),
    NavItem(AppDestination.HISTORY, "History", Icons.Rounded.History, Icons.Outlined.History)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetPulseApp(viewModel: NetPulseViewModel) {
    val currentDest by viewModel.currentDestination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val toolsState by viewModel.toolsState.collectAsStateWithLifecycle()
    val history by viewModel.scanHistory.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlistHosts.collectAsStateWithLifecycle()
    val customProfiles by viewModel.customProfiles.collectAsStateWithLifecycle()
    val isCheckingWatchlist by viewModel.isCheckingWatchlist.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearch.collectAsStateWithLifecycle()
    val selectedReport by viewModel.selectedHistoryReport.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMsg: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "NetPulse logo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { viewModel.toggleProMode() },
                            shape = RoundedCornerShape(50),
                            color = if (settings.proMode) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (settings.proMode) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("mode_toggle_chip")
                        ) {
                            Text(
                                text = if (settings.proMode) "PRO" else "SIMPLE",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (settings.proMode) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openSettings() },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDest == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDest == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.destination.name.lowercase()}")
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (currentDest) {
                        AppDestination.SCAN -> PortScanScreen(
                            state = scanState,
                            networkInfo = networkState.networkInfo,
                            proMode = settings.proMode,
                            customProfiles = customProfiles,
                            onTargetChanged = viewModel::onTargetChanged,
                            onProfileSelected = viewModel::onProfileSelected,
                            onCustomPortsChanged = viewModel::onCustomPortsChanged,
                            onApplyCustomProfile = viewModel::applyCustomProfile,
                            onStartScan = viewModel::startPortScan,
                            onStopScan = viewModel::stopPortScan,
                            onToggleShowFiltered = viewModel::toggleShowFiltered,
                            onNavigateToNetwork = { viewModel.navigateTo(AppDestination.NETWORK) },
                            onAddToWatchlist = { target, openPorts ->
                                viewModel.addWatchlistHost(label = target, target = target, baselinePorts = openPorts)
                                showMsg("Added $target to Watchlist")
                            }
                        )
                        AppDestination.NETWORK -> NetworkScreen(
                            state = networkState,
                            onRefreshInfo = viewModel::refreshNetworkInfo,
                            onStartDiscovery = viewModel::startSubnetDiscovery,
                            onStopDiscovery = viewModel::stopSubnetDiscovery,
                            onScanHostPorts = viewModel::startScanFromHost,
                            onAddToWatchlist = { host ->
                                viewModel.addWatchlistHost(
                                    label = host.hostname,
                                    target = host.ip,
                                    baselinePorts = host.openPorts
                                )
                                showMsg("Added ${host.hostname} to Watchlist")
                            }
                        )
                        AppDestination.WATCH -> WatchlistScreen(
                            hosts = watchlist,
                            customProfiles = customProfiles,
                            isChecking = isCheckingWatchlist,
                            onCheckAll = { viewModel.checkAllWatchlistHosts(showMsg) },
                            onAddHost = { label, target, mac ->
                                viewModel.addWatchlistHost(label, target, mac)
                                showMsg("Added $label to Watchlist")
                            },
                            onDeleteHost = viewModel::deleteWatchlistHost,
                            onScanHost = viewModel::startScanFromHost,
                            onWakeHost = { mac -> viewModel.wakeHost(mac, showMsg) },
                            onAddProfile = { name, spec -> viewModel.addCustomProfile(name, spec, showMsg) },
                            onDeleteProfile = viewModel::deleteCustomProfile,
                            onApplyProfile = viewModel::applyCustomProfile
                        )
                        AppDestination.TOOLS -> ToolsScreen(
                            state = toolsState,
                            onSelectTab = viewModel::selectToolTab,
                            onDnsQueryChanged = viewModel::onDnsQueryChanged,
                            onDnsTypeSelected = viewModel::onDnsTypeSelected,
                            onRunDns = viewModel::runDnsLookup,
                            onHttpUrlChanged = viewModel::onHttpUrlChanged,
                            onRunHttpAudit = viewModel::runHttpAudit,
                            onPingTargetChanged = viewModel::onPingTargetChanged,
                            onPingPortChanged = viewModel::onPingPortChanged,
                            onRunPing = viewModel::runTcpPing,
                            onStopPing = viewModel::stopTcpPing,
                            onSubnetInputChanged = viewModel::onSubnetInputChanged,
                            onIntelQueryChanged = viewModel::onIntelQueryChanged,
                            onRunIntelLookup = viewModel::runIntelLookup,
                            onLookupMyIp = viewModel::lookupMyPublicIpIntel
                        )
                        AppDestination.HISTORY -> HistoryScreen(
                            scans = history,
                            searchQuery = historySearch,
                            selectedReport = selectedReport,
                            onSearchChanged = viewModel::onHistorySearchChanged,
                            onSelectReport = viewModel::selectHistoryReport,
                            onDeleteReport = viewModel::deleteHistoryReport,
                            onClearAll = viewModel::clearAllHistory,
                            onRescanTarget = viewModel::startScanFromHost,
                            onShowMessage = showMsg
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            settings = settings,
            onUpdateSettings = viewModel::updateSettings,
            onDismiss = viewModel::closeSettings
        )
    }
}
