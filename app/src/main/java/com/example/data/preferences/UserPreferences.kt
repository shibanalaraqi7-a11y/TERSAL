package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tirsal_prefs")

data class AppSettingsState(
    val activeAccountId: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val globalStealthRead: Boolean = false,
    val hideLockScreenPreview: Boolean = true,
    val keepArchivedMuted: Boolean = true,
    val notificationTone: String = "ندى",
    val vibrationPattern: String = "افتراضي",
    val badgeColorName: String = "زمردي",
    val defaultWallpaperId: String = "emerald_dunes",
    val customDefaultWallpaperUri: String? = null
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_ACCOUNT_ID = stringPreferencesKey("active_account_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLOBAL_STEALTH_READ = booleanPreferencesKey("global_stealth_read")
        val HIDE_LOCK_PREVIEW = booleanPreferencesKey("hide_lock_preview")
        val KEEP_ARCHIVED_MUTED = booleanPreferencesKey("keep_archived_muted")
        val NOTIFICATION_TONE = stringPreferencesKey("notification_tone")
        val VIBRATION_PATTERN = stringPreferencesKey("vibration_pattern")
        val BADGE_COLOR = stringPreferencesKey("badge_color")
        val DEFAULT_WALLPAPER = stringPreferencesKey("default_wallpaper")
        val CUSTOM_DEFAULT_WALLPAPER_URI = stringPreferencesKey("custom_default_wallpaper_uri")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = enumValues<ThemeMode>().firstOrNull { it.name == themeStr } ?: ThemeMode.SYSTEM
        AppSettingsState(
            activeAccountId = prefs[Keys.ACTIVE_ACCOUNT_ID],
            themeMode = themeMode,
            globalStealthRead = prefs[Keys.GLOBAL_STEALTH_READ] ?: false,
            hideLockScreenPreview = prefs[Keys.HIDE_LOCK_PREVIEW] ?: true,
            keepArchivedMuted = prefs[Keys.KEEP_ARCHIVED_MUTED] ?: true,
            notificationTone = prefs[Keys.NOTIFICATION_TONE] ?: "ندى",
            vibrationPattern = prefs[Keys.VIBRATION_PATTERN] ?: "افتراضي",
            badgeColorName = prefs[Keys.BADGE_COLOR] ?: "زمردي",
            defaultWallpaperId = prefs[Keys.DEFAULT_WALLPAPER] ?: "emerald_dunes",
            customDefaultWallpaperUri = prefs[Keys.CUSTOM_DEFAULT_WALLPAPER_URI]
        )
    }

    suspend fun setActiveAccountId(accountId: String?) {
        context.dataStore.edit { prefs ->
            if (accountId == null) prefs.remove(Keys.ACTIVE_ACCOUNT_ID)
            else prefs[Keys.ACTIVE_ACCOUNT_ID] = accountId
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setGlobalStealthRead(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLOBAL_STEALTH_READ] = enabled }
    }

    suspend fun setHideLockScreenPreview(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_LOCK_PREVIEW] = enabled }
    }

    suspend fun setKeepArchivedMuted(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_ARCHIVED_MUTED] = enabled }
    }

    suspend fun setNotificationTone(tone: String) {
        context.dataStore.edit { it[Keys.NOTIFICATION_TONE] = tone }
    }

    suspend fun setVibrationPattern(pattern: String) {
        context.dataStore.edit { it[Keys.VIBRATION_PATTERN] = pattern }
    }

    suspend fun setBadgeColor(colorName: String) {
        context.dataStore.edit { it[Keys.BADGE_COLOR] = colorName }
    }

    suspend fun setDefaultWallpaper(wallpaperId: String, customUri: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_WALLPAPER] = wallpaperId
            if (customUri != null) prefs[Keys.CUSTOM_DEFAULT_WALLPAPER_URI] = customUri
            else prefs.remove(Keys.CUSTOM_DEFAULT_WALLPAPER_URI)
        }
    }
}
