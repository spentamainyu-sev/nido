package id.nido.downloader.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.ui.theme.NidoThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nidoDataStore: DataStore<Preferences> by preferencesDataStore(name = "nido_preferences")

data class UserPreferences(
    val defaultPreset: DownloadPreset = DownloadPreset.BEST_VIDEO,
    val maxConcurrentDownloads: Int = 1,
    val customOutputTreeUri: String? = null,
    val customOutputDisplayName: String? = null,
    val usePlatformSubfolders: Boolean = false,
    val useDynamicColor: Boolean = true,
    val themePreference: NidoThemePreference = NidoThemePreference.SYSTEM,
    val lastDismissedClipboardUrl: String? = null,
    val engineVersion: String = "Belum dimuat",
    val lastEngineUpdateEpochMs: Long = 0L,
    val hasCookiesFile: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_PRESET = stringPreferencesKey("default_preset")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent_downloads")
        val CUSTOM_OUTPUT_URI = stringPreferencesKey("custom_output_tree_uri")
        val CUSTOM_OUTPUT_NAME = stringPreferencesKey("custom_output_display_name")
        val PLATFORM_SUBFOLDERS = booleanPreferencesKey("use_platform_subfolders")
        val DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val DISMISSED_CLIPBOARD = stringPreferencesKey("last_dismissed_clipboard_url")
        val ENGINE_VERSION = stringPreferencesKey("engine_version")
        val ENGINE_UPDATED_AT = longPreferencesKey("last_engine_update_epoch_ms")
        val HAS_COOKIES = booleanPreferencesKey("has_cookies_file")
    }

    val preferences: Flow<UserPreferences> = context.nidoDataStore.data.map { prefs ->
        val preset = prefs[Keys.DEFAULT_PRESET]?.let {
            runCatching { DownloadPreset.valueOf(it) }.getOrNull()
        } ?: DownloadPreset.BEST_VIDEO
        val theme = prefs[Keys.THEME_PREFERENCE]?.let {
            runCatching { NidoThemePreference.valueOf(it) }.getOrNull()
        } ?: NidoThemePreference.SYSTEM
        val concurrent = (prefs[Keys.MAX_CONCURRENT] ?: 1).coerceIn(1, 3)

        UserPreferences(
            defaultPreset = preset,
            maxConcurrentDownloads = concurrent,
            customOutputTreeUri = prefs[Keys.CUSTOM_OUTPUT_URI],
            customOutputDisplayName = prefs[Keys.CUSTOM_OUTPUT_NAME],
            usePlatformSubfolders = prefs[Keys.PLATFORM_SUBFOLDERS] ?: false,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            themePreference = theme,
            lastDismissedClipboardUrl = prefs[Keys.DISMISSED_CLIPBOARD],
            engineVersion = prefs[Keys.ENGINE_VERSION] ?: "Belum dimuat",
            lastEngineUpdateEpochMs = prefs[Keys.ENGINE_UPDATED_AT] ?: 0L,
            hasCookiesFile = prefs[Keys.HAS_COOKIES] ?: false
        )
    }

    suspend fun setDefaultPreset(preset: DownloadPreset) {
        context.nidoDataStore.edit { it[Keys.DEFAULT_PRESET] = preset.name }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        context.nidoDataStore.edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 3) }
    }

    suspend fun setCustomOutputFolder(treeUri: String?, displayName: String?) {
        context.nidoDataStore.edit {
            if (treeUri.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_OUTPUT_URI)
                it.remove(Keys.CUSTOM_OUTPUT_NAME)
            } else {
                it[Keys.CUSTOM_OUTPUT_URI] = treeUri
                it[Keys.CUSTOM_OUTPUT_NAME] = displayName ?: "Folder pilihan"
            }
        }
    }

    suspend fun setUsePlatformSubfolders(enabled: Boolean) {
        context.nidoDataStore.edit { it[Keys.PLATFORM_SUBFOLDERS] = enabled }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.nidoDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setThemePreference(preference: NidoThemePreference) {
        context.nidoDataStore.edit { it[Keys.THEME_PREFERENCE] = preference.name }
    }

    suspend fun setLastDismissedClipboardUrl(url: String?) {
        context.nidoDataStore.edit {
            if (url.isNullOrBlank()) it.remove(Keys.DISMISSED_CLIPBOARD)
            else it[Keys.DISMISSED_CLIPBOARD] = url
        }
    }

    suspend fun setEngineVersion(version: String, updatedAtEpochMs: Long = System.currentTimeMillis()) {
        context.nidoDataStore.edit {
            it[Keys.ENGINE_VERSION] = version
            if (updatedAtEpochMs > 0L) {
                it[Keys.ENGINE_UPDATED_AT] = updatedAtEpochMs
            }
        }
    }

    suspend fun setHasCookiesFile(hasCookies: Boolean) {
        context.nidoDataStore.edit { it[Keys.HAS_COOKIES] = hasCookies }
    }
}
