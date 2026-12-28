# Tech Spec — Nido (Nice Downloader)

> Versi: 1.0  
> Acuan PRD: `.agents/1-PRD.md` (v0.3, 28 Des 2026)  
> Acuan Desain: `DESIGN.md` (alpha, Material You ramah)  
> Lisensi: **GNU GPL-3.0**  
> Application ID: `id.nido.downloader`

---

## BAGIAN 1: Tech Stack & Arsitektur

### Tech Stack

| Layer | Technology | Version |
|-------|------------|---------|
| Platform | Android (minSdk 26 / Android 8.0, targetSdk 35, compileSdk 35) | API 26–35 |
| Language | Kotlin | 2.0.21 |
| UI Framework | Jetpack Compose + Material 3 (Dynamic Color) | Compose BOM `2025.01.00` |
| Typography | Plus Jakarta Sans (SIL OFL, bundled `.ttf`) | v2.7.1 |
| Navigation | AndroidX Navigation Compose | `2.8.5` |
| State & Async | ViewModel + `StateFlow` + Kotlin Coroutines | `1.9.0` |
| Image Loading | Coil Compose | `2.7.0` |
| Media Engine | `io.github.junkfood02.youtubedl-android` (`library`, `ffmpeg`, `aria2c`) | `0.18.1` |
| Background Execution | Android `ForegroundService` (`dataSync`) + Coroutine Queue Coordinator | AndroidX Core `1.15.0` |
| Local Database | Room (SQLite) + KSP | `2.6.1` |
| Preferences | Jetpack DataStore Preferences | `1.1.1` |
| File Output | Scoped Storage (`MediaStore.Downloads`) + Legacy `Download/Nido` (API 26–28) + SAF (`DocumentFile`) | AndroidX DocumentFile `1.0.1` |
| Serialization | `kotlinx-serialization-json` (metadata / export log) | `1.7.3` |
| Build & Distribusi | Gradle Kotlin DSL (`8.8`) + AGP (`8.6.1`) + ABI Splits → GitHub Releases & F-Droid | — |
| Auth / Backend / Analytics | **Tidak ada** (100% on-device, 0 iklan, 0 tracker) | — |

### Arsitektur Sistem

```text
Entry Points:
  Share Intent (ACTION_SEND) | Clipboard Detector | Manual Input
                    │
                    ▼
Presentation Layer (Jetpack Compose + Material You)
  ├── UnduhScreen      (Pratinjau + 4 Preset + Bottom Sheet Lanjutan)
  ├── AntreanScreen    (Progress real-time + Jeda/Lanjut/Batal/Ulang)
  ├── RiwayatScreen    (Pencarian + Buka/Bagikan/Ulang/Hapus)
  └── PengaturanScreen (SAF Folder, Paralel, Tema, Update Engine, Log)
                    │  (StateFlow / Events)
                    ▼
ViewModels & Application Container (Manual DI via AppContainer)
                    │
        ┌───────────┴───────────┐
        ▼                       ▼
Core Domain & Service Layer    Local Data Layer (100% On-Device)
  ├── DownloadForegroundService  ├── Room SQLite (queue, history)
  ├── DownloadQueueManager       ├── DataStore (preferensi & versi engine)
  ├── MediaEngine (yt-dlp,       └── App-Private Storage
  │     ffmpeg, aria2c)               (nido_work/, cookies.txt, logs/)
  ├── IndonesianErrorMapper
  └── MediaOutputPublisher
        │
        ▼
Public Output Storage
  Download/Nido (default) atau Folder SAF Pilihan Pengguna
```

> Catatan DI: Nido memakai **Manual Dependency Injection (`NidoAppContainer`)** sederhana agar ringan, waktu cold-start `< 1 detik`, dan mudah diaudit/dibangun ulang untuk F-Droid tanpa overhead code-gen Hilt/Dagger.

### Struktur Folder

