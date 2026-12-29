---
type: "query"
date: "2026-12-29T13:10:42.605912+00:00"
question: "Why does DownloadPreset connect 13 different communities across UI, Room, engine, dan preferences?"
contributor: "graphify"
outcome: "useful"
source_nodes: ["DownloadPreset", "DownloadViewModel", "DownloadQueueManager", "YtDlpRequestBuilder", "YoutubeDlAndroidEngine", "UserPreferencesRepository"]
---

# Q: Why does DownloadPreset connect 13 different communities across UI, Room, engine, dan preferences?

## Answer

DownloadPreset (app/src/main/java/id/nido/downloader/core/model/NidoModels.kt:L14) is Nido's central domain enum (BEST_VIDEO, DATA_SAVER, AUDIO_MP3, NO_WATERMARK) with 35 edges spanning 14 total communities (its own plus 13 neighbors): (1) UI & State: DownloadScreen.kt (MediaPreviewCard, PresetCard), DownloadUiState.kt, DownloadViewModel.selectPreset(), QueueScreen.kt, SettingsScreen.kt, SettingsViewModel.setDefaultPreset(); (2) Persistence & Preferences: NidoEntities.kt (DownloadQueueEntity/DownloadHistoryEntity default preset), UserPreferencesRepository (UserPreferences.defaultPreset, setDefaultPreset()); (3) Queue & Engine: DownloadQueueManager (enqueueFromPreview, enqueueBatchUrls, recordFailure), MediaEngine.EngineDownloadParams, YoutubeDlAndroidEngine.estimateSizes(), YtDlpRequestBuilder (buildDownloadSpec, resolveFormatSelector); (4) Tests: SecurityRegressionTest.kt, YtDlpRequestBuilderTest.kt, DownloadQueueManagerTest.kt. Some cross-community labels reflect unrelated co-clustered nodes (e.g. DownloadViewModel.kt in Cookies Storage & Hashing, QueueScreen.kt in History Screen UI, SettingsViewModel.kt in History ViewModel & Search, UserPreferences & tests in Platform Detection & Redaction). Bypass check via rg confirmed zero hardcoded bypasses outside connected files.

## Outcome

- Signal: useful

## Source Nodes

- DownloadPreset
- DownloadViewModel
- DownloadQueueManager
- YtDlpRequestBuilder
- YoutubeDlAndroidEngine
- UserPreferencesRepository