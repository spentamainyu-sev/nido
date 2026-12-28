# Laporan Verifikasi — Nido (Nice Downloader) MVP v0.1.0

Tanggal: 2026-12-28  
Acuan: `.agents/1-PRD.md`, `.agents/2-TECH-SPEC.md`, `.agents/3-TASKS/2026-12-28_nido-mvp.md`, `DESIGN.md`

## Hasil Build & Pengujian Otomatis

| Check | Command | Hasil |
|-------|---------|-------|
| Unit Tests | `gradle testDebugUnitTest --no-daemon` | ✅ Lolos (39/39 test hijau, termasuk 9 `SecurityRegressionTest` & 8 `VerifiedYtDlpUpdaterTest`) |
| Debug APK Build | `gradle assembleDebug --no-daemon` | ✅ Lolos (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `universal`) |
| Android Lint | `gradle lintDebug --no-daemon` | ✅ Lolos (0 error, 3 warning minor) |

## Kesesuaian Fitur PRD & Desain

- **FR-01 / FR-02 (Share, Paste, Clipboard, Pratinjau):** `MainActivity` menangani `ACTION_SEND` (`text/plain`), `ON_RESUME` memeriksa clipboard dengan banner `primary-container` yang bisa ditutup per URL, dan `DownloadViewModel` mengambil metadata via `MediaEngine`.
- **FR-03 (4 Preset Manusiawi):** `Video Terbaik`, `Hemat Kuota` (≤720p), `Audio MP3`, dan `Tanpa Watermark` (dengan prioritas format non-watermark pada TikTok).
- **FR-04 (Progres & Foreground Service):** `DownloadForegroundService` (`dataSync`) menjaga unduhan tetap berjalan di latar belakang dengan notifikasi progres + tombol Batal.
- **FR-05 / FR-06 (Antrean Batch, Pause/Resume/Cancel/Retry):** Default berurutan (`1`), opsi paralel `1..3` di Pengaturan, kegagalan 1 item tidak menghentikan antrean, Pause menyimpan `.part` untuk `--continue`, Cancel menghapus folder staging.
- **FR-07 (Riwayat):** Pencarian instan berdasarkan judul/platform/URL, menu Buka/Bagikan/Unduh ulang/Hapus (default hapus riwayat saja).
- **FR-08 (Penyimpanan Scoped Storage):** Default `Download/Nido` (`MediaStore.Downloads` `IS_PENDING` API 29+ / legacy Downloads API 26–28) + SAF folder picker + toggle subfolder platform (default mati).
- **FR-09 (Update Engine in-app):** Tombol "Perbarui engine" + tampilan versi `yt-dlp` aktif di Pengaturan via `VerifiedYtDlpUpdater` (verifikasi tanda tangan OpenPGP `SHA2-256SUMS.sig` dengan kunci publik resmi `yt-dlp` ter-pin `AC0CBBE6848D6A873464AF4E57CF65933B5A7581`, checksum SHA-256 constant-time, proteksi downgrade, host HTTPS allowlist, dan penggantian atomik `noBackupFilesDir/youtubedl-android/yt-dlp/yt-dlp`). Engine lama tetap dipakai bila gagal.
- **FR-10 (Error Bahasa Indonesia & Log Teknis):** `IndonesianErrorMapper` memetakan error ke bahasa santai + saran aksi; detail teknis disimpan di `DebugLogStore` lokal dengan penyamaran cookies/auth via `SecretRedactor`.
- **FR-11 (Mode Lanjutan tersembunyi):** `ModalBottomSheet` radius 28dp untuk resolusi manual, subtitle, `aria2c`, dan impor/hapus `cookies.txt` lokal (`0600`).
- **DESIGN.md:** Material 3 + Dynamic Color Android 12+ dengan fallback `#006B5E`/`#FF7A59`, dark mode `#0F1513`, font bundled **Plus Jakarta Sans**, 3 tab bawah (**Unduh, Antrean, Riwayat**), Pengaturan di ikon roda gigi app bar, status selalu ikon + teks.
- **Privasi & Lisensi:** 0 iklan/tracker/akun/Google Play Services, `LICENSE` GNU GPL-3.0, `THIRD_PARTY_NOTICES.md`, `data_extraction_rules.xml` mengecualikan cookies & log dari backup.

## Perbaikan Keamanan (Audit + Opsi B)

- **High (conditional) `F-ce2b58097e` — RESOLVED (Opsi B):** Updater `yt-dlp` in-app kini diverifikasi secara kriptografis menggunakan BouncyCastle OpenPGP detached signature + SHA-256 + rollback protection + atomic swap.
- **Medium / Low / Primitive — RESOLVED:** `SecretRedactor` terpusat, `EXTRA_IS_SENSITIVE` pada salin log, `ACTION_SEND` `autoFetch = false`, reset `useLocalCookies = false`, hash SHA-256 untuk clipboard yang ditutup, validasi URL ketat (`UrlValidator`), allowlist `--sub-langs`, terminator `"--"`, staging internal `noBackupFilesDir/nido_work`, sanitasi ekstensi & BiDi di `FilenameSanitizer`, cek symlink/kanonikal/atomik di `MediaOutputPublisher`, batas ukuran & `0600` di `CookiesStore`, serta hardening `release.yml` (SHA pin + isolated jobs + `-PrequireSigning=true`).

## Temuan Non-Blokir / Pengujian Manual Lanjutan

- Perlu pengujian manual langsung pada perangkat Android fisik/emulator untuk memvalidasi ekstraksi nyata platform (YouTube, TikTok, Instagram, X, Facebook) terhadap perubahan extractor terkini, alur Share ≤3 ketukan, SAF folder picker, dan pembaruan engine in-app.
- Warning lint minor tersisa (`OldTargetApi` targetSdk 35 vs terbaru, `DataExtractionRules` rekomendasi `fullBackupContent` untuk API <31, `ObsoleteSdkInt` pada `mipmap-anydpi-v26` yang sengaja dipertahankan demi kompatibilitas `aapt2`).
