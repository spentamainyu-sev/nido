# Threat model: Nido (Nice Downloader)
<!-- threat-model-format: 1 -->

## System
Nido is an open-source (GPL-3.0) Android media downloader (`id.nido.downloader`, minSdk 26, targetSdk 35) built with Kotlin and Jetpack Compose. It runs 100% on-device with no backend server, accounts, ads, or analytics SDKs, embedding `yt-dlp`, `FFmpeg`, and `aria2c` via `io.github.junkfood02.youtubedl-android:0.18.1`. Distribution targets GitHub Releases (`arm64-v8a` + `universal` APKs) and F-Droid `(assumed)`. Tests (`app/src/test/**`) and planning docs (`.agents/**`) do not ship.

## Principals
- P1 Remote media platform / link sender: supplies URLs, media metadata JSON, HTTP redirects, media filenames, and subtitle payloads (including malicious or crafted links/responses). Trusted for: nothing.
- P2 Another local Android app / clipboard writer: can invoke exported `MainActivity` via `ACTION_SEND` (`text/plain`), read public `Download/Nido` (per Android storage rules), or hold text in the system clipboard. Trusted for: nothing.
- P3 Device owner / Nido user: chooses URLs, presets, SAF output folder, `cookies.txt` file, subtitle language, and engine updates. Trusted for: their own account cookies and chosen public folder; not expected to trigger arbitrary command execution or leak local cookies externally `(assumed)`.
- P4 GitHub Actions / release pipeline contributor: commits code/tags that trigger `.github/workflows/release.yml`. Trusted for: reviewed code on protected release tags `(assumed)`.

## Assets
- A1 User cookies (`filesDir/cookies/cookies.txt`): session credentials for third-party platforms; exposure lets an attacker hijack the user's platform accounts.
- A2 App-private storage & database (`nido_work/`, `logs/`, Room DB, DataStore): local history, URLs (potentially containing signed/private tokens), and runtime files.
- A3 User device integrity & public files: arbitrary file overwrite, path traversal outside `Download/Nido` or chosen SAF tree, or malicious CLI flag/command injection into `yt-dlp`/`ffmpeg`/`aria2c`.
- A4 Release APK integrity & signing keys: compromised CI build or unverified `yt-dlp` engine update yields code execution on user devices.

## Wanted
- W1 Command/flag injection or option smuggling into `yt-dlp`, `ffmpeg`, or `aria2c` via URL, share text, metadata, format ID, or subtitle language. Where: S1, S2. Why: untrusted link senders or crafted inputs must not execute arbitrary flags or access local files `(assumed)`.
- W2 Path traversal, symlink/TOCTOU escape, or unsafe file publishing/deletion outside intended staging, `Download/Nido`, or chosen SAF folder. Where: S2, S3. Why: remote filenames or task paths must not overwrite or delete arbitrary files `(assumed)`.
- W3 Local credential/secret leakage (`cookies.txt`, auth headers, URL tokens) through backups, logs, exported components, `FileProvider`, or clipboard/notifications. Where: S1, S3, S4. Why: `cookies.txt` holds user account credentials `(assumed)`.
- W4 Exported-component, `PendingIntent`, or `Intent` authority confusion allowing another local app to cancel/trigger unintended operations or access private files. Where: S1, S4. Why: other installed apps are untrusted peers `(assumed)`.
- W5 Supply-chain, CI release workflow, or in-app updater integrity gaps allowing untrusted code into release APKs or engine binaries. Where: S2, S5. Why: releases and `yt-dlp` updates execute code on user devices `(assumed)`.

## Not wanted
*(Empty for initial draft — owners have not yet recorded closed/accepted risk items.)*

## Validation
- V1 Every finding names the untrusted principal, entry point, exact source file/lines, crossed trust boundary, and concrete harm.
- V2 Findings are verified by source inspection (read-only unit review); deployment facts not visible in source (GitHub branch protection, signing secrets, Android manifest merge / OS runtime policy) must be flagged as unresolved facts for the owners.

## Surfaces
### S1 Android Entry Points, Intents & IPC
- paths: `app/src/main/AndroidManifest.xml`, `app/src/main/java/id/nido/downloader/MainActivity.kt`, `app/src/main/java/id/nido/downloader/ui/navigation/NidoApp.kt`, `app/src/main/java/id/nido/downloader/feature/download/**`, `app/src/main/res/xml/file_paths.xml`
- reached by: P1, P2, P3
- input: `ACTION_SEND` `text/plain` intent extras, `EXTRA_OPEN_TAB`, clipboard text on `ON_RESUME`, user-entered URLs, `cookies.txt` document URI, `ACTION_VIEW`/`ACTION_SEND` output intents
- invariants:
  - I1 `DownloadForegroundService` is not exported (`android:exported="false"`). Enforced: `app/src/main/AndroidManifest.xml`.
  - I2 `FileProvider` is not exported and only grants temporary URI permissions. Enforced: `app/src/main/AndroidManifest.xml`.
  - I3 Incoming URLs are restricted to `http`/`https` schemes with a non-empty dotted host. Enforced: `app/src/main/java/id/nido/downloader/core/util/UrlUtils.kt` `UrlValidator.isValidHttpUrl`.
