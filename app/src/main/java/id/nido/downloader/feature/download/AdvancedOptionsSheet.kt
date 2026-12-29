package id.nido.downloader.feature.download

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.MediaFormatOption
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.ui.theme.NidoPillShape
import id.nido.downloader.ui.theme.NidoSheetShape
import id.nido.downloader.ui.theme.NidoSpacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedOptionsSheet(
    options: AdvancedOptions,
    availableFormats: List<MediaFormatOption>,
    hasLocalCookies: Boolean,
    isAudioPreset: Boolean,
    isClipActive: Boolean,
    onSelectFormat: (MediaFormatOption?) -> Unit,
    onOptionsChange: (AdvancedOptions) -> Unit,
    onImportCookies: (Uri) -> Unit,
    onDeleteCookies: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cookiesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCookies(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = NidoSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NidoSpacing.lg)
                .padding(bottom = NidoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(NidoSpacing.md)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Mode Lanjutan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Opsi teknis untuk kebutuhan khusus seperti resolusi manual, subtitle, dan cookies akunmu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (availableFormats.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Resolusi / format manual",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                ) {
                    FilterChip(
                        selected = options.selectedFormatId.isNullOrBlank(),
                        onClick = { onSelectFormat(null) },
                        label = { Text("Ikuti preset") },
                        shape = NidoPillShape
                    )
                    availableFormats.forEach { fmt ->
                        val sizeText = fmt.fileSizeBytes?.let { " (${Formatters.formatFileSize(it)})" }.orEmpty()
                        FilterChip(
                            selected = options.selectedFormatId == fmt.formatId,
                            onClick = { onSelectFormat(fmt) },
                            label = { Text("${fmt.label}$sizeText") },
                            shape = NidoPillShape
                        )
                    }
                }
            }

            if (!isAudioPreset) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Potong presisi (lebih lambat)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tepat sampai detik yang dipilih, tetapi proses pemotongan lebih lama di perangkat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = options.forceKeyframesAtCuts,
                        onCheckedChange = { onOptionsChange(options.copy(forceKeyframesAtCuts = it)) }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Sertakan subtitle", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Otomatis tempel subtitle ke dalam video bila tersedia",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = options.downloadSubtitles,
                        onCheckedChange = { onOptionsChange(options.copy(downloadSubtitles = it)) }
                    )
                }

                if (options.downloadSubtitles) {
                    OutlinedTextField(
                        value = options.subtitleLanguage,
                        onValueChange = { onOptionsChange(options.copy(subtitleLanguage = it)) },
                        label = { Text("Bahasa subtitle (mis. id,en)") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text("Mode unduhan multi-koneksi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (isClipActive) {
                                "Otomatis nonaktif saat memotong durasi video"
                            } else {
                                "Pakai aria2c untuk mempercepat file besar"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = options.useAria2c && !isClipActive,
                    enabled = !isClipActive,
                    onCheckedChange = { onOptionsChange(options.copy(useAria2c = it)) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cookie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Cookies lokal (opsional)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Untuk konten yang butuh login akunmu sendiri. Disimpan lokal di perangkat ini saja.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = options.useLocalCookies && hasLocalCookies,
                        enabled = hasLocalCookies,
                        onCheckedChange = { onOptionsChange(options.copy(useLocalCookies = it)) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                    OutlinedButton(
                        onClick = { cookiesPicker.launch(arrayOf("text/plain", "text/*", "*/*")) },
                        shape = NidoPillShape,
                        modifier = Modifier.height(NidoSpacing.touchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (hasLocalCookies) "Ganti cookies.txt" else "Impor cookies.txt")
                    }
                    if (hasLocalCookies) {
                        TextButton(
                            onClick = onDeleteCookies,
                            modifier = Modifier.height(NidoSpacing.touchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Hapus", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(NidoSpacing.xs))
            Button(
                onClick = onDismiss,
                shape = NidoPillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NidoSpacing.primaryButtonHeight)
            ) {
                Text("Terapkan", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
