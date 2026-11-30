package com.example.island.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.island.model.AppLanguage
import com.example.island.model.IslandEventWidthKey
import com.example.island.model.IslandSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dynamic_island_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val IS_ENABLED = booleanPreferencesKey("is_enabled")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val HAS_SELECTED_LANGUAGE = booleanPreferencesKey("has_selected_language")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val PILL_WIDTH = floatPreferencesKey("pill_width_dp")
        val PILL_HEIGHT = floatPreferencesKey("pill_height_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val ISLAND_OPACITY = floatPreferencesKey("island_opacity")
        val HIDE_WHEN_IDLE = booleanPreferencesKey("hide_when_idle")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
        val HIDE_IN_FULLSCREEN_APPS = booleanPreferencesKey("hide_in_fullscreen_apps")
        val SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
        val SWAP_TAP_LONG_PRESS = booleanPreferencesKey("swap_tap_long_press")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val ENABLE_NOTIFICATIONS = booleanPreferencesKey("enable_notifications")
        val AUTO_HIDE_NOTIFICATIONS = booleanPreferencesKey("auto_hide_notifications")
        val NOTIF_AUTO_HIDE_SECONDS = intPreferencesKey("notif_auto_hide_seconds")
        val NOTIF_SHOW_FULL_CONTENT = booleanPreferencesKey("notif_show_full_content")
        val ENABLE_MEDIA = booleanPreferencesKey("enable_media")
        val ENABLE_CALLS = booleanPreferencesKey("enable_calls")
        val ENABLE_SYSTEM_INDICATORS = booleanPreferencesKey("enable_system_indicators")
        val ENABLE_PRIVACY_INDICATORS = booleanPreferencesKey("enable_privacy_indicators")
        val ENABLE_UNLOCK_ANIMATION = booleanPreferencesKey("enable_unlock_animation")
        val ENABLE_EVENT_OUTLINE = booleanPreferencesKey("enable_event_outline")
        val OUTLINE_USE_EVENT_COLOR = booleanPreferencesKey("outline_use_event_color")
        val OUTLINE_CUSTOM_COLOR_ARGB = longPreferencesKey("outline_custom_color_argb")
        val EVENT_OUTLINE_WIDTH_DP = floatPreferencesKey("event_outline_width_dp")
        val ISLAND_SPRINGINESS = floatPreferencesKey("island_springiness")
        val BLACKLISTED_PACKAGES = stringSetPreferencesKey("blacklisted_packages")
        val PRIORITY_PACKAGES = stringSetPreferencesKey("priority_packages")

        val EVENT_WIDTH_KEYS: Map<IslandEventWidthKey, Preferences.Key<Float>> =
            IslandEventWidthKey.entries.associateWith {
                floatPreferencesKey("event_width_${it.storageKey}")
            }
    }

    private fun readSettings(prefs: Preferences): IslandSettings {
        val widths = IslandEventWidthKey.entries.associateWith { entry ->
            val key = Keys.EVENT_WIDTH_KEYS.getValue(entry)
            (prefs[key] ?: entry.defaultWidthDp).coerceIn(entry.minWidthDp, entry.maxWidthDp)
        }
        return IslandSettings(
            isEnabled = prefs[Keys.IS_ENABLED] ?: false,
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            hasSelectedLanguage = prefs[Keys.HAS_SELECTED_LANGUAGE] ?: false,
            offsetXdp = prefs[Keys.OFFSET_X] ?: 0f,
            offsetYdp = prefs[Keys.OFFSET_Y] ?: 6f,
            pillWidthDp = prefs[Keys.PILL_WIDTH] ?: 124f,
            pillHeightDp = prefs[Keys.PILL_HEIGHT] ?: 36f,
            cornerRadiusDp = (prefs[Keys.CORNER_RADIUS] ?: 22f).coerceIn(8f, 32f),
            islandOpacity = (prefs[Keys.ISLAND_OPACITY] ?: 1.0f).coerceIn(0.45f, 1.0f),
            hideWhenIdle = prefs[Keys.HIDE_WHEN_IDLE] ?: false,
            hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: true,
            hideInFullscreenApps = prefs[Keys.HIDE_IN_FULLSCREEN_APPS] ?: true,
            showOnLockScreen = prefs[Keys.SHOW_ON_LOCK_SCREEN] ?: true,
            swapTapAndLongPress = prefs[Keys.SWAP_TAP_LONG_PRESS] ?: false,
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: true,
            enableNotifications = prefs[Keys.ENABLE_NOTIFICATIONS] ?: true,
            autoHideNotifications = prefs[Keys.AUTO_HIDE_NOTIFICATIONS] ?: true,
            notificationAutoHideSeconds = (prefs[Keys.NOTIF_AUTO_HIDE_SECONDS] ?: 6).coerceIn(2, 20),
            notificationShowFullContent = prefs[Keys.NOTIF_SHOW_FULL_CONTENT] ?: true,
            enableMediaPlayer = prefs[Keys.ENABLE_MEDIA] ?: true,
            enableCalls = prefs[Keys.ENABLE_CALLS] ?: true,
            enableSystemIndicators = prefs[Keys.ENABLE_SYSTEM_INDICATORS] ?: true,
            enablePrivacyIndicators = prefs[Keys.ENABLE_PRIVACY_INDICATORS] ?: true,
            enableUnlockAnimation = prefs[Keys.ENABLE_UNLOCK_ANIMATION] ?: true,
            enableEventOutline = prefs[Keys.ENABLE_EVENT_OUTLINE] ?: true,
            outlineUseEventColor = prefs[Keys.OUTLINE_USE_EVENT_COLOR] ?: true,
            outlineCustomColorArgb = prefs[Keys.OUTLINE_CUSTOM_COLOR_ARGB] ?: 0xFF0A84FFL,
            eventOutlineWidthDp = (prefs[Keys.EVENT_OUTLINE_WIDTH_DP] ?: 1.0f).coerceIn(0.5f, 4.0f),
            islandSpringiness = (prefs[Keys.ISLAND_SPRINGINESS] ?: 0.65f).coerceIn(0f, 1f),
            eventWidthsDp = widths,
            blacklistedPackages = prefs[Keys.BLACKLISTED_PACKAGES] ?: emptySet(),
            priorityPackages = prefs[Keys.PRIORITY_PACKAGES] ?: emptySet()
        )
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map(::readSettings)

    suspend fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        context.islandDataStore.edit { prefs ->
            val current = readSettings(prefs)
            val next = transform(current)
            prefs[Keys.IS_ENABLED] = next.isEnabled
            prefs[Keys.APP_LANGUAGE] = next.appLanguage.code
            prefs[Keys.HAS_SELECTED_LANGUAGE] = next.hasSelectedLanguage
            prefs[Keys.OFFSET_X] = next.offsetXdp
            prefs[Keys.OFFSET_Y] = next.offsetYdp
            prefs[Keys.PILL_WIDTH] = next.pillWidthDp
            prefs[Keys.PILL_HEIGHT] = next.pillHeightDp
            prefs[Keys.CORNER_RADIUS] = next.cornerRadiusDp.coerceIn(8f, 32f)
            prefs[Keys.ISLAND_OPACITY] = next.islandOpacity.coerceIn(0.45f, 1.0f)
            prefs[Keys.HIDE_WHEN_IDLE] = next.hideWhenIdle
            prefs[Keys.HIDE_IN_LANDSCAPE] = next.hideInLandscape
            prefs[Keys.HIDE_IN_FULLSCREEN_APPS] = next.hideInFullscreenApps
            prefs[Keys.SHOW_ON_LOCK_SCREEN] = next.showOnLockScreen
            prefs[Keys.SWAP_TAP_LONG_PRESS] = next.swapTapAndLongPress
            prefs[Keys.ENABLE_HAPTICS] = next.enableHaptics
            prefs[Keys.ENABLE_NOTIFICATIONS] = next.enableNotifications
            prefs[Keys.AUTO_HIDE_NOTIFICATIONS] = next.autoHideNotifications
            prefs[Keys.NOTIF_AUTO_HIDE_SECONDS] = next.notificationAutoHideSeconds.coerceIn(2, 20)
            prefs[Keys.NOTIF_SHOW_FULL_CONTENT] = next.notificationShowFullContent
            prefs[Keys.ENABLE_MEDIA] = next.enableMediaPlayer
            prefs[Keys.ENABLE_CALLS] = next.enableCalls
            prefs[Keys.ENABLE_SYSTEM_INDICATORS] = next.enableSystemIndicators
            prefs[Keys.ENABLE_PRIVACY_INDICATORS] = next.enablePrivacyIndicators
            prefs[Keys.ENABLE_UNLOCK_ANIMATION] = next.enableUnlockAnimation
            prefs[Keys.ENABLE_EVENT_OUTLINE] = next.enableEventOutline
            prefs[Keys.OUTLINE_USE_EVENT_COLOR] = next.outlineUseEventColor
            prefs[Keys.OUTLINE_CUSTOM_COLOR_ARGB] = next.outlineCustomColorArgb
            prefs[Keys.EVENT_OUTLINE_WIDTH_DP] = next.eventOutlineWidthDp.coerceIn(0.5f, 4.0f)
            prefs[Keys.ISLAND_SPRINGINESS] = next.islandSpringiness.coerceIn(0f, 1f)
            prefs[Keys.BLACKLISTED_PACKAGES] = next.blacklistedPackages
            prefs[Keys.PRIORITY_PACKAGES] = next.priorityPackages
            IslandEventWidthKey.entries.forEach { entry ->
                val key = Keys.EVENT_WIDTH_KEYS.getValue(entry)
                prefs[key] = next.widthFor(entry)
            }
        }
    }

    suspend fun resetGeometry() {
        updateSettings {
            it.copy(
                offsetXdp = 0f,
                offsetYdp = 6f,
                pillWidthDp = 124f,
                pillHeightDp = 36f,
                cornerRadiusDp = 22f
            )
        }
    }
}