```text
nido/
├── .agents/
│   ├── 1-PRD.md
│   ├── 2-TECH-SPEC.md
│   ├── 3-TASKS.md
│   └── 3-TASKS/
│       └── 2026-12-28_nido-mvp.md
├── .github/workflows/
│   └── release.yml
├── fastlane/metadata/android/id-ID/
│   ├── title.txt
│   ├── short_description.txt
│   └── full_description.txt
├── gradle/
│   └── libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/
│       │   │   ├── font/            # plus_jakarta_sans_*.ttf
│       │   │   ├── values/          # strings.xml (Bahasa Indonesia), themes.xml
│       │   │   ├── drawable/        # launcher & icon assets
│       │   │   └── xml/             # file_paths.xml (FileProvider)
│       │   └── java/id/nido/downloader/
│       │       ├── NidoApplication.kt
│       │       ├── MainActivity.kt
│       │       ├── di/
│       │       │   └── NidoAppContainer.kt
│       │       ├── core/
│       │       │   ├── model/       # DownloadPreset, Platform, AdvancedOptions, MediaPreview, QueueStatus
│       │       │   ├── engine/      # MediaEngine, YoutubeDlAndroidEngine, YtDlpRequestBuilder, EngineModels
│       │       │   ├── storage/     # MediaOutputPublisher, FilenameSanitizer, CookiesStore
│       │       │   ├── error/       # IndonesianErrorMapper, UserFacingError
│       │       │   ├── logging/     # DebugLogStore
│       │       │   └── util/        # UrlValidator, PlatformDetector, Formatters
│       │       ├── data/
│       │       │   ├── local/       # NidoDatabase, DownloadQueueEntity, DownloadHistoryEntity, DAOs
│       │       │   └── prefs/       # UserPreferences, UserPreferencesRepository
│       │       ├── service/
│       │       │   ├── DownloadQueueManager.kt
│       │       │   ├── DownloadForegroundService.kt
│       │       │   └── DownloadNotifications.kt
│       │       ├── ui/
│       │       │   ├── theme/       # NidoColors, NidoTypography, NidoShapes, NidoSpacing, NidoTheme
│       │       │   ├── components/  # NidoBottomBar, StatusBadge, EmptyStateCard, ErrorBannerCard, AdaptiveContainer
│       │       │   └── navigation/  # NidoDestination, NidoNavHost
│       │       └── feature/
│       │           ├── download/    # DownloadUiState, DownloadViewModel, DownloadScreen, AdvancedOptionsSheet
│       │           ├── queue/       # QueueUiState, QueueViewModel, QueueScreen
│       │           ├── history/     # HistoryUiState, HistoryViewModel, HistoryScreen
│       │           └── settings/    # SettingsUiState, SettingsViewModel, SettingsScreen
│       └── test/java/id/nido/downloader/
│           ├── core/                # Unit tests: URL validator, request builder, error mapper, sanitizer
│           └── service/             # Unit tests: queue manager (sequential, parallel, failure isolation, cancel)
├── DESIGN.md
├── LICENSE
├── README.md
└── THIRD_PARTY_NOTICES.md
```

### Justifikasi

- **Kotlin + Jetpack Compose + Material 3:** Mendukung native Dynamic Color (Android 12+), edge-to-edge, aksesibilitas font scaling, dan performa render halus sesuai `DESIGN.md`.
- **`youtubedl-android` (`0.18.1`):** Solusi matang (dipakai luas oleh ekosistem Android open-source seperti Seal) yang membundel CPython, `yt-dlp`, `ffmpeg`, dan `aria2c` tanpa perlu backend eksternal serta mendukung update engine `yt-dlp` in-app (`FR-09`).
- **Room + DataStore:** Room ideal untuk query riwayat/pencarian dan konsistensi status antrean ≥50 item; DataStore ringan dan type-safe untuk preferensi pengguna.
- **GPL-3.0 + F-Droid & GitHub Releases:** Kompatibel penuh dengan lisensi `youtubedl-android` dan build `ffmpeg` GPL serta menghindari pembatasan kebijakan Google Play untuk pengunduh media.

---

## BAGIAN 2: Database Design

### Ringkasan Database

| Item | Detail |
|------|--------|
| Database | SQLite (via AndroidX Room) |
| ORM / Driver | Room `2.6.1` dengan KSP |
| Pendekatan | Relational (2 tabel utama) + Key-Value DataStore untuk preferensi |
| Tools Migrasi | Room Schema Export + `Migration` eksplisit saat versi skema naik |

### Entity Overview

| Entity / Storage | Key Fields | Relasi / Keterangan |
|------------------|------------|---------------------|
| `download_queue` | `id` (PK String UUID), `url`, `platform`, `title`, `uploader`, `thumbnailUrl`, `durationSeconds`, `preset`, `estimatedSizeBytes`, `advancedOptionsJson`, `status` (`QUEUED`, `RUNNING`, `PAUSED`, `COMPLETED`, `FAILED`, `CANCELLED`), `progressPercent`, `speedText`, `etaSeconds`, `errorMessage`, `errorAction`, `errorDetail`, `stagingDirPath`, `outputUri`, `outputDisplayPath`, `createdAtEpochMs`, `updatedAtEpochMs`, `sortOrder` | Item aktif/antrean; saat selesai atau gagal terminal dicatat ke `download_history` |
| `download_history` | `id` (PK String UUID), `queueItemId` (nullable), `url`, `platform`, `title`, `uploader`, `thumbnailUrl`, `durationSeconds`, `preset`, `status` (`COMPLETED`, `FAILED`), `fileSizeBytes`, `mimeType`, `outputUri`, `outputDisplayPath`, `errorMessage`, `errorDetail`, `createdAtEpochMs` | Sumber kebenaran tab **Riwayat** (`FR-07`); tetap ada saat item dihapus dari antrean |
| `UserPreferences` (DataStore) | `defaultPreset`, `maxConcurrentDownloads` (default `1`, rentang `1..3`), `customOutputTreeUri` (nullable), `customOutputDisplayName`, `usePlatformSubfolders` (default `false`), `useDynamicColor` (default `true`), `themeMode` (`SYSTEM`, `LIGHT`, `DARK`), `lastDismissedClipboardUrl`, `engineVersion`, `lastEngineUpdateEpochMs`, `hasCookiesFile` | Preferensi global & status engine `yt-dlp` |
| App-Private Files | `nido_work/<taskId>/` (staging & `.part`), `cookies/cookies.txt` (izin `0600`), `logs/nido_debug.log` (ring-buffer ≤512 KB) | Terisolasi dalam sandbox aplikasi |

### Index Strategy

- `download_queue(status, sortOrder)` — lookup cepat item berikutnya yang berstatus `QUEUED` dan rendering terurut di tab Antrean.
- `download_queue(createdAtEpochMs)` — pengurutan stabil.
- `download_history(createdAtEpochMs DESC)` — daftar riwayat terbaru terlebih dahulu.
- `download_history(platform)` — filter/pencarian platform.
- `download_history(title)` — mempercepat pencarian judul (`FR-07`).

### Data Flow

1. User menempel/membagikan URL → `UrlValidator` & `PlatformDetector` mengekstrak URL dan platform → `MediaEngine.fetchMetadata()` mengisi `MediaPreview` (sementara di state ViewModel).
2. User memilih preset (+ opsional Mode Lanjutan) → menekan Download → satu atau lebih baris `DownloadQueueEntity` disisipkan ke `download_queue` dengan status `QUEUED`.
3. `DownloadForegroundService` / `DownloadQueueManager` mengambil item `QUEUED` sesuai `Semaphore(maxConcurrentDownloads)` → ubah status `RUNNING` → simpan file sementara ke `nido_work/<taskId>/`.
4. Setelah sukses: `MediaOutputPublisher` memindahkan file ke `Download/Nido` (atau folder SAF + subfolder platform opsional) → update `download_queue` ke `COMPLETED` → sisipkan `DownloadHistoryEntity` ke `download_history` → hapus folder staging.
5. Jika gagal: petakan error via `IndonesianErrorMapper` → update `download_queue` ke `FAILED` → catat ke `download_history` (status `FAILED`) dan `DebugLogStore`. Antrean **tetap lanjut** ke item berikutnya.

---

## BAGIAN 3: Interface Design

Karena Nido adalah aplikasi **Android native tanpa backend HTTP**, interface utama terdiri dari **Intent Masuk**, **Kontrol Service Antrean**, **Kontrak Engine Internal**, dan **Pemetaan Preset ke Argumen `yt-dlp`**.

### Android Intents & Service Actions