- sinks: `DownloadViewModel.applyExternalUrl`, `DownloadViewModel.importCookiesFile`, `openMediaUri`, `shareMediaUri`

### S2 Media Engine & CLI Invocation
- paths: `app/src/main/java/id/nido/downloader/core/engine/**`
- reached by: P1, P2, P3
- input: URLs, `AdvancedOptions` (`selectedFormatId`, `subtitleLanguage`, `useLocalCookies`, `useAria2c`), `cookiesFile`, remote metadata/output from `yt-dlp`
- invariants:
  - I4 Manual format IDs are stripped to `[A-Za-z0-9-_.]` before building `-f`. Enforced: `app/src/main/java/id/nido/downloader/core/engine/YtDlpRequestBuilder.kt` `resolveFormatSelector`.
  - I5 `--cookies` is only added when `useLocalCookies` is true and the private file exists and is non-empty. Enforced: `app/src/main/java/id/nido/downloader/core/engine/YtDlpRequestBuilder.kt` `buildDownloadSpec`.
- sinks: `YoutubeDL.getInstance().getInfo`, `YoutubeDL.getInstance().execute`, `YoutubeDL.getInstance().updateYoutubeDL`, `findDownloadedFile`

### S3 Local Storage, Cookies, Logs & Persistence
- paths: `app/src/main/java/id/nido/downloader/core/storage/**`, `app/src/main/java/id/nido/downloader/core/logging/**`, `app/src/main/java/id/nido/downloader/data/**`, `app/src/main/res/xml/data_extraction_rules.xml`
- reached by: P1, P3
- input: staging filenames from `yt-dlp`, SAF tree URI, `cookies.txt` content URI, raw error strings and URLs logged to `DebugLogStore`, Room search queries
- invariants:
  - I6 `FilenameSanitizer.sanitize` strips control/illegal characters and `..` and bounds length to 110 characters. Enforced: `app/src/main/java/id/nido/downloader/core/storage/FilenameSanitizer.kt` `sanitize`.
  - I7 `cookies.txt` is stored inside `filesDir/cookies/` with owner-only permissions (`0600`). Enforced: `app/src/main/java/id/nido/downloader/core/storage/CookiesStore.kt` `importFromUri`.
  - I8 Cloud backups are disabled (`android:allowBackup="false"` and `data_extraction_rules.xml` excludes all domains from cloud backup and `cookies/` + `logs/` from device transfer). Enforced: `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/data_extraction_rules.xml`.
- sinks: `AndroidMediaOutputPublisher.publish`, `AndroidMediaOutputPublisher.deleteOutput`, `CookiesStore.importFromUri`, `DebugLogStore.log`, Room `QueueDao`/`HistoryDao`

### S4 Background Queue Service & Notifications
- paths: `app/src/main/java/id/nido/downloader/service/**`, `app/src/main/java/id/nido/downloader/feature/queue/**`, `app/src/main/java/id/nido/downloader/feature/history/**`, `app/src/main/java/id/nido/downloader/feature/settings/**`
- reached by: P1, P2, P3
- input: queued URLs, service action intents, history search query, task IDs, engine update trigger
- invariants:
  - I9 Notification `PendingIntent`s use `FLAG_IMMUTABLE`. Enforced: `app/src/main/java/id/nido/downloader/service/DownloadNotifications.kt`.
  - I10 Concurrent downloads are capped between `1` and `3`. Enforced: `app/src/main/java/id/nido/downloader/data/prefs/UserPreferencesRepository.kt` `setMaxConcurrentDownloads`, `app/src/main/java/id/nido/downloader/service/DownloadQueueManager.kt` `triggerProcessing`.
- sinks: `DownloadQueueManager.executeTask`, `cleanStagingDir`, `DownloadNotifications.showCompletedNotification`, `SettingsScreen` log copy/share

### S5 Build, Dependencies & Release Pipeline
- paths: `.github/workflows/release.yml`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/proguard-rules.pro`
- reached by: P4
- input: Git tags (`v*`), GitHub Actions secrets, Maven repositories (`google()`, `mavenCentral()`)
- invariants:
  - I11 Dependency resolution uses `FAIL_ON_PROJECT_REPOS` with official Google/Maven Central repositories only (no ads/tracker/Play Services dependencies). Enforced: `settings.gradle.kts`, `gradle/libs.versions.toml`.
- sinks: GitHub Releases publication, APK signing, `sha256sum` generation

## Global invariants
- G1 No account backend, ads, analytics, or third-party telemetry SDKs are included in the app. Enforced: `app/build.gradle.kts`, `gradle/libs.versions.toml`.
- G2 `allowBackup="false"` and `data_extraction_rules.xml` prevent cloud backup of cookies, logs, and local DBs. Enforced: `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/data_extraction_rules.xml`.
