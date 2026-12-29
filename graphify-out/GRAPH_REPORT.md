# Graph Report - nido  (2026-12-29)

## Corpus Check
- 23 files · ~37,385 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 1003 nodes · 2140 edges · 47 communities (27 shown, 20 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 34 edges (avg confidence: 0.9)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Cookies Storage & Hashing
- yt-dlp Request Builder
- Cookies Storage & Hashing
- Room DAOs & Queue Control
- Verified PGP yt-dlp Updater
- User Preferences DataStore
- GitHub Actions Release Pipeline
- History Screen UI
- Settings & Advanced Options UI
- User Preferences DataStore
- Navigation Shell & Badges
- Room DAOs & Queue Control
- DebugLogStore Ring Buffer
- Shared Compose UI Components
- Room DAOs & Queue Control
- Room DAOs & Queue Control
- History ViewModel & Search
- Release Security & Verification Docs
- Room DAOs & Queue Control
- Room Database Factory
- Download Notifications Builder
- PRD & Tech Spec Overview
- Platform Detection & Redaction
- Nido SVG Logo & Brand Palette
- Engine Integration Architecture
- Media Preview & History Specs
- Platform Detection & Redaction
- Cookies Storage & Hashing
- Cookies & Private Storage Threat Model
- URL Entry Points & Threat Surface
- Queue, Storage & Error Specs
- Download Foreground Service
- NidoApplication & Coil Loader
- Preset Mapping & CLI Security
- Queue Task Status Enum
- Platform Detection & Redaction
- Design Dimensions & Motion
- Design System & Typography Spec
- Privacy & Backup Invariants

## God Nodes (most connected - your core abstractions)
1. `DownloadQueueManager` - 40 edges
2. `DownloadViewModel` - 38 edges
3. `Platform` - 35 edges
4. `DownloadPreset` - 35 edges
5. `AdvancedOptions` - 32 edges
6. `DownloadQueueEntity` - 31 edges
7. `ClipRange` - 29 edges
8. `Formatters` - 23 edges
9. `DownloadHistoryEntity` - 23 edges
10. `FakeQueueDao` - 23 edges

## Surprising Connections (you probably didn't know these)
- `Release APK Variants (arm64-v8a, armeabi-v7a, x86_64, universal)` --semantically_similar_to--> `APK ABI Splits & Release Workflow`  [INFERRED] [semantically similar]
  README.md → .agents/2-TECH-SPEC.md
- `Indonesian Non-Technical Surface Copy Rule` --semantically_similar_to--> `FR-11: Mode lanjutan (tersembunyi)`  [INFERRED] [semantically similar]
  DESIGN.md → .agents/1-PRD.md
- `AndroidX / Compose / Room / DataStore / Kotlin / Coil (Apache-2.0)` --references--> `Tech Spec — Nido (Nice Downloader) v1.0`  [INFERRED]
  THIRD_PARTY_NOTICES.md → .agents/2-TECH-SPEC.md
- `youtubedl-android (GPL-3.0)` --references--> `YoutubeDlAndroidEngine`  [INFERRED]
  THIRD_PARTY_NOTICES.md → .agents/2-TECH-SPEC.md
- `S4: Background Queue Service & Notifications` --references--> `DownloadQueueManager`  [EXTRACTED]
  THREAT-MODEL.md → .agents/2-TECH-SPEC.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Local Credential & Secret Protection Boundary** — threat_model_asset_a1, threat_model_wanted_w3, agents_2_tech_spec_cookies_store, agents_2_tech_spec_debug_log_store, agents_review_secret_redactor, threat_model_global_invariants [EXTRACTED 1.00]
- **Quick Download Flow (<=3 Taps from Share)** — agents_1_prd_fr_01, agents_1_prd_fr_02, agents_1_prd_fr_03, agents_1_prd_fr_04, agents_2_tech_spec_url_validator, agents_2_tech_spec_download_screen, agents_2_tech_spec_preset_mapping, agents_2_tech_spec_download_foreground_service [EXTRACTED 1.00]
- **Verified In-App yt-dlp Update Security Chain** — agents_1_prd_fr_09, agents_review_verified_ytdlp_updater, agents_review_finding_f_ce2b58097e, third_party_notices_bouncycastle, threat_model_wanted_w5 [EXTRACTED 1.00]

## Communities (47 total, 20 thin omitted)

### Community 0 - "Cookies Storage & Hashing"
Cohesion: 0.06
Nodes (17): UserFacingError, ClipRange, MediaFormatOption, MediaPreview, Formatters, AdvancedOptionsSheet(), ClipRangeCard(), ClipboardBanner() (+9 more)

### Community 1 - "yt-dlp Request Builder"
Cohesion: 0.06
Nodes (17): EngineDownloadParams, EngineDownloadResult, Error, Stopped, Success, EngineProgress, YoutubeDlAndroidEngine, ParsedFfmpegProgress (+9 more)

### Community 2 - "Cookies Storage & Hashing"
Cohesion: 0.06
Nodes (11): IndonesianErrorMapper, ErrorAction, NONE, OPEN_ADVANCED, RETRY, UPDATE_ENGINE, PlatformDetector, UrlValidator (+3 more)

### Community 3 - "Room DAOs & Queue Control"
Cohesion: 0.06
Nodes (5): DownloadQueueManagerTest, FakeHistoryDao, FakeMediaEngine, FakeOutputPublisher, FakeQueueDao

### Community 4 - "Verified PGP yt-dlp Updater"
Cohesion: 0.07
Nodes (3): VerifiedYtDlpUpdater, YtDlpVerifier, VerifiedYtDlpUpdaterTest

### Community 5 - "User Preferences DataStore"
Cohesion: 0.05
Nodes (8): MainActivity, Factory, NidoTab, DOWNLOAD, HISTORY, QUEUE, NidoSemanticColors, NidoTheme()

### Community 6 - "GitHub Actions Release Pipeline"
Cohesion: 0.05
Nodes (44): environment, needs, runs-on, steps, KEY_ALIAS, KEY_PASS, KEYSTORE_B64, KEYSTORE_PASS (+36 more)

### Community 7 - "History Screen UI"
Cohesion: 0.07
Nodes (4): HistoryItemCard(), HistoryScreen(), QueueItemCard(), QueueScreen()

### Community 9 - "User Preferences DataStore"
Cohesion: 0.06
Nodes (8): MediaEngine, UserPreferencesRepository, Keys, SettingsViewModel, NidoThemePreference, DARK, LIGHT, SYSTEM

### Community 11 - "Navigation Shell & Badges"
Cohesion: 0.07
Nodes (3): NidoApp(), openMediaUri(), shareMediaUri()

### Community 14 - "Shared Compose UI Components"
Cohesion: 0.16
Nodes (4): AdaptiveContainer(), EmptyStateCard(), ErrorBannerCard(), StatusBadge()

### Community 16 - "Room DAOs & Queue Control"
Cohesion: 0.15
Nodes (5): DownloadQueueManager, QueueEvent, Completed, Failed, Idle

### Community 18 - "Release Security & Verification Docs"
Cohesion: 0.12
Nodes (16): APK ABI Splits & Release Workflow, Modul 5: Lisensi, F-Droid Metadata & CI Release (T-20), Security Finding F-ce2b58097e (Resolved), SecurityRegressionTest & VerifiedYtDlpUpdaterTest, VerifiedYtDlpUpdater, F-Droid Full Description (id-ID), F-Droid Short Description (id-ID), F-Droid Title (id-ID): Nido - Nice Downloader (+8 more)

### Community 19 - "Room DAOs & Queue Control"
Cohesion: 0.18
Nodes (5): HistoryStatus, COMPLETED, FAILED, DownloadHistoryEntity, DownloadQueueEntity

### Community 20 - "Room Database Factory"
Cohesion: 0.18
Nodes (3): MediaOutputPublisher, NidoDatabase, NidoAppContainer

### Community 22 - "PRD & Tech Spec Overview"
Cohesion: 0.21
Nodes (11): FR-05: Antrean batch, FR-11: Mode lanjutan (tersembunyi), PRD — Nido (Nice Downloader), Persona: Dimas (Content Creator / Archivist), Tech Spec — Nido (Nice Downloader) v1.0, Modul 6: Testing & Verifikasi (T-21–T-22), MVP v1.0 Task List (22 Tasks, 6 Modules), Task Index — Nido (Nice Downloader) (+3 more)

### Community 23 - "Platform Detection & Redaction"
Cohesion: 0.23
Nodes (9): Platform, FACEBOOK, INSTAGRAM, OTHER, TIKTOK, X, YOUTUBE, PublishedMedia (+1 more)

### Community 24 - "Nido SVG Logo & Brand Palette"
Cohesion: 0.26
Nodes (13): Accessible Image Role (role="img", aria-label="Nido logo"), Warm Coral (#FF7A59) Baseline Accent Fill, Dark Pine (#00201A) Arrow Fill, Deep Teal (#006B5E) Backdrop Fill, Mint Aqua (#A7F0DD) Circle Badge Fill, Downward Download Arrow Path Glyph (#00201A), Horizontal Baseline Bar (x=38.5, y=70, 31x6.8, rx=3.4, #FF7A59), Download Iconography (Downward Arrow over Horizontal Bar) (+5 more)

### Community 25 - "Engine Integration Architecture"
Cohesion: 0.17
Nodes (10): FR-04: Progres unduhan, FR-09: Update engine yt-dlp, DownloadForegroundService, NidoAppContainer (Manual DI), YoutubeDlAndroidEngine, Modul 2: Core Engine, Error Mapper & Penyimpanan (T-07–T-11), Modul 3: Antrean & Foreground Service (T-12–T-14), CPython (PSF-2.0), FFmpeg (GPL-3.0-or-later) & aria2 (GPL-2.0-or-later) (+2 more)

### Community 26 - "Media Preview & History Specs"
Cohesion: 0.18
Nodes (12): FR-02: Pratinjau media, FR-07: Riwayat, download_history (Room Table), download_queue (Room Table), DownloadScreen (Unduh), HistoryScreen (Riwayat), MediaEngine Contract, QueueScreen (Antrean) (+4 more)

### Community 31 - "Cookies & Private Storage Threat Model"
Cohesion: 0.25
Nodes (9): AdvancedOptions (ModalBottomSheet), CookiesStore, DebugLogStore, SecretRedactor, A1: User Cookies (cookies.txt), A2: App-Private Storage & Database, S3: Local Storage, Cookies, Logs & Persistence, W2: Path Traversal & Symlink Escape Prevention (+1 more)

### Community 32 - "URL Entry Points & Threat Surface"
Cohesion: 0.25
Nodes (8): FR-01: Terima link via Share & Paste, UrlValidator & PlatformDetector, P1: Remote Media Platform / Link Sender, P2: Other Local Android App / Clipboard Writer, P3: Device Owner / Nido User, S1: Android Entry Points, Intents & IPC, S4: Background Queue Service & Notifications, W4: Exported-Component & PendingIntent Authority

### Community 33 - "Queue, Storage & Error Specs"
Cohesion: 0.25
Nodes (8): FR-06: Jeda / Lanjut / Batal / Ulang, FR-08: Folder penyimpanan, FR-10: Penanganan error, DownloadQueueManager, FilenameSanitizer, IndonesianErrorMapper, MediaOutputPublisher, Scoped Storage & SAF Output

### Community 37 - "Preset Mapping & CLI Security"
Cohesion: 0.29
Nodes (7): FR-03: Preset unduhan, Persona: Rani (Casual Social Media User), Preset to yt-dlp Argument Mapping, YtDlpRequestBuilder, A3: User Device Integrity & Public Files, S2: Media Engine & CLI Invocation, W1: Command/Flag Injection Prevention

### Community 38 - "Queue Task Status Enum"
Cohesion: 0.29
Nodes (7): QueueStatus, CANCELLED, COMPLETED, FAILED, PAUSED, QUEUED, RUNNING

### Community 41 - "Design System & Typography Spec"
Cohesion: 0.50
Nodes (4): Modul 0: Setup & Design System (T-01–T-03), Plus Jakarta Sans Typography, 3-Tab Bottom Navigation (Unduh, Antrean, Riwayat), Plus Jakarta Sans (SIL OFL 1.1)

### Community 43 - "Privacy & Backup Invariants"
Cohesion: 0.67
Nodes (3): 100% On-Device Privacy & Security Guarantees, Threat Model: Nido (Nice Downloader), Global Invariants (G1: Zero Trackers/Ads, G2: Backup Exclusion)

## Knowledge Gaps
- **62 isolated node(s):** `Error`, `Success`, `Stopped`, `DARK`, `LIGHT` (+57 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 289 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **20 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `DownloadQueueManager` connect `Room DAOs & Queue Control` to `Cookies Storage & Hashing`, `Room DAOs & Queue Control`, `Navigation Shell & Badges`, `Room DAOs & Queue Control`, `History ViewModel & Search`, `Room DAOs & Queue Control`, `Room Database Factory`, `Download Notifications Builder`, `Download Foreground Service`?**
  _High betweenness centrality (0.089) - this node is a cross-community bridge._
- **Are the 5 inferred relationships involving `DownloadQueueManager` (e.g. with `.`batch enqueue clears clip range for multi-url batches`()` and `.`cancel cleans up partial staging directory`()`) actually correct?**
  _`DownloadQueueManager` has 5 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Error`, `Success`, `Stopped` to the rest of the system?**
  _62 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Cookies Storage & Hashing` be split into smaller, more focused modules?**
  _Cohesion score 0.0593607305936073 - nodes in this community are weakly interconnected._
- **Why does `Platform` connect `Platform Detection & Redaction` to `Cookies Storage & Hashing`, `yt-dlp Request Builder`, `Cookies Storage & Hashing`, `Room DAOs & Queue Control`, `History Screen UI`, `Room DAOs & Queue Control`, `Room DAOs & Queue Control`, `Platform Detection & Redaction`, `Platform Detection & Redaction`, `Platform Detection & Redaction`?**
  _High betweenness centrality (0.087) - this node is a cross-community bridge._
- **Should `yt-dlp Request Builder` be split into smaller, more focused modules?**
  _Cohesion score 0.056314699792960665 - nodes in this community are weakly interconnected._
- **Why does `DownloadPreset` connect `yt-dlp Request Builder` to `Cookies Storage & Hashing`, `Cookies Storage & Hashing`, `Room DAOs & Queue Control`, `History Screen UI`, `Settings & Advanced Options UI`, `User Preferences DataStore`, `Download Screen & Options UI`, `Room DAOs & Queue Control`, `History ViewModel & Search`, `Room DAOs & Queue Control`, `Platform Detection & Redaction`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._