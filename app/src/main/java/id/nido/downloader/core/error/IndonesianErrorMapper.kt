package id.nido.downloader.core.error

import id.nido.downloader.core.logging.SecretRedactor
import id.nido.downloader.core.model.ErrorAction

data class UserFacingError(
    val title: String,
    val message: String,
    val suggestedAction: ErrorAction = ErrorAction.RETRY,
    val secondaryAction: ErrorAction = ErrorAction.NONE,
    val technicalDetail: String = ""
)

object IndonesianErrorMapper {
    private const val MAX_DETAIL_LENGTH = 500

    fun map(rawError: String?, fallbackTitle: String = "Unduhan belum berhasil"): UserFacingError {
        val raw = rawError.orEmpty()
        val text = SecretRedactor.redact(raw, MAX_DETAIL_LENGTH)
        val lower = raw.lowercase()

        return when {
            lower.contains("private video") ||
                lower.contains("video is private") ||
                lower.contains("account is private") -> UserFacingError(
                title = "Konten ini privat",
                message = "Video atau postingan ini privat, jadi tidak bisa diunduh. Kalau milik akunmu sendiri, coba tambahkan cookies di Mode Lanjutan.",
                suggestedAction = ErrorAction.OPEN_ADVANCED,
                secondaryAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("sign in to confirm") ||
                lower.contains("login required") ||
                lower.contains("cookies") ||
                lower.contains("age-restricted") ||
                lower.contains("confirm your age") ||
                lower.contains("403") && lower.contains("bot") -> UserFacingError(
                title = "Perlu login atau verifikasi",
                message = "Platform meminta verifikasi akun untuk konten ini. Impor file cookies dari akunmu sendiri lewat Mode Lanjutan.",
                suggestedAction = ErrorAction.OPEN_ADVANCED,
                secondaryAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("not available in your country") ||
                lower.contains("geo-restricted") ||
                lower.contains("geo blocked") ||
                lower.contains("blocked it in your country") -> UserFacingError(
                title = "Dibatasi wilayah",
                message = "Konten ini tidak tersedia di wilayahmu saat ini.",
                suggestedAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("video unavailable") ||
                lower.contains("has been removed") ||
                lower.contains("not found") ||
                lower.contains("http error 404") ||
                lower.contains("status code 404") -> UserFacingError(
                title = "Konten tidak ditemukan",
                message = "Link mungkin sudah dihapus, kedaluwarsa, atau salah salin. Coba periksa lagi link asalnya.",
                suggestedAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("drm") ||
                lower.contains("protected by drm") ||
                lower.contains("widevine") -> UserFacingError(
                title = "Konten dilindungi",
                message = "Konten ini dilindungi DRM sehingga tidak bisa diunduh oleh Nido.",
                suggestedAction = ErrorAction.NONE,
                technicalDetail = text
            )

            lower.contains("no space left") ||
                lower.contains("enospc") ||
                lower.contains("disk full") -> UserFacingError(
                title = "Ruang penyimpanan penuh",
                message = "Ruang kosong di perangkatmu tidak cukup. Hapus beberapa file lama lalu coba lagi.",
                suggestedAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("permission denied") ||
                lower.contains("eacces") ||
                lower.contains("cannot write") -> UserFacingError(
                title = "Tidak bisa menyimpan file",
                message = "Nido tidak punya izin menulis ke folder tujuan. Pilih ulang folder penyimpanan di Pengaturan.",
                suggestedAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("unable to resolve host") ||
                lower.contains("network is unreachable") ||
                lower.contains("connection reset") ||
                lower.contains("timed out") ||
                lower.contains("name or service not known") ||
                lower.contains("no internet") -> UserFacingError(
                title = "Koneksi internet bermasalah",
                message = "Tidak bisa terhubung ke platform. Pastikan internet aktif lalu coba lagi.",
                suggestedAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("unsupported url") -> UserFacingError(
                title = "Link belum didukung",
                message = "Nido belum mengenali jenis link ini. Pastikan kamu menyalin link video atau postingan langsung.",
                suggestedAction = ErrorAction.RETRY,
                secondaryAction = ErrorAction.UPDATE_ENGINE,
                technicalDetail = text
            )

            lower.contains("download-sections") ||
                lower.contains("download_sections") ||
                lower.contains("invalid duration") ||
                (lower.contains("ffmpeg") && (lower.contains("cut") || lower.contains("section") || lower.contains("trim"))) -> UserFacingError(
                title = "Potong durasi gagal",
                message = "Bagian waktu yang dipilih belum bisa dipotong untuk link ini. Pastikan rentang waktu sesuai durasi video atau coba unduh penuh.",
                suggestedAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            lower.contains("nsig") ||
                lower.contains("signature") ||
                lower.contains("unable to extract") ||
                lower.contains("extractor") ||
                lower.contains("http error 403") ||
                lower.contains("failed to extract") -> UserFacingError(
                title = "Engine perlu diperbarui",
                message = "Platform baru saja mengubah cara kerjanya. Coba perbarui engine dari Pengaturan, lalu ulangi unduhan.",
                suggestedAction = ErrorAction.UPDATE_ENGINE,
                secondaryAction = ErrorAction.RETRY,
                technicalDetail = text
            )

            else -> UserFacingError(
                title = fallbackTitle,
                message = "Terjadi kendala saat memproses link ini. Kamu bisa mencoba lagi atau memperbarui engine di Pengaturan.",
                suggestedAction = ErrorAction.RETRY,
                secondaryAction = ErrorAction.UPDATE_ENGINE,
                technicalDetail = text
            )
        }
    }
}
