package id.nido.downloader

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nido.downloader.feature.download.DownloadViewModel
import id.nido.downloader.feature.history.HistoryViewModel
import id.nido.downloader.feature.queue.QueueViewModel
import id.nido.downloader.feature.settings.SettingsViewModel
import id.nido.downloader.ui.navigation.NidoApp
import id.nido.downloader.ui.navigation.NidoTab
import id.nido.downloader.ui.theme.NidoTheme

class MainActivity : ComponentActivity() {

    private lateinit var downloadViewModel: DownloadViewModel
    private lateinit var queueViewModel: QueueViewModel
    private lateinit var historyViewModel: HistoryViewModel
    private lateinit var settingsViewModel: SettingsViewModel

    private var requestedTabRoute by mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> /* Non-blocking: downloads still work even if notification permission denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as NidoApplication).container

        downloadViewModel = ViewModelProvider(this, simpleFactory {
            DownloadViewModel(
                mediaEngine = container.mediaEngine,
                queueManager = container.queueManager,
                preferencesRepository = container.preferencesRepository,
                cookiesStore = container.cookiesStore
            )
        })[DownloadViewModel::class.java]

        queueViewModel = ViewModelProvider(this, simpleFactory {
            QueueViewModel(container.queueManager)
        })[QueueViewModel::class.java]

        historyViewModel = ViewModelProvider(this, simpleFactory {
            HistoryViewModel(
                historyDao = container.database.historyDao(),
                queueManager = container.queueManager,
                outputPublisher = container.outputPublisher
            )
        })[HistoryViewModel::class.java]

        settingsViewModel = ViewModelProvider(this, simpleFactory {
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                mediaEngine = container.mediaEngine,
                logStore = container.logStore
            )
        })[SettingsViewModel::class.java]

        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            val prefs by settingsViewModel.preferences.collectAsStateWithLifecycle()
            NidoTheme(
                themePreference = prefs.themePreference,
                useDynamicColor = prefs.useDynamicColor
            ) {
                NidoApp(
                    downloadViewModel = downloadViewModel,
                    queueViewModel = queueViewModel,
                    historyViewModel = historyViewModel,
                    settingsViewModel = settingsViewModel,
                    queueManager = container.queueManager,
                    requestedTabRoute = requestedTabRoute,
                    onRequestedTabHandled = { requestedTabRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        checkClipboard()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val openTab = intent.getStringExtra(EXTRA_OPEN_TAB)
        if (openTab == "queue") {
            requestedTabRoute = NidoTab.QUEUE.route
            return
        }
        if (openTab == "history") {
            requestedTabRoute = NidoTab.HISTORY.route
            return
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?.take(id.nido.downloader.core.util.UrlValidator.MAX_RAW_INPUT_CHARS)
            if (!sharedText.isNullOrBlank()) {
                requestedTabRoute = NidoTab.DOWNLOAD.route
                // Never auto-fetch untrusted external ACTION_SEND URLs without user confirmation.
                downloadViewModel.applyExternalUrl(sharedText, autoFetch = false)
            }
        }
    }

    private fun checkClipboard() {
        runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(this)
                ?.toString()
            if (!clipText.isNullOrBlank()) {
                downloadViewModel.onClipboardTextChecked(clipText)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun <T : ViewModel> simpleFactory(creator: () -> T): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}
