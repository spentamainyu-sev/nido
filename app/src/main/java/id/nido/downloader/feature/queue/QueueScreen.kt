package id.nido.downloader.feature.queue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.model.QueueStatus
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.data.local.DownloadQueueEntity
import id.nido.downloader.ui.components.AdaptiveContainer
import id.nido.downloader.ui.components.EmptyStateCard
import id.nido.downloader.ui.components.StatusBadge
import id.nido.downloader.ui.theme.LocalNidoSemanticColors
import id.nido.downloader.ui.theme.NidoPillShape
import id.nido.downloader.ui.theme.NidoSpacing

@Composable
fun QueueScreen(
    items: List<DownloadQueueEntity>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onClearFinished: () -> Unit,
    onGoToDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    AdaptiveContainer(modifier = modifier.fillMaxSize()) {
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Rounded.Queue,
                    title = "Belum ada antrean",
                    message = "Belum ada antrean. Tempel link pertamamu, yuk.",
                    actionLabel = "Tambah link",
                    onAction = onGoToDownload
                )
            }
        } else {
            val hasFinished = items.any {
                it.status == QueueStatus.COMPLETED.name || it.status == QueueStatus.CANCELLED.name
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = NidoSpacing.lg,
                    end = NidoSpacing.lg,
                    top = NidoSpacing.sm,
                    bottom = NidoSpacing.xl
                ),
                verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = NidoSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Antrean (${items.size})",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hasFinished) {
                            TextButton(onClick = onClearFinished) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(" Bersihkan", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                items(
                    items = items,
                    key = { it.id },
                    contentType = { "queue_item" }
                ) { item ->
                    QueueItemCard(
                        item = item,
                        onPause = { onPause(item.id) },
                        onResume = { onResume(item.id) },
                        onCancel = { onCancel(item.id) },
                        onRetry = { onRetry(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueItemCard(
    item: DownloadQueueEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    val semantic = LocalNidoSemanticColors.current
    val status = runCatching { QueueStatus.valueOf(item.status) }.getOrDefault(QueueStatus.QUEUED)
    val platform = runCatching { Platform.valueOf(item.platform) }.getOrDefault(Platform.OTHER)
    val preset = runCatching { DownloadPreset.valueOf(item.preset) }.getOrDefault(DownloadPreset.BEST_VIDEO)
    val animatedProgress by animateFloatAsState(
        targetValue = (item.progressPercent / 100f).coerceIn(0f, 1f),
        label = "queue_progress"
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val clipRange = remember(item.advancedOptionsJson) {
                        id.nido.downloader.core.model.AdvancedOptions.decodeClipRange(item.advancedOptionsJson)
                    }
                    val queueMeta = buildList {
                        add(platform.displayName)
                        add(preset.title)
                        if (clipRange != null) {
                            add("Klip ${Formatters.formatClipRangeLabel(clipRange)}")
                        }
                    }
                    Text(
                        text = queueMeta.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val (badgeIcon, badgeBg, badgeFg) = when (status) {
                        QueueStatus.QUEUED -> Triple(
                            Icons.Rounded.Schedule,
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        QueueStatus.RUNNING -> Triple(
                            Icons.Rounded.Downloading,
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        QueueStatus.PAUSED -> Triple(
                            Icons.Rounded.PauseCircle,
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        QueueStatus.COMPLETED -> Triple(
                            Icons.Rounded.CheckCircle,
                            semantic.successContainer,
                            semantic.onSuccessContainer
                        )
                        QueueStatus.FAILED -> Triple(
                            Icons.Rounded.ErrorOutline,
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer
                        )
                        QueueStatus.CANCELLED -> Triple(
                            Icons.Rounded.Cancel,
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        label = status.label,
                        icon = badgeIcon,
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )
                }

                // 48dp touch-target action controls per DESIGN.md
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (status) {
                        QueueStatus.RUNNING -> {
                            IconButton(onClick = onPause, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Jeda")
                            }
                            IconButton(onClick = onCancel, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Batal")
                            }
                        }
                        QueueStatus.QUEUED -> {
                            IconButton(onClick = onPause, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Jeda")
                            }
                            IconButton(onClick = onCancel, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Batal")
                            }
                        }
                        QueueStatus.PAUSED -> {
                            IconButton(onClick = onResume, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Lanjut")
                            }
                            IconButton(onClick = onCancel, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Batal")
                            }
                        }
                        QueueStatus.FAILED, QueueStatus.CANCELLED -> {
                            IconButton(onClick = onRetry, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Ulang")
                            }
                        }
                        QueueStatus.COMPLETED -> Unit
                    }
                }
            }

            if (status == QueueStatus.RUNNING || status == QueueStatus.PAUSED) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(NidoPillShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    val details = buildList {
                        add("${item.progressPercent.toInt()}%")
                        if (item.speedText.isNotBlank() && status == QueueStatus.RUNNING) {
                            add(item.speedText)
                        }
                        val eta = Formatters.formatEta(item.etaSeconds)
                        if (eta.isNotBlank() && status == QueueStatus.RUNNING) {
                            add(eta)
                        }
                    }
                    Text(
                        text = details.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (status == QueueStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
