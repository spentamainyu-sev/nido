# Graph Report - nido  (2026-12-29)

## Corpus Check
- Corpus is ~32,922 words - fits in a single context window. You may not need a graph.

## Summary
- 925 nodes · 2082 edges · 51 communities (28 shown, 23 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 67 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Room DAOs & Queue Control
- Platform Detection & Redaction
- Cookies Storage & Hashing
- User Preferences DataStore
- Verified PGP yt-dlp Updater
- GitHub Actions Release Pipeline
- History Screen UI
- Download Screen & Options UI
- yt-dlp Request Builder
- Shared Compose UI Components
- History ViewModel & Search
- Release Security & Verification Docs
- Indonesian Error Mapper
- Queue ViewModel Controls
- PRD & Tech Spec Overview
- Duration, Size & Date Formatters
- Nido SVG Logo & Brand Palette
- Engine Integration Architecture
- Media Preview & History Specs
- YoutubeDlAndroidEngine Implementation
- Download Foreground Service
- MediaEngine Interface & Results
- Engine Format Options & aria2c
- DebugLogStore Ring Buffer
- History Status & Queue Map
- Download Notifications Builder
- Room Database Factory
- Cookies & Private Storage Threat Model
- Download Presets & Preview Model
- MainActivity Intent & Clipboard
- URL Entry Points & Threat Surface
- Queue, Storage & Error Specs
- NidoApplication & Coil Loader
- Preset Mapping & CLI Security
- Queue Task Status Enum
- Design Dimensions & Motion
- Bottom Navigation Tabs Enum
- Design System & Typography Spec
- ViewModel Factory Helpers
- Privacy & Backup Invariants

## God Nodes (most connected - your core abstractions)
1. `DownloadQueueManager` - 40 edges
2. `Platform` - 35 edges
3. `DownloadPreset` - 35 edges
4. `DownloadViewModel` - 33 edges
5. `DownloadQueueEntity` - 31 edges
6. `AdvancedOptions` - 24 edges
7. `DownloadHistoryEntity` - 23 edges
8. `NidoApp()` - 23 edges
9. `DebugLogStore` - 22 edges
10. `QueueDao` - 22 edges

## Surprising Connections (you probably didn't know these)
- `Indonesian Non-Technical Surface Copy Rule` --semantically_similar_to--> `FR-11: Mode lanjutan (tersembunyi)`  [INFERRED] [semantically similar]
  DESIGN.md → .agents/1-PRD.md
- `Release APK Variants (arm64-v8a, armeabi-v7a, x86_64, universal)` --semantically_similar_to--> `APK ABI Splits & Release Workflow`  [INFERRED] [semantically similar]
  README.md → .agents/2-TECH-SPEC.md
- `AndroidX / Compose / Room / DataStore / Kotlin / Coil (Apache-2.0)` --references--> `Tech Spec — Nido (Nice Downloader) v1.0`  [INFERRED]
  THIRD_PARTY_NOTICES.md → .agents/2-TECH-SPEC.md
- `youtubedl-android (GPL-3.0)` --references--> `YoutubeDlAndroidEngine`  [INFERRED]
  THIRD_PARTY_NOTICES.md → .agents/2-TECH-SPEC.md
- `S4: Background Queue Service & Notifications` --references--> `DownloadQueueManager`  [EXTRACTED]
  THREAT-MODEL.md → .agents/2-TECH-SPEC.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Quick Download Flow (<=3 Taps from Share)** — agents_1_prd_fr_01, agents_1_prd_fr_02, agents_1_prd_fr_03, agents_1_prd_fr_04, agents_2_tech_spec_url_validator, agents_2_tech_spec_download_screen, agents_2_tech_spec_preset_mapping, agents_2_tech_spec_download_foreground_service [EXTRACTED 1.00]
- **Verified In-App yt-dlp Update Security Chain** — agents_1_prd_fr_09, agents_review_verified_ytdlp_updater, agents_review_finding_f_ce2b58097e, third_party_notices_bouncycastle, threat_model_wanted_w5 [EXTRACTED 1.00]
- **Local Credential & Secret Protection Boundary** — threat_model_asset_a1, threat_model_wanted_w3, agents_2_tech_spec_cookies_store, agents_2_tech_spec_debug_log_store, agents_review_secret_redactor, threat_model_global_invariants [EXTRACTED 1.00]

## Communities (51 total, 23 thin omitted)

### Community 0 - "Room DAOs & Queue Control"
Cohesion: 0.06
Nodes (14): HistoryDao, QueueDao, DownloadHistoryEntity, DownloadQueueEntity, DownloadQueueManager, QueueEvent, Completed, Failed (+6 more)

### Community 1 - "Platform Detection & Redaction"
Cohesion: 0.05
Nodes (14): Platform, FACEBOOK, INSTAGRAM, OTHER, TIKTOK, X, YOUTUBE, FilenameSanitizer (+6 more)

### Community 2 - "Cookies Storage & Hashing"
Cohesion: 0.06
Nodes (8): CookiesStore, UrlValidator, DownloadOneShotEvent, Enqueued, Message, DownloadViewModel, SecurityRegressionTest, UrlUtilsTest

### Community 3 - "User Preferences DataStore"
Cohesion: 0.05
Nodes (9): UserPreferencesRepository, Keys, SettingsViewModel, NidoSemanticColors, NidoTheme(), NidoThemePreference, DARK, LIGHT (+1 more)

### Community 4 - "Verified PGP yt-dlp Updater"
Cohesion: 0.07
Nodes (3): VerifiedYtDlpUpdater, YtDlpVerifier, VerifiedYtDlpUpdaterTest

### Community 5 - "GitHub Actions Release Pipeline"
Cohesion: 0.05
Nodes (44): environment, needs, runs-on, steps, KEY_ALIAS, KEY_PASS, KEYSTORE_B64, KEYSTORE_PASS (+36 more)

### Community 8 - "Download Screen & Options UI"
Cohesion: 0.08
Nodes (5): AdvancedOptionsSheet(), ClipboardBanner(), DownloadScreen(), MediaPreviewCard(), PresetCard()

### Community 10 - "yt-dlp Request Builder"
Cohesion: 0.17
Nodes (4): YtDlpCommandSpec, YtDlpRequestBuilder, AdvancedOptions, YtDlpRequestBuilderTest

### Community 11 - "Shared Compose UI Components"
Cohesion: 0.14
Nodes (4): AdaptiveContainer(), EmptyStateCard(), ErrorBannerCard(), StatusBadge()

### Community 13 - "Release Security & Verification Docs"
Cohesion: 0.12
Nodes (16): APK ABI Splits & Release Workflow, Modul 5: Lisensi, F-Droid Metadata & CI Release (T-20), Security Finding F-ce2b58097e (Resolved), SecurityRegressionTest & VerifiedYtDlpUpdaterTest, VerifiedYtDlpUpdater, F-Droid Full Description (id-ID), F-Droid Short Description (id-ID), F-Droid Title (id-ID): Nido - Nice Downloader (+8 more)

### Community 14 - "Indonesian Error Mapper"
Cohesion: 0.21
Nodes (8): IndonesianErrorMapper, UserFacingError, ErrorAction, NONE, OPEN_ADVANCED, RETRY, UPDATE_ENGINE, IndonesianErrorMapperTest

### Community 15 - "Queue ViewModel Controls"
Cohesion: 0.18
Nodes (4): QueueViewModel, NidoApp(), openMediaUri(), shareMediaUri()

### Community 16 - "PRD & Tech Spec Overview"
Cohesion: 0.21
Nodes (11): FR-05: Antrean batch, FR-11: Mode lanjutan (tersembunyi), PRD — Nido (Nice Downloader), Persona: Dimas (Content Creator / Archivist), Tech Spec — Nido (Nice Downloader) v1.0, Modul 6: Testing & Verifikasi (T-21–T-22), MVP v1.0 Task List (22 Tasks, 6 Modules), Task Index — Nido (Nice Downloader) (+3 more)

### Community 17 - "Duration, Size & Date Formatters"
Cohesion: 0.16
Nodes (5): Formatters, QueueItemCard(), QueueScreen(), SettingsScreen(), SettingsSectionCard()

### Community 18 - "Nido SVG Logo & Brand Palette"
Cohesion: 0.26
Nodes (13): Accessible Image Role (role="img", aria-label="Nido logo"), Warm Coral (#FF7A59) Baseline Accent Fill, Dark Pine (#00201A) Arrow Fill, Deep Teal (#006B5E) Backdrop Fill, Mint Aqua (#A7F0DD) Circle Badge Fill, Downward Download Arrow Path Glyph (#00201A), Horizontal Baseline Bar (x=38.5, y=70, 31x6.8, rx=3.4, #FF7A59), Download Iconography (Downward Arrow over Horizontal Bar) (+5 more)

### Community 19 - "Engine Integration Architecture"
Cohesion: 0.17
Nodes (10): FR-04: Progres unduhan, FR-09: Update engine yt-dlp, DownloadForegroundService, NidoAppContainer (Manual DI), YoutubeDlAndroidEngine, Modul 2: Core Engine, Error Mapper & Penyimpanan (T-07–T-11), Modul 3: Antrean & Foreground Service (T-12–T-14), CPython (PSF-2.0), FFmpeg (GPL-3.0-or-later) & aria2 (GPL-2.0-or-later) (+2 more)

### Community 20 - "Media Preview & History Specs"
Cohesion: 0.18
Nodes (12): FR-02: Pratinjau media, FR-07: Riwayat, download_history (Room Table), download_queue (Room Table), DownloadScreen (Unduh), HistoryScreen (Riwayat), MediaEngine Contract, QueueScreen (Antrean) (+4 more)

### Community 24 - "MediaEngine Interface & Results"
Cohesion: 0.33
Nodes (7): EngineDownloadParams, EngineDownloadResult, Error, Stopped, Success, EngineProgress, MediaEngine

### Community 27 - "History Status & Queue Map"
Cohesion: 0.18
Nodes (3): HistoryStatus, COMPLETED, FAILED

### Community 31 - "Cookies & Private Storage Threat Model"
Cohesion: 0.25
Nodes (9): AdvancedOptions (ModalBottomSheet), CookiesStore, DebugLogStore, SecretRedactor, A1: User Cookies (cookies.txt), A2: App-Private Storage & Database, S3: Local Storage, Cookies, Logs & Persistence, W2: Path Traversal & Symlink Escape Prevention (+1 more)

### Community 32 - "Download Presets & Preview Model"
Cohesion: 0.31
Nodes (7): DownloadPreset, AUDIO_MP3, BEST_VIDEO, DATA_SAVER, NO_WATERMARK, MediaPreview, DownloadUiState

### Community 34 - "URL Entry Points & Threat Surface"
Cohesion: 0.25
Nodes (8): FR-01: Terima link via Share & Paste, UrlValidator & PlatformDetector, P1: Remote Media Platform / Link Sender, P2: Other Local Android App / Clipboard Writer, P3: Device Owner / Nido User, S1: Android Entry Points, Intents & IPC, S4: Background Queue Service & Notifications, W4: Exported-Component & PendingIntent Authority

### Community 35 - "Queue, Storage & Error Specs"
Cohesion: 0.25
Nodes (8): FR-06: Jeda / Lanjut / Batal / Ulang, FR-08: Folder penyimpanan, FR-10: Penanganan error, DownloadQueueManager, FilenameSanitizer, IndonesianErrorMapper, MediaOutputPublisher, Scoped Storage & SAF Output

### Community 40 - "Preset Mapping & CLI Security"
Cohesion: 0.29
Nodes (7): FR-03: Preset unduhan, Persona: Rani (Casual Social Media User), Preset to yt-dlp Argument Mapping, YtDlpRequestBuilder, A3: User Device Integrity & Public Files, S2: Media Engine & CLI Invocation, W1: Command/Flag Injection Prevention

### Community 41 - "Queue Task Status Enum"
Cohesion: 0.29
Nodes (7): QueueStatus, CANCELLED, COMPLETED, FAILED, PAUSED, QUEUED, RUNNING

### Community 44 - "Bottom Navigation Tabs Enum"
Cohesion: 0.40
Nodes (4): NidoTab, DOWNLOAD, HISTORY, QUEUE

### Community 45 - "Design System & Typography Spec"
Cohesion: 0.50
Nodes (4): Modul 0: Setup & Design System (T-01–T-03), Plus Jakarta Sans Typography, 3-Tab Bottom Navigation (Unduh, Antrean, Riwayat), Plus Jakarta Sans (SIL OFL 1.1)

### Community 47 - "Privacy & Backup Invariants"
Cohesion: 0.67
Nodes (3): 100% On-Device Privacy & Security Guarantees, Threat Model: Nido (Nice Downloader), Global Invariants (G1: Zero Trackers/Ads, G2: Backup Exclusion)

## Knowledge Gaps
- **62 isolated node(s):** `Success`, `Stopped`, `Error`, `YOUTUBE`, `TIKTOK` (+57 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 257 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **23 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `DownloadPreset` connect `Download Presets & Preview Model` to `Room DAOs & Queue Control`, `Platform Detection & Redaction`, `Cookies Storage & Hashing`, `User Preferences DataStore`, `Settings & Advanced Options UI`, `History Screen UI`, `Download Screen & Options UI`, `yt-dlp Request Builder`, `History ViewModel & Search`, `YoutubeDlAndroidEngine Implementation`, `MediaEngine Interface & Results`, `Engine Format Options & aria2c`, `History Status & Queue Map`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `DownloadQueueManager` (e.g. with `.`cancel cleans up partial staging directory`()` and `.`failure of one item does not stop remaining queue`()`) actually correct?**
  _`DownloadQueueManager` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Success`, `Stopped`, `Error` to the rest of the system?**
  _62 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Room DAOs & Queue Control` be split into smaller, more focused modules?**
  _Cohesion score 0.05972288580984233 - nodes in this community are weakly interconnected._
- **Why does `DownloadQueueManager` connect `Room DAOs & Queue Control` to `Platform Detection & Redaction`, `Cookies Storage & Hashing`, `Navigation Shell & Badges`, `History ViewModel & Search`, `Queue ViewModel Controls`, `Service & DI Container Wiring`, `Download Foreground Service`, `MediaEngine Interface & Results`, `DebugLogStore Ring Buffer`, `History Status & Queue Map`, `Download Notifications Builder`, `Room Database Factory`?**
  _High betweenness centrality (0.063) - this node is a cross-community bridge._
- **Should `Platform Detection & Redaction` be split into smaller, more focused modules?**
  _Cohesion score 0.05442428730099963 - nodes in this community are weakly interconnected._
- **Why does `Platform` connect `Platform Detection & Redaction` to `Room DAOs & Queue Control`, `History Screen UI`, `yt-dlp Request Builder`, `MediaEngine Interface & Results`, `Engine Format Options & aria2c`, `History Status & Queue Map`, `Download Presets & Preview Model`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._