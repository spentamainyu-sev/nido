package id.nido.downloader.feature.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.nido.downloader.core.model.ClipRange
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.ui.theme.NidoSpacing
import kotlin.math.roundToLong

@Composable
fun ClipRangeCard(
    isEnabled: Boolean,
    totalDurationSeconds: Long,
    startInput: String,
    endInput: String,
    startSeconds: Long,
    endSeconds: Long,
    activeClipRange: ClipRange?,
    estimatedFullSizeBytes: Long?,
    inputError: String?,
    onToggleEnabled: (Boolean) -> Unit,
    onSliderChange: (Long, Long) -> Unit,
    onStartInputChange: (String) -> Unit,
    onEndInputChange: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hasKnownDuration = totalDurationSeconds >= 2L
    val clipDuration = activeClipRange?.durationSeconds
        ?: (endSeconds - startSeconds).takeIf { it > 0L }
    val estimatedClipSize = if (activeClipRange != null) {
        Formatters.estimateClippedSizeBytes(estimatedFullSizeBytes, totalDurationSeconds, activeClipRange)
    } else {
        null
    }

    val subtitleText = when {
        !isEnabled -> "Unduh sebagian waktu saja"
        activeClipRange != null ->
            "${Formatters.formatClipRangeLabel(activeClipRange)} • Durasi ${Formatters.formatDuration(activeClipRange.durationSeconds)}"
        inputError != null -> "Periksa waktu yang dimasukkan"
        hasKnownDuration -> "Geser atau isi waktu mulai & selesai"
        else -> "Isi format MM:SS (mis. 05:00)"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = NidoSpacing.md, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NidoSpacing.touchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = if (activeClipRange != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Potong durasi",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeClipRange != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleEnabled(enabled)
                    }
                )
            }

            AnimatedVisibility(
                visible = isEnabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                    if (hasKnownDuration) {
                        val safeMax = totalDurationSeconds.toFloat()
                        val safeStart = startSeconds.coerceIn(0L, totalDurationSeconds - 1L).toFloat()
                        val safeEnd = endSeconds.coerceIn(safeStart.toLong() + 1L, totalDurationSeconds).toFloat()

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            RangeSlider(
                                value = safeStart..safeEnd,
                                valueRange = 0f..safeMax,
                                onValueChange = { range ->
                                    val rawStart = range.start.roundToLong().coerceIn(0L, totalDurationSeconds - 1L)
                                    val rawEnd = range.endInclusive.roundToLong().coerceIn(rawStart + 1L, totalDurationSeconds)
                                    onSliderChange(rawStart, rawEnd)
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = Formatters.formatClipTimestamp(0L, totalDurationSeconds >= 3600L),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatClipTimestamp(totalDurationSeconds, totalDurationSeconds >= 3600L),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Masukkan waktu mulai dan selesai (mis. 05:00 dan 10:00).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        OutlinedTextField(
                            value = startInput,
                            onValueChange = onStartInputChange,
                            label = { Text("Mulai") },
                            placeholder = { Text("05:00") },
                            singleLine = true,
                            isError = inputError != null,
                            shape = MaterialTheme.shapes.medium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endInput,
                            onValueChange = onEndInputChange,
                            label = { Text("Selesai") },
                            placeholder = { Text("10:00") },
                            singleLine = true,
                            isError = inputError != null,
                            shape = MaterialTheme.shapes.medium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (inputError != null) {
                        Text(
                            text = inputError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val summaryParts = buildList {
                            if (clipDuration != null && clipDuration > 0L) {
                                add("Durasi klip: ${Formatters.formatDuration(clipDuration)}")
                            }
                            if (estimatedClipSize != null) {
                                add("~${Formatters.formatFileSize(estimatedClipSize)}")
                            }
                        }
                        Text(
                            text = summaryParts.joinToString(" • ").ifBlank {
                                "Format: MM:SS atau JJ:MM:DD"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onReset,
                            modifier = Modifier.heightIn(min = NidoSpacing.touchTarget)
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
