package id.nido.downloader.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import id.nido.downloader.NidoApplication
import id.nido.downloader.core.model.QueueStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observing = false

    private val queueManager: DownloadQueueManager
        get() = (application as NidoApplication).container.queueManager

    override fun onCreate() {
        super.onCreate()
        DownloadNotifications.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat(
            DownloadNotifications.buildProgressNotification(this, emptyList(), 0)
        )
        startObservingIfNeeded()

        val taskId = intent?.getStringExtra(EXTRA_TASK_ID)
        serviceScope.launch(Dispatchers.IO) {
            when (intent?.action) {
                ACTION_START_QUEUE -> queueManager.triggerProcessing()
                ACTION_PAUSE -> if (taskId != null) queueManager.pause(taskId)
                ACTION_RESUME -> if (taskId != null) queueManager.resume(taskId)
                ACTION_CANCEL -> if (taskId != null) queueManager.cancel(taskId)
                ACTION_RETRY -> if (taskId != null) queueManager.retry(taskId)
                else -> queueManager.triggerProcessing()
            }
        }

        return START_STICKY
    }

    private fun startObservingIfNeeded() {
        if (observing) return
        observing = true
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        serviceScope.launch {
            queueManager.queueItems.collectLatest { items ->
                val running = items.filter { it.status == QueueStatus.RUNNING.name }
                val queuedCount = items.count { it.status == QueueStatus.QUEUED.name }
                if (running.isNotEmpty() || queuedCount > 0) {
                    notificationManager.notify(
                        DownloadNotifications.FOREGROUND_NOTIFICATION_ID,
                        DownloadNotifications.buildProgressNotification(this@DownloadForegroundService, running, queuedCount)
                    )
                } else if (!queueManager.hasActiveWork()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }

        serviceScope.launch {
            queueManager.events.collect { event ->
                when (event) {
                    is QueueEvent.Completed -> DownloadNotifications.showCompletedNotification(
                        context = this@DownloadForegroundService,
                        title = event.title,
                        displayPath = event.displayPath,
                        outputUri = event.outputUri,
                        mimeType = event.mimeType
                    )
                    is QueueEvent.Failed -> DownloadNotifications.showFailedNotification(
                        context = this@DownloadForegroundService,
                        title = event.title,
                        errorTitle = event.errorTitle
                    )
                    QueueEvent.Idle -> Unit
                }
            }
        }
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                DownloadNotifications.FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(DownloadNotifications.FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_QUEUE = "id.nido.downloader.action.START_QUEUE"
        const val ACTION_PAUSE = "id.nido.downloader.action.PAUSE"
        const val ACTION_RESUME = "id.nido.downloader.action.RESUME"
        const val ACTION_CANCEL = "id.nido.downloader.action.CANCEL"
        const val ACTION_RETRY = "id.nido.downloader.action.RETRY"
        const val EXTRA_TASK_ID = "extra_task_id"

        fun buildActionIntent(context: Context, action: String, taskId: String? = null): Intent {
            return Intent(context, DownloadForegroundService::class.java).apply {
                this.action = action
                if (taskId != null) putExtra(EXTRA_TASK_ID, taskId)
            }
        }

        fun startQueue(context: Context) {
            val intent = buildActionIntent(context, ACTION_START_QUEUE)
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendAction(context: Context, action: String, taskId: String) {
            val intent = buildActionIntent(context, action, taskId)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
