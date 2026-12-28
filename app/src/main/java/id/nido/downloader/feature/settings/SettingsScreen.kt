package id.nido.downloader.feature.settings

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import id.nido.downloader.BuildConfig
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.data.prefs.UserPreferences
import id.nido.downloader.ui.components.AdaptiveContainer
import id.nido.downloader.ui.theme.NidoPillShape
import id.nido.downloader.ui.theme.NidoSpacing
import id.nido.downloader.ui.theme.NidoThemePreference

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    logs: String,
    isUpdatingEngine: Boolean,
    onBack: () -> Unit,
    onSelectDefaultPreset: (DownloadPreset) -> Unit,
    onSelectMaxConcurrent: (Int) -> Unit,
    onSelectOutputFolder: (String?, String?) -> Unit,
    onTogglePlatformSubfolders: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectThemePreference: (NidoThemePreference) -> Unit,
    onUpdateEngine: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showLogsDialog by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val displayName = DocumentFile.fromTreeUri(context, uri)?.name ?: "Folder pilihan"
            onSelectOutputFolder(uri.toString(), displayName)
        }
    }

    AdaptiveContainer(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NidoSpacing.lg)
                .padding(bottom = NidoSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(NidoSpacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = NidoSpacing.xs)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(NidoSpacing.touchTarget)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Unduhan & Penyimpanan
            SettingsSectionCard(title = "Unduhan & Penyimpanan") {
                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.xs)) {
                    Text("Preset bawaan", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        DownloadPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = preferences.defaultPreset == preset,
                                onClick = { onSelectDefaultPreset(preset) },
                                label = { Text(preset.title) },
                                shape = NidoPillShape
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.xs)) {
                    Text("Unduhan bersamaan", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Bawaan berurutan (1). Bisa ditambah hingga 3 jika koneksi cepat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                        listOf(1, 2, 3).forEach { count ->
                            FilterChip(
                                selected = preferences.maxConcurrentDownloads == count,
                                onClick = { onSelectMaxConcurrent(count) },
                                label = { Text(if (count == 1) "1 (Berurutan)" else "$count") },
                                shape = NidoPillShape
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Folder penyimpanan", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = preferences.customOutputDisplayName ?: "Download/Nido (bawaan)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                        OutlinedButton(
                            onClick = { folderPicker.launch(null) },
                            shape = NidoPillShape,
                            modifier = Modifier.height(NidoSpacing.touchTarget)
                        ) {
                            Text("Pilih folder")
                        }
                        if (!preferences.customOutputTreeUri.isNullOrBlank()) {
                            TextButton(
                                onClick = { onSelectOutputFolder(null, null) },
                                modifier = Modifier.height(NidoSpacing.touchTarget)
                            ) {
                                Text("Pakai bawaan")
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Subfolder per platform", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Pisahkan file ke folder YouTube, TikTok, Instagram, dll.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.usePlatformSubfolders,
                        onCheckedChange = onTogglePlatformSubfolders
                    )
                }
            }

            // Tampilan
            SettingsSectionCard(title = "Tampilan") {
                Column(verticalArrangement = Arrangement.spacedBy(NidoSpacing.xs)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Tema", style = MaterialTheme.typography.titleSmall)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)) {
                        val options = listOf(
                            NidoThemePreference.SYSTEM to "Ikuti sistem",
                            NidoThemePreference.LIGHT to "Terang",
                            NidoThemePreference.DARK to "Gelap"
                        )
                        options.forEach { (pref, label) ->
                            FilterChip(
                                selected = preferences.themePreference == pref,
                                onClick = { onSelectThemePreference(pref) },
                                label = { Text(label) },
                                shape = NidoPillShape
                            )
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Warna Dinamis (Material You)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Sesuaikan warna Nido dengan wallpaper perangkatmu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.useDynamicColor,
                            onCheckedChange = onToggleDynamicColor
                        )
                    }
                }
            }

            // Engine & Diagnostik (FR-09 & FR-10)
            SettingsSectionCard(title = "Engine & Diagnostik") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Versi engine yt-dlp", style = MaterialTheme.typography.titleSmall)
                        val updatedInfo = if (preferences.lastEngineUpdateEpochMs > 0L) {
                            " • Diperbarui ${Formatters.formatDate(preferences.lastEngineUpdateEpochMs)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "${preferences.engineVersion}$updatedInfo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onUpdateEngine,
                    enabled = !isUpdatingEngine,
                    shape = NidoPillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(NidoSpacing.touchTarget)
                ) {
                    if (isUpdatingEngine) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Memperbarui engine…")
                    } else {
                        Text("Perbarui engine")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Log teknis", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Membantu mengecek detail saat terjadi error",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = { showLogsDialog = true }) {
                        Text("Lihat")
                    }
                }
            }

            // Tentang Nido
            SettingsSectionCard(title = "Tentang Nido") {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(NidoSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Nido — Nice Downloader v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Gratis, open-source (GPL-3.0), tanpa iklan, tanpa tracker, dan memproses unduhan langsung di perangkatmu memakai yt-dlp, FFmpeg, dan aria2c.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Catatan: Nido hanya alat bantu unduh. Pengguna bertanggung jawab penuh atas hak cipta dan izin konten yang diunduh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showLogsDialog) {
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            title = { Text("Log Teknis") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = logs.ifBlank { "Belum ada catatan log." },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sanitized = id.nido.downloader.core.logging.SecretRedactor.redact(logs)
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                            as? android.content.ClipboardManager
                        if (cm != null) {
                            val clip = android.content.ClipData.newPlainText("Nido Log Teknis", sanitized)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                clip.description.extras = android.os.PersistableBundle().apply {
                                    putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
                                }
                            }
                            cm.setPrimaryClip(clip)
                        } else {
                            clipboard.setText(AnnotatedString(sanitized))
                        }
                        showLogsDialog = false
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salin")
                }
            },
            dismissButton = {
                Row {
                    if (logs.isNotBlank()) {
                        TextButton(onClick = onClearLogs) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus")
                        }
                    }
                    TextButton(onClick = { showLogsDialog = false }) {
                        Text("Tutup")
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(NidoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
