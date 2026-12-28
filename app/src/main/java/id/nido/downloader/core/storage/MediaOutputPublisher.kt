package id.nido.downloader.core.storage

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import id.nido.downloader.core.model.Platform
import id.nido.downloader.data.prefs.UserPreferences
import java.io.File
import java.nio.file.Files

data class PublishedMedia(
    val uriString: String,
    val displayPath: String,
    val mimeType: String,
    val fileSizeBytes: Long
)

interface MediaOutputPublisher {
    fun publish(
        stagingFile: File,
        platform: Platform,
        prefs: UserPreferences,
        stagingRootDir: File? = null
    ): Result<PublishedMedia>
    fun deleteOutput(uriString: String): Boolean
}

class AndroidMediaOutputPublisher(
    private val context: Context
) : MediaOutputPublisher {

    override fun publish(
        stagingFile: File,
        platform: Platform,
        prefs: UserPreferences,
        stagingRootDir: File?
    ): Result<PublishedMedia> = runCatching {
        require(!Files.isSymbolicLink(stagingFile.toPath())) {
            "File hasil unduhan tidak valid (symlink ditolak)."
        }
        require(stagingFile.exists() && stagingFile.isFile) { "File hasil unduhan tidak ditemukan" }

        if (stagingRootDir != null) {
            val rootCanonical = stagingRootDir.canonicalPath + File.separator
            val fileCanonical = stagingFile.canonicalPath
            require(fileCanonical.startsWith(rootCanonical)) {
                "File hasil unduhan berada di luar direktori staging."
            }
        }

        val extension = FilenameSanitizer.sanitizeExtension(stagingFile.extension)
            ?: error("Format file hasil unduhan tidak diizinkan (.${stagingFile.extension.take(12)}).")
        val baseName = FilenameSanitizer.sanitize(stagingFile.nameWithoutExtension)
        val targetName = "$baseName.$extension"
        val mimeType = FilenameSanitizer.resolveMimeType(targetName)
        val fileSize = stagingFile.length()

        val customTreeUri = prefs.customOutputTreeUri
        if (!customTreeUri.isNullOrBlank()) {
            publishToSafTree(
                stagingFile = stagingFile,
                treeUri = Uri.parse(customTreeUri),
                treeDisplayName = prefs.customOutputDisplayName ?: "Folder pilihan",
                targetName = targetName,
                mimeType = mimeType,
                platform = platform,
                usePlatformSubfolders = prefs.usePlatformSubfolders,
                fileSize = fileSize
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishToMediaStore(
                stagingFile = stagingFile,
                targetName = targetName,
                mimeType = mimeType,
                platform = platform,
                usePlatformSubfolders = prefs.usePlatformSubfolders,
                fileSize = fileSize
            )
        } else {
            publishToLegacyDownloads(
                stagingFile = stagingFile,
                targetName = targetName,
                mimeType = mimeType,
                platform = platform,
                usePlatformSubfolders = prefs.usePlatformSubfolders,
                fileSize = fileSize
            )
        }
    }

    override fun deleteOutput(uriString: String): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme != "content") return false
            val deletedRows = context.contentResolver.delete(uri, null, null)
            if (deletedRows > 0) true
            else DocumentFile.fromSingleUri(context, uri)?.delete() ?: false
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun publishToMediaStore(
        stagingFile: File,
        targetName: String,
        mimeType: String,
        platform: Platform,
        usePlatformSubfolders: Boolean,
        fileSize: Long
    ): PublishedMedia {
        val relativeFolder = FilenameSanitizer.buildRelativeFolder(platform, usePlatformSubfolders)
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$relativeFolder"
        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, targetName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Gagal membuat file di MediaStore Downloads")

        try {
            resolver.openOutputStream(itemUri)?.use { out ->
                stagingFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: error("Gagal menulis file hasil unduhan")

            val publishValues = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(itemUri, publishValues, null, null)
        } catch (t: Throwable) {
            resolver.delete(itemUri, null, null)
            throw t
        }

        return PublishedMedia(
            uriString = itemUri.toString(),
            displayPath = "Download/$relativeFolder",
            mimeType = mimeType,
            fileSizeBytes = fileSize
        )
    }

    @Suppress("DEPRECATION")
    private fun publishToLegacyDownloads(
        stagingFile: File,
        targetName: String,
        mimeType: String,
        platform: Platform,
        usePlatformSubfolders: Boolean,
        fileSize: Long
    ): PublishedMedia {
        val relativeFolder = FilenameSanitizer.buildRelativeFolder(platform, usePlatformSubfolders)
        val baseDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            relativeFolder
        )
        if (!baseDir.exists()) baseDir.mkdirs()

        val destination = allocateUniqueFile(baseDir, targetName)
        val baseCanonical = baseDir.canonicalPath + File.separator
        require(destination.canonicalPath.startsWith(baseCanonical)) {
            "Lokasi file tujuan tidak valid."
        }
        require(!Files.isSymbolicLink(destination.toPath())) {
            "File tujuan tidak valid (symlink ditolak)."
        }

        try {
            stagingFile.inputStream().use { input ->
                destination.outputStream().use { out ->
                    input.copyTo(out)
                }
            }
        } catch (t: Throwable) {
            destination.delete()
            throw t
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(destination.absolutePath),
            arrayOf(mimeType),
            null
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            destination
        )

        return PublishedMedia(
            uriString = uri.toString(),
            displayPath = "Download/$relativeFolder",
            mimeType = mimeType,
            fileSizeBytes = fileSize
        )
    }

    private fun publishToSafTree(
        stagingFile: File,
        treeUri: Uri,
        treeDisplayName: String,
        targetName: String,
        mimeType: String,
        platform: Platform,
        usePlatformSubfolders: Boolean,
        fileSize: Long
    ): PublishedMedia {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            ?: error("Folder penyimpanan pilihan tidak bisa diakses")
        val targetDir = if (usePlatformSubfolders) {
            rootDoc.findFile(platform.folderName)
                ?: rootDoc.createDirectory(platform.folderName)
                ?: rootDoc
        } else {
            rootDoc
        }

        val docName = uniqueDocumentName(targetDir, targetName)
        val newDoc = targetDir.createFile(mimeType, docName.substringBeforeLast('.'))
            ?: error("Gagal membuat file di folder pilihan")

        context.contentResolver.openOutputStream(newDoc.uri)?.use { out ->
            stagingFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: error("Gagal menulis file ke folder pilihan")

        val displayPath = if (usePlatformSubfolders) {
            "$treeDisplayName/${platform.folderName}"
        } else {
            treeDisplayName
        }

        return PublishedMedia(
            uriString = newDoc.uri.toString(),
            displayPath = displayPath,
            mimeType = mimeType,
            fileSizeBytes = fileSize
        )
    }

    /**
     * Atomically reserves a unique filename using createNewFile() (O_CREAT | O_EXCL) to avoid TOCTOU races.
     */
    private fun allocateUniqueFile(dir: File, fileName: String): File {
        val base = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "")
        var index = 0
        while (index < 1000) {
            val name = if (index == 0) {
                fileName
            } else if (ext.isBlank()) {
                "$base ($index)"
            } else {
                "$base ($index).$ext"
            }
            val candidate = File(dir, name)
            if (candidate.createNewFile()) {
                return candidate
            }
            index++
        }
        error("Terlalu banyak file dengan nama yang sama.")
    }

    private fun uniqueDocumentName(dir: DocumentFile, fileName: String): String {
        if (dir.findFile(fileName) == null) return fileName
        val base = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "")
        var index = 1
        while (index < 500) {
            val candidate = if (ext.isBlank()) "$base ($index)" else "$base ($index).$ext"
            if (dir.findFile(candidate) == null) return candidate
            index++
        }
        return "${base}_${System.currentTimeMillis()}.$ext"
    }
}