| Type | Name / Action | Description | Auth |
|------|---------------|-------------|------|
| Activity Intent | `android.intent.action.SEND` (`text/plain`) | Menerima link yang dibagikan dari aplikasi lain (`FR-01`) dan langsung membuka pratinjau di tab Unduh | N/A |
| Service Action | `id.nido.downloader.action.START_QUEUE` | Memulai/membangunkan koordinator antrean di `DownloadForegroundService` | N/A |
| Service Action | `id.nido.downloader.action.PAUSE` (`extra_task_id`) | Menghentikan sementara proses `yt-dlp` tanpa menghapus `.part` (`FR-06`) | N/A |
| Service Action | `id.nido.downloader.action.RESUME` (`extra_task_id`) | Mengembalikan status `PAUSED` → `QUEUED` agar dilanjutkan via `--continue` | N/A |
| Service Action | `id.nido.downloader.action.CANCEL` (`extra_task_id`) | Menghentikan proses & menghapus seluruh file parsial staging (`FR-06`) | N/A |
| Service Action | `id.nido.downloader.action.RETRY` (`extra_task_id`) | Menjadwalkan ulang item `FAILED`/`CANCELLED` ke `QUEUED` | N/A |
| Output Intent | `ACTION_VIEW` + `FLAG_GRANT_READ_URI_PERMISSION` | Membuka file hasil unduhan dari Riwayat atau Snackbar | N/A |
| Output Intent | `ACTION_SEND` + `FLAG_GRANT_READ_URI_PERMISSION` | Membagikan file hasil unduhan ke aplikasi lain | N/A |

### Internal Service Contracts

| Interface | Method | Description |
|-----------|--------|-------------|
| `MediaEngine` | `initialize(): Result<Unit>` | Inisialisasi lazy `YoutubeDL`, `FFmpeg`, `Aria2c` di `Dispatchers.IO` |
| `MediaEngine` | `fetchMetadata(url, cookiesPath?): Result<MediaPreview>` | Mengambil JSON metadata (`--dump-single-json --no-playlist` atau deteksi item playlist) |
| `MediaEngine` | `download(task, outputDir, onProgress): EngineDownloadResult` | Menjalankan proses `yt-dlp` dengan `processId = task.id` dan callback persen/kecepatan/ETA |
| `MediaEngine` | `stopProcess(taskId): Boolean` | Memanggil `YoutubeDL.getInstance().destroyProcessById(taskId)` |
| `MediaEngine` | `updateEngine(): Result<String>` | Memperbarui `yt-dlp` in-app (`UpdateChannel.STABLE`) dan mengembalikan versi baru |
| `MediaEngine` | `getVersion(): String` | Membaca versi `yt-dlp` aktif untuk layar Pengaturan (`FR-09`) |
| `MediaOutputPublisher` | `publish(stagingFile, mimeType, platform, prefs): Result<PublishedMedia>` | Menyalin/memindahkan file ke MediaStore/Legacy/SAF secara atomik dan memicu MediaScanner bila perlu |

### Pemetaan Preset (`FR-03`) & Mode Lanjutan (`FR-11`)

| Preset | Label UI | Argumen `yt-dlp` Default |
|--------|----------|--------------------------|
| `BEST_VIDEO` | Video Terbaik | `-f "bv*[ext=mp4]+ba[ext=m4a]/bv*+ba/b" --merge-output-format mp4` |
| `DATA_SAVER` | Hemat Kuota | `-f "bv*[height<=720][ext=mp4]+ba[ext=m4a]/bv*[height<=720]+ba/b[height<=720]/b" --merge-output-format mp4` |
| `AUDIO_MP3` | Audio MP3 | `-f "ba/b" -x --audio-format mp3 --audio-quality 0 --embed-thumbnail --add-metadata` |
| `NO_WATERMARK` | Tanpa Watermark | Prioritas format tanpa watermark bila extractor mendukung (TikTok: `bv*[format_id!*=watermark]/bv*+ba/b`), fallback `BEST_VIDEO` dengan label ramah |

Opsi **Mode Lanjutan** (`AdvancedOptions`, tersembunyi di `ModalBottomSheet`):
- `selectedFormatId: String?` → override `-f "<formatId>+ba/b"` atau `-f "<formatId>"`
- `downloadSubtitles: Boolean` + `subtitleLang: String` (default `"id,en"`) → `--write-subs --write-auto-subs --sub-langs <lang> --embed-subs`
- `useLocalCookies: Boolean` → `--cookies <appPrivateCookiesFile>` (hanya aktif jika file sudah diimpor pengguna)
- `useAria2c: Boolean` → `--downloader libaria2c.so --downloader-args "aria2c:--summary-interval=1 --max-connection-per-server=4"` (opsional, fallback otomatis jika gagal)

