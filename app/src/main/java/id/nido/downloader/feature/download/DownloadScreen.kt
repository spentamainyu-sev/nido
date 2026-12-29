package id.nido.downloader.feature.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.nido.downloader.core.model.ClipRange
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.ErrorAction
import id.nido.downloader.core.model.MediaPreview
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.ui.components.AdaptiveContainer
import id.nido.downloader.ui.components.ErrorBannerCard
import id.nido.downloader.ui.theme.NidoPillShape
import id.nido.downloader.ui.theme.NidoSpacing

@Composable
fun DownloadScreen(
    state: DownloadUiState,
    onUrlInputChanged: (String) -> Unit,
    onClearUrl: () -> Unit,
    onPasteClick: (String?) -> Unit,
    onFetchPreview: () -> Unit,
    onUseClipboardLink: () -> Unit,
    onDismissClipboardBanner: () -> Unit,
    onSelectPreset: (DownloadPreset) -> Unit,
    onToggleClipEnabled: (Boolean) -> Unit,
    onClipSliderChanged: (Long, Long) -> Unit,
    onClipStartInputChanged: (String) -> Unit,
    onClipEndInputChanged: (String) -> Unit,
    onResetClipRange: () -> Unit,
    onOpenAdvancedSheet: () -> Unit,
    onCloseAdvancedSheet: () -> Unit,
    onUpdateAdvancedOptions: (id.nido.downloader.core.model.AdvancedOptions) -> Unit,
    onSelectManualFormat: (id.nido.downloader.core.model.MediaFormatOption?) -> Unit,
    onImportCookies: (android.net.Uri) -> Unit,
    onDeleteCookies: () -> Unit,
    onStartDownload: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxSize()) {
        AdaptiveContainer(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NidoSpacing.lg)
                    .padding(top = NidoSpacing.sm, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(NidoSpacing.md)
            ) {
                Text(
                    text = "Mau download apa hari ini?",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Big URL Paste Field (min 56dp height, 16dp radius)
                OutlinedTextField(
                    value = state.urlInput,
                    onValueChange = onUrlInputChanged,
                    placeholder = {
                        Text(
                            text = "Tempel link YouTube, TikTok, IG…",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (state.urlInput.isBlank()) {
                            TextButton(
                                onClick = {
                                    onPasteClick(clipboard.getText()?.text)
                                },
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tempel")
                            }
                        } else {
                            IconButton(onClick = onClearUrl) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus link"
                                )
                            }
                        }
                    },
                    isError = state.inputError != null,
                    supportingText = state.inputError?.let { msg -> { Text(msg) } },
                    maxLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onFetchPreview() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NidoSpacing.primaryButtonHeight)
                )

                // Clipboard detection banner
                AnimatedVisibility(
                    visible = state.clipboardUrlCandidate != null && state.urlInput.isBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ClipboardBanner(
                        hostLabel = state.clipboardHostLabel.orEmpty(),
                        onUse = onUseClipboardLink,
                        onDismiss = onDismissClipboardBanner
                    )
                }

                // Multi-URL batch indicator
                if (state.isBatchMode) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(NidoSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NidoSpacing.md)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "${state.detectedBatchUrls.size} link siap diantrekan",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Semuanya akan diunduh rapi memakai preset pilihanmu di bawah.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Preview loading button if single URL typed manually without preview yet
                if (!state.isBatchMode && state.detectedBatchUrls.size == 1 && state.preview == null && !state.isLoadingPreview && state.error == null) {
                    TextButton(
                        onClick = onFetchPreview,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Lihat pratinjau media", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Loading skeleton card
                if (state.isLoadingPreview) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(NidoSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NidoSpacing.md)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Mengambil info media…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Friendly error banner (FR-10)
                state.error?.let { err ->
                    ErrorBannerCard(
                        title = err.title,
                        message = err.message,
                        primaryActionLabel = err.suggestedAction.label.takeIf { it.isNotBlank() },
                        onPrimaryAction = when (err.suggestedAction) {
                            ErrorAction.RETRY -> onFetchPreview
                            ErrorAction.UPDATE_ENGINE -> onOpenSettings
                            ErrorAction.OPEN_ADVANCED -> onOpenAdvancedSheet
                            ErrorAction.NONE -> null
                        },
                        secondaryActionLabel = err.secondaryAction.label.takeIf { it.isNotBlank() },
                        onSecondaryAction = when (err.secondaryAction) {
                            ErrorAction.RETRY -> onFetchPreview
                            ErrorAction.UPDATE_ENGINE -> onOpenSettings
                            ErrorAction.OPEN_ADVANCED -> onOpenAdvancedSheet
                            ErrorAction.NONE -> null
                        }
                    )
                }

                // Rich media preview card
                state.preview?.let { preview ->
                    MediaPreviewCard(
                        preview = preview,
                        selectedPreset = state.selectedPreset,
                        activeClipRange = state.activeClipRange
                    )
                }

                // Optional clip duration selector (hidden in batch mode)
                if (!state.isBatchMode && state.detectedBatchUrls.size == 1) {
                    ClipRangeCard(
                        isEnabled = state.isClipEnabled,
                        totalDurationSeconds = state.preview?.durationSeconds ?: 0L,
                        startInput = state.clipStartInput,
                        endInput = state.clipEndInput,
                        startSeconds = state.clipStartSeconds,
                        endSeconds = state.clipEndSeconds,
                        activeClipRange = state.activeClipRange,
                        estimatedFullSizeBytes = state.preview?.estimatedSizeByPreset?.get(state.selectedPreset),
                        inputError = state.clipInputError,
                        onToggleEnabled = onToggleClipEnabled,
                        onSliderChange = onClipSliderChanged,
                        onStartInputChange = onClipStartInputChanged,
                        onEndInputChange = onClipEndInputChanged,
                        onReset = onResetClipRange
                    )
                }

                // Preset 2-column grid
                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                    Text(
                        text = "Pilih format unduhan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val presets = DownloadPreset.entries
                    Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                        for (rowIndex in presets.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                            ) {
                                val firstEstimatedSize = state.preview?.let { preview ->
                                    Formatters.estimateClippedSizeBytes(
                                        fullSizeBytes = preview.estimatedSizeByPreset[presets[rowIndex]],
                                        totalDurationSeconds = preview.durationSeconds,
                                        clipRange = state.activeClipRange
                                    )
                                }
                                PresetCard(
                                    preset = presets[rowIndex],
                                    selected = state.selectedPreset == presets[rowIndex],
                                    estimatedSize = firstEstimatedSize,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectPreset(presets[rowIndex])
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (rowIndex + 1 < presets.size) {
                                    val second = presets[rowIndex + 1]
                                    val secondEstimatedSize = state.preview?.let { preview ->
                                        Formatters.estimateClippedSizeBytes(
                                            fullSizeBytes = preview.estimatedSizeByPreset[second],
                                            totalDurationSeconds = preview.durationSeconds,
                                            clipRange = state.activeClipRange
                                        )
                                    }
                                    PresetCard(
                                        preset = second,
                                        selected = state.selectedPreset == second,
                                        estimatedSize = secondEstimatedSize,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectPreset(second)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Subtle "Lanjutan" trigger per DESIGN.md
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = onOpenAdvancedSheet,
                            modifier = Modifier.heightIn(min = NidoSpacing.touchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    state.advancedOptions.useLocalCookies -> "Lanjutan • Cookies aktif"
                                    state.hasAdvancedOverrides -> "Lanjutan • Aktif"
                                    else -> "Lanjutan"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.hasAdvancedOverrides) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        // Single sticky primary CTA in thumb zone
        AdaptiveContainer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = NidoSpacing.lg, vertical = NidoSpacing.md)
        ) {
            Button(
                onClick = onStartDownload,
                enabled = !state.isEnqueueing &&
                    state.detectedBatchUrls.isNotEmpty() &&
                    !(state.isClipEnabled && !state.isBatchMode && state.clipInputError != null),
                shape = NidoPillShape,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NidoSpacing.primaryButtonHeight)
            ) {
                if (state.isEnqueueing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = state.activeCtaLabel,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }

    if (state.showAdvancedSheet) {
        AdvancedOptionsSheet(
            options = state.advancedOptions,
            availableFormats = state.preview?.availableFormats.orEmpty(),
            hasLocalCookies = state.hasLocalCookies,
            isAudioPreset = state.selectedPreset.isAudioOnly,
            isClipActive = state.activeClipRange != null,
            onSelectFormat = onSelectManualFormat,
            onOptionsChange = onUpdateAdvancedOptions,
            onImportCookies = onImportCookies,
            onDeleteCookies = onDeleteCookies,
            onDismiss = onCloseAdvancedSheet
        )
    }
}

@Composable
private fun ClipboardBanner(
    hostLabel: String,
    onUse: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = NidoSpacing.md, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ada link di clipboard kamu",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = hostLabel,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onUse) {
                Text(
                    text = "Pakai link ini",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MediaPreviewCard(
    preview: MediaPreview,
    selectedPreset: DownloadPreset,
    activeClipRange: ClipRange?
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (!preview.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = preview.thumbnailUrl,
                        contentDescription = preview.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (preview.durationSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        val badgeText = if (activeClipRange != null) {
                            Formatters.formatClipRangeLabel(activeClipRange)
                        } else {
                            Formatters.formatDuration(preview.durationSeconds)
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = preview.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeLabel = Formatters.estimateClippedSizeBytes(
                    fullSizeBytes = preview.estimatedSizeByPreset[selectedPreset],
                    totalDurationSeconds = preview.durationSeconds,
                    clipRange = activeClipRange
                )?.let {
                    Formatters.formatFileSize(it)
                }
                val metaParts = buildList {
                    add(preview.platform.displayName)
                    if (preview.uploader.isNotBlank() && preview.uploader != preview.platform.displayName) {
                        add(preview.uploader)
                    }
                    if (!sizeLabel.isNullOrBlank()) add(sizeLabel)
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: DownloadPreset,
    selected: Boolean,
    estimatedSize: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (preset) {
        DownloadPreset.BEST_VIDEO -> Icons.Rounded.HighQuality
        DownloadPreset.DATA_SAVER -> Icons.Rounded.DataSaverOn
        DownloadPreset.AUDIO_MP3 -> Icons.Rounded.GraphicEq
        DownloadPreset.NO_WATERMARK -> Icons.Rounded.AutoAwesome
    }

    Surface(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = NidoPillShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }

                when {
                    selected -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Terpilih",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    preset.badgeText != null -> Surface(
                        shape = NidoPillShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = preset.badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (estimatedSize != null) {
                        "${preset.subtitle} • ~${Formatters.formatFileSize(estimatedSize)}"
                    } else {
                        preset.subtitle
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
