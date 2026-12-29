package id.nido.downloader.feature.history

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.nido.downloader.core.model.HistoryStatus
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.data.local.DownloadHistoryEntity
import id.nido.downloader.ui.components.AdaptiveContainer
import id.nido.downloader.ui.components.EmptyStateCard
import id.nido.downloader.ui.components.StatusBadge
import id.nido.downloader.ui.theme.LocalNidoSemanticColors
import id.nido.downloader.ui.theme.NidoSpacing

@Composable
fun HistoryScreen(
    items: List<DownloadHistoryEntity>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onOpenFile: (DownloadHistoryEntity) -> Unit,
    onShareFile: (DownloadHistoryEntity) -> Unit,
    onRedownload: (DownloadHistoryEntity) -> Unit,
    onDeleteItem: (DownloadHistoryEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<DownloadHistoryEntity?>(null) }
    var deletePhysicalFile by remember { mutableStateOf(false) }

    AdaptiveContainer(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NidoSpacing.lg, vertical = NidoSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
            ) {
                Text(
                    text = "Riwayat",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("Cari judul, platform, atau link…") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = if (searchQuery.isBlank()) "Riwayat masih kosong" else "Tidak ditemukan",
                        message = if (searchQuery.isBlank()) {
                            "Unduhan yang selesai atau gagal akan tercatat rapi di sini."
                        } else {
                            "Tidak ada riwayat yang cocok dengan \"$searchQuery\"."
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = NidoSpacing.lg,
                        end = NidoSpacing.lg,
                        top = NidoSpacing.xs,
                        bottom = NidoSpacing.xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                ) {
                    items(
                        items = items,
                        key = { it.id },
                        contentType = { "history_item" }
                    ) { item ->
                        HistoryItemCard(
                            item = item,
                            onOpen = { onOpenFile(item) },
                            onShare = { onShareFile(item) },
                            onRedownload = { onRedownload(item) },
                            onDeleteRequest = {
                                deletePhysicalFile = false
                                pendingDelete = item
                            }
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        val canDeleteFile = !item.outputUri.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus dari riwayat?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (canDeleteFile) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = deletePhysicalFile,
                                onCheckedChange = { deletePhysicalFile = it }
                            )
                            Text(
                                text = "Hapus juga file dari perangkat",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(item, canDeleteFile && deletePhysicalFile)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun HistoryItemCard(
    item: DownloadHistoryEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRedownload: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val semantic = LocalNidoSemanticColors.current
    val status = runCatching { HistoryStatus.valueOf(item.status) }.getOrDefault(HistoryStatus.COMPLETED)
    val platform = runCatching { Platform.valueOf(item.platform) }.getOrDefault(Platform.OTHER)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val clipRange = remember(item.advancedOptionsJson) {
                    id.nido.downloader.core.model.AdvancedOptions.decodeClipRange(item.advancedOptionsJson)
                }
                val meta = buildList {
                    add(platform.displayName)
                    add(Formatters.formatShortDate(item.createdAtEpochMs))
                    if (clipRange != null) {
                        add("Klip ${Formatters.formatClipRangeLabel(clipRange)}")
                    }
                    item.fileSizeBytes?.takeIf { it > 0L }?.let {
                        add(Formatters.formatFileSize(it))
                    }
                }
                Text(
                    text = meta.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))
                if (status == HistoryStatus.COMPLETED) {
                    StatusBadge(
                        label = status.label,
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = semantic.successContainer,
                        contentColor = semantic.onSuccessContainer
                    )
                } else {
                    StatusBadge(
                        label = status.label,
                        icon = Icons.Rounded.ErrorOutline,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(NidoSpacing.touchTarget)
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi")
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (status == HistoryStatus.COMPLETED && !item.outputUri.isNullOrBlank()) {
                        DropdownMenuItem(
                            text = { Text("Buka") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpen()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bagikan") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Unduh ulang") },
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRedownload()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteRequest()
                        }
                    )
                }
            }
        }
    }
}
