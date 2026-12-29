package id.nido.downloader.ui.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Queue
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.nido.downloader.feature.download.DownloadOneShotEvent
import id.nido.downloader.feature.download.DownloadScreen
import id.nido.downloader.feature.download.DownloadViewModel
import id.nido.downloader.feature.history.HistoryScreen
import id.nido.downloader.feature.history.HistoryViewModel
import id.nido.downloader.feature.queue.QueueScreen
import id.nido.downloader.feature.queue.QueueViewModel
import id.nido.downloader.feature.settings.SettingsScreen
import id.nido.downloader.feature.settings.SettingsViewModel
import id.nido.downloader.service.DownloadForegroundService
import id.nido.downloader.service.DownloadQueueManager
import id.nido.downloader.service.QueueEvent

enum class NidoTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DOWNLOAD("download", "Unduh", Icons.Rounded.Download, Icons.Outlined.Download),
    QUEUE("queue", "Antrean", Icons.Rounded.Queue, Icons.Outlined.Queue),
    HISTORY("history", "Riwayat", Icons.Rounded.History, Icons.Outlined.History)
}

const val SETTINGS_ROUTE = "settings"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NidoApp(
    downloadViewModel: DownloadViewModel,
    queueViewModel: QueueViewModel,
    historyViewModel: HistoryViewModel,
    settingsViewModel: SettingsViewModel,
    queueManager: DownloadQueueManager,
    requestedTabRoute: String?,
    onRequestedTabHandled: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChromeBars = currentRoute != SETTINGS_ROUTE

    val pendingCount by queueManager.pendingCount.collectAsStateWithLifecycle(initialValue = 0)
    val downloadState by downloadViewModel.uiState.collectAsStateWithLifecycle()
    val queueItems by queueViewModel.items.collectAsStateWithLifecycle()
    val historyItems by historyViewModel.items.collectAsStateWithLifecycle()
    val searchQuery by historyViewModel.searchQuery.collectAsStateWithLifecycle()
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()
    val logs by settingsViewModel.logs.collectAsStateWithLifecycle()
    val isUpdatingEngine by settingsViewModel.isUpdatingEngine.collectAsStateWithLifecycle()

    LaunchedEffect(requestedTabRoute) {
        if (!requestedTabRoute.isNullOrBlank()) {
            navController.navigate(requestedTabRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onRequestedTabHandled()
        }
    }

    LaunchedEffect(Unit) {
        downloadViewModel.events.collect { event ->
            when (event) {
                is DownloadOneShotEvent.Enqueued -> {
                    if (event.startService) {
                        DownloadForegroundService.startQueue(context)
                    }
                    snackbarHostState.showSnackbar(event.message)
                }
                is DownloadOneShotEvent.Message -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        queueManager.events.collect { event ->
            when (event) {
                is QueueEvent.Completed -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val res = snackbarHostState.showSnackbar(
                        message = "Tersimpan di ${event.displayPath}",
                        actionLabel = "Buka",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        openMediaUri(context, event.outputUri, event.mimeType)
                    }
                }
                is QueueEvent.Failed -> {
                    snackbarHostState.showSnackbar("${event.errorTitle}: ${event.title}")
                }
                QueueEvent.Idle -> Unit
            }
        }
    }

    LaunchedEffect(Unit) {
        historyViewModel.messages.collect { msg ->
            if (msg.contains("antrean", ignoreCase = true)) {
                DownloadForegroundService.startQueue(context)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showChromeBars) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Nido",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Nice Downloader",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                navController.navigate(SETTINGS_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Pengaturan"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showChromeBars) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    NidoTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                if (tab == NidoTab.QUEUE && pendingCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(if (pendingCount > 99) "99+" else "$pendingCount")
                                            }
                                        }
                                    ) {
                                        Icon(iconVector, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(iconVector, contentDescription = tab.label)
                                }
                            },
                            label = {
                                Text(tab.label, style = MaterialTheme.typography.labelMedium)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NidoTab.DOWNLOAD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NidoTab.DOWNLOAD.route) {
                DownloadScreen(
                    state = downloadState,
                    onUrlInputChanged = downloadViewModel::onUrlInputChanged,
                    onClearUrl = downloadViewModel::clearUrlInput,
                    onPasteClick = downloadViewModel::pasteFromClipboard,
                    onFetchPreview = { downloadViewModel.fetchPreview() },
                    onUseClipboardLink = downloadViewModel::useClipboardLink,
                    onDismissClipboardBanner = downloadViewModel::dismissClipboardBanner,
                    onSelectPreset = downloadViewModel::selectPreset,
                    onToggleClipEnabled = downloadViewModel::toggleClipEnabled,
                    onClipSliderChanged = downloadViewModel::onClipSliderChanged,
                    onClipStartInputChanged = downloadViewModel::onClipStartInputChanged,
                    onClipEndInputChanged = downloadViewModel::onClipEndInputChanged,
                    onResetClipRange = downloadViewModel::resetClipRange,
                    onOpenAdvancedSheet = downloadViewModel::openAdvancedSheet,
                    onCloseAdvancedSheet = downloadViewModel::closeAdvancedSheet,
                    onUpdateAdvancedOptions = downloadViewModel::updateAdvancedOptions,
                    onSelectManualFormat = downloadViewModel::selectManualFormat,
                    onImportCookies = downloadViewModel::importCookiesFile,
                    onDeleteCookies = downloadViewModel::deleteCookiesFile,
                    onStartDownload = downloadViewModel::startDownload,
                    onOpenSettings = { navController.navigate(SETTINGS_ROUTE) }
                )
            }

            composable(NidoTab.QUEUE.route) {
                QueueScreen(
                    items = queueItems,
                    onPause = { id ->
                        queueViewModel.pause(id)
                        DownloadForegroundService.sendAction(context, DownloadForegroundService.ACTION_PAUSE, id)
                    },
                    onResume = { id ->
                        queueViewModel.resume(id)
                        DownloadForegroundService.startQueue(context)
                    },
                    onCancel = { id ->
                        queueViewModel.cancel(id)
                        DownloadForegroundService.sendAction(context, DownloadForegroundService.ACTION_CANCEL, id)
                    },
                    onRetry = { id ->
                        queueViewModel.retry(id)
                        DownloadForegroundService.startQueue(context)
                    },
                    onClearFinished = queueViewModel::clearFinished,
                    onGoToDownload = {
                        navController.navigate(NidoTab.DOWNLOAD.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(NidoTab.HISTORY.route) {
                HistoryScreen(
                    items = historyItems,
                    searchQuery = searchQuery,
                    onSearchQueryChanged = historyViewModel::onSearchQueryChanged,
                    onOpenFile = { item ->
                        val uri = item.outputUri ?: return@HistoryScreen
                        openMediaUri(context, uri, item.mimeType ?: "*/*")
                    },
                    onShareFile = { item ->
                        val uri = item.outputUri ?: return@HistoryScreen
                        shareMediaUri(context, uri, item.mimeType ?: "*/*", item.title)
                    },
                    onRedownload = historyViewModel::redownload,
                    onDeleteItem = historyViewModel::deleteHistoryItem
                )
            }

            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    preferences = preferences,
                    logs = logs,
                    isUpdatingEngine = isUpdatingEngine,
                    onBack = { navController.popBackStack() },
                    onSelectDefaultPreset = settingsViewModel::setDefaultPreset,
                    onSelectMaxConcurrent = settingsViewModel::setMaxConcurrentDownloads,
                    onSelectOutputFolder = settingsViewModel::setCustomOutputFolder,
                    onTogglePlatformSubfolders = settingsViewModel::setUsePlatformSubfolders,
                    onToggleDynamicColor = settingsViewModel::setUseDynamicColor,
                    onSelectThemePreference = settingsViewModel::setThemePreference,
                    onUpdateEngine = settingsViewModel::updateEngine,
                    onClearLogs = settingsViewModel::clearLogs
                )
            }
        }
    }
}

private fun openMediaUri(context: Context, uriString: String, mimeType: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uriString), mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Buka dengan"))
    }.onFailure {
        Toast.makeText(context, "File tidak bisa dibuka atau sudah dipindah.", Toast.LENGTH_SHORT).show()
    }
}

private fun shareMediaUri(context: Context, uriString: String, mimeType: String, title: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan file"))
    }.onFailure {
        Toast.makeText(context, "File tidak bisa dibagikan.", Toast.LENGTH_SHORT).show()
    }
}