---

## BAGIAN 4: Alur Logika & Business Rules

**Alur 1 — Terima Link via Share & Unduh Cepat (≤3 Ketukan, `FR-01` s/d `FR-04`):**
1. Pengguna mengetuk **Share → Nido** di YouTube/TikTok/IG/X/Facebook (Ketukan 1–2).
2. `MainActivity` meneruskan `Intent.EXTRA_TEXT` ke `DownloadViewModel`; `UrlValidator` mengekstrak URL HTTP/HTTPS valid dan `PlatformDetector` menandai platform.
3. `DownloadViewModel` memanggil `MediaEngine.fetchMetadata()` di background dan menampilkan kartu pratinjau + perkiraan ukuran + preset default (pengguna tetap bisa ganti preset atau membuka Mode Lanjutan).
4. Pengguna mengetuk tombol pill **"Download Video" / "Download MP3"** (Ketukan 3) → item masuk `download_queue` dan `DownloadForegroundService` langsung mulai mengunduh dengan progres real-time di aplikasi dan notifikasi.

**Alur 2 — Deteksi Clipboard (`FR-01`):**
1. Saat `MainActivity` kembali ke foreground (`ON_RESUME`) dan layar Unduh aktif, aplikasi memeriksa `ClipboardManager`.
2. Jika berisi URL valid yang berbeda dari `lastDismissedClipboardUrl` dan berbeda dari input aktif, tampilkan banner `primary-container` (*"Ada link di clipboard kamu"*).
3. Jika pengguna menutup banner, simpan URL ke `lastDismissedClipboardUrl` di DataStore agar tidak muncul berulang untuk link yang sama.

**Alur 3 — Antrean Batch & Kontrol Item (`FR-05`, `FR-06`):**
1. Mendukung input banyak URL sekaligus (satu URL per baris) untuk langsung diantrekan ke `download_queue`.
2. `DownloadQueueManager` menggunakan `Semaphore(maxConcurrentDownloads)` (default `1`, dapat diatur `1..3` di Pengaturan).
3. Jika satu item gagal, status item menjadi `FAILED` + dicatat ke Riwayat + `DebugLogStore`, dan koordinator **langsung** mengambil item `QUEUED` berikutnya.
4. **Jeda (`PAUSE`):** hentikan proses `yt-dlp` aktif, ubah status ke `PAUSED`, **pertahankan** file `.part` di `nido_work/<taskId>/` agar saat **Lanjut (`RESUME`)** `yt-dlp --continue` melanjutkan dari byte terakhir.
5. **Batal (`CANCEL`):** hentikan proses `yt-dlp`, ubah status ke `CANCELLED`, dan **hapus seluruh folder** `nido_work/<taskId>/`.

**Alur 4 — Riwayat (`FR-07`):**
1. Tab Riwayat membaca `download_history` secara reaktif (`Flow`) dan mendukung pencarian instan berdasarkan judul, platform, atau URL.
2. Aksi **Buka** & **Bagikan** memeriksa ketersediaan URI/file terlebih dahulu; jika file sudah dipindah/dihapus pengguna di luar Nido, tampilkan pesan ramah dan opsi unduh ulang.
3. Aksi **Hapus** selalu membuka dialog konfirmasi dengan default **hapus dari riwayat saja** (checkbox opsional *"Hapus juga file dari perangkat"* tidak tercentang default).

**Alur 5 — Update Engine `yt-dlp` (`FR-09`):**
1. Pengguna mengetuk **"Perbarui engine"** di Pengaturan → UI menampilkan indikator loading.
2. `YoutubeDlAndroidEngine.updateEngine()` mengunduh paket terbaru dari kanal stabil resmi `yt-dlp`.
3. Jika berhasil, versi baru disimpan ke DataStore dan ditampilkan; jika gagal (jaringan putus / error verifikasi), engine lama **tetap utuh** dan pesan error Bahasa Indonesia ditampilkan dengan tombol coba lagi.

### Business Rules (dari PRD & `DESIGN.md`)
- Tidak ada istilah teknis (`codec`, `bitrate`, `extractor`, `format_id`) di luar Mode Lanjutan dan layar Log.
- Semua status wajib menampilkan **ikon + teks** (tidak hanya mengandalkan warna).
- Kegagalan 1 item tidak boleh menghentikan antrean.
- Default penyimpanan `Download/Nido`; subfolder per platform bersifat opsional dan default **mati**.
- Default antrean berurutan (`1` unduhan aktif); opsi paralel dibatasi maksimal `3`.
- Menghapus riwayat tidak menghapus file kecuali pengguna memilihnya secara eksplisit.
- Cookies hanya berasal dari file yang diimpor pengguna sendiri, disimpan lokal di sandbox aplikasi (`0600`), tidak pernah dikirim ke server pihak ketiga.
- Zero iklan, zero analytics/tracker, zero akun wajib.

---

## BAGIAN 5: Keamanan, Performa, & Deployment

### Keamanan & Privasi
- **Validasi URL & Sanitasi Argumen:** hanya izinkan skema `http`/`https`; pisahkan `--` sebelum URL agar string dari pengguna tidak pernah ditafsirkan sebagai flag CLI `yt-dlp`.
- **Isolasi Cookies & Log:** `cookies.txt` disimpan di `context.filesDir/cookies/cookies.txt` (`0600`), tidak ikut backup (`android:allowBackup="false"` / exclude rules), dan `DebugLogStore` menyamarkan isi cookies bila ada.
- **Sanitasi Nama File:** `FilenameSanitizer` menghapus karakter terlarang filesystem (`/ \ : * ? " < > |`), karakter kontrol, path traversal (`..`), dan membatasi panjang nama file (≤120 karakter UTF-8 aman).
- **Scoped Storage tanpa Izin Berbahaya:** tidak meminta `MANAGE_EXTERNAL_STORAGE`; menggunakan `MediaStore.Downloads` (`IS_PENDING`) di API 29+ dan SAF `DocumentFile` untuk folder pilihan pengguna.
- **Kepatuhan Privasi & F-Droid:** 0 dependensi iklan, analytics, crash-reporting proprietary, atau Google Play Services.

### Performa
- **Cold Start `< 1 detik`:** `YoutubeDL.init()`, `FFmpeg.init()`, dan `Aria2c.init()` dijalankan lazy di `Dispatchers.IO` setelah UI pertama ter-render (tidak memblokir `Application.onCreate`).
- **Antrean Responsif ≥50 Item:** `LazyColumn` dengan `key = { it.id }` dan `contentType`, serta pembaruan progres dari engine di-throttle (`≥250 ms` per item) agar tidak memicu recomposition/write DB berlebihan.
- **Optimasi Ukuran APK:** ABI splits menghasilkan APK terpisah untuk `arm64-v8a` (target utama) dan `armeabi-v7a` / `x86_64`, ditambah `universal` APK sebagai cadangan.
- **Motion & Aksesibilitas:** mengikuti `DESIGN.md` (touch target ≥48dp, font scaling sistem tidak dikunci, hormati pengaturan animasi sistem, haptic ringan saat pilih preset / selesai).

### Deployment & Distribusi
- **Lisensi:** GNU GPL-3.0 (`LICENSE` + `THIRD_PARTY_NOTICES.md`) di root repository.
- **GitHub Releases (`.github/workflows/release.yml`):** build otomatis APK `arm64-v8a` dan `universal` + `SHA256SUMS.txt` saat push tag `v*` (mendukung keystore signing via GitHub Secrets, fallback unsigned untuk PR/CI).
- **Kesiapan F-Droid:** struktur `fastlane/metadata/android/id-ID/`, bebas binary proprietary/tracker, dan build Gradle standar yang deterministik.
- **Disclaimer:** ditampilkan di Pengaturan → Tentang Nido bahwa Nido adalah alat open-source dan pengguna bertanggung jawab atas konten yang diunduh.

### Development Setup

```bash
cd /home/antigravity/nido

# Jalankan unit test
gradle testDebugUnitTest

# Build Debug APK
gradle assembleDebug

# Jalankan Android Lint
gradle lintDebug

# Build Release APK (ABI splits: arm64-v8a + universal)
gradle assembleRelease
```

*(Catatan: `gradle` 8.8 dengan `JAVA_HOME` JDK 21/17 dan `ANDROID_HOME=/opt/android-sdk` tersedia langsung di VM.)*
