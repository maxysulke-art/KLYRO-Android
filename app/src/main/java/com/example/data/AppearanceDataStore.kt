package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(name = "klyro_appearance")

data class AppearancePreferences(val themeId: String = "ORION_EXPRESSIVE", val colorModeId: String = "DARK")

data class SettingsPreferences(
  val downloadQuality: String = "1080p",
  val downloadDirectory: String = "Movies/KLYRO",
  val autoUpdateYtDlp: Boolean = true,
  val autoplay: Boolean = false,
  val defaultMute: Boolean = false,
  val playbackSpeed: String = "1.0x",
  val editorAspectRatio: String = "9:16",
  val exportFps: String = "30",
  val exportBitrate: String = "12 Mbps",
  val notifications: Boolean = true,
  val clipboardAutoDetect: Boolean = true,
)

class AppearanceDataStore(context: Context) {
  private val dataStore = context.applicationContext.appearanceDataStore
  val preferences: Flow<AppearancePreferences> = dataStore.data.map { values ->
    AppearancePreferences(values[THEME_ID] ?: "ORION_EXPRESSIVE", values[COLOR_MODE_ID] ?: "DARK")
  }
  val settings: Flow<SettingsPreferences> = dataStore.data.map { p ->
    SettingsPreferences(
      p[QUALITY] ?: "1080p", p[DIRECTORY] ?: "Movies/KLYRO", p[AUTO_YTDLP] ?: true,
      p[AUTOPLAY] ?: false, p[DEFAULT_MUTE] ?: false, p[PLAYBACK_SPEED] ?: "1.0x",
      p[EDITOR_RATIO] ?: "9:16", p[EXPORT_FPS] ?: "30", p[EXPORT_BITRATE] ?: "12 Mbps",
      p[NOTIFICATIONS] ?: true, p[CLIPBOARD] ?: true,
    )
  }
  suspend fun setTheme(themeId: String) { dataStore.edit { it[THEME_ID] = themeId } }
  suspend fun setColorMode(colorModeId: String) { dataStore.edit { it[COLOR_MODE_ID] = colorModeId } }
  suspend fun setAppearance(themeId: String, colorModeId: String) { dataStore.edit { it[THEME_ID] = themeId; it[COLOR_MODE_ID] = colorModeId } }
  suspend fun setStringSetting(key: String, value: String) {
    val pref = when (key) {
      "quality" -> QUALITY; "directory" -> DIRECTORY; "speed" -> PLAYBACK_SPEED
      "editor_ratio" -> EDITOR_RATIO; "fps" -> EXPORT_FPS; "bitrate" -> EXPORT_BITRATE
      else -> return
    }
    dataStore.edit { it[pref] = value }
  }
  suspend fun setBooleanSetting(key: String, value: Boolean) {
    val pref = when (key) {
      "auto_ytdlp" -> AUTO_YTDLP; "autoplay" -> AUTOPLAY; "default_mute" -> DEFAULT_MUTE
      "notifications" -> NOTIFICATIONS; "clipboard" -> CLIPBOARD
      else -> return
    }
    dataStore.edit { it[pref] = value }
  }
  private companion object {
    val THEME_ID = stringPreferencesKey("theme_id")
    val COLOR_MODE_ID = stringPreferencesKey("color_mode_id")
    val QUALITY = stringPreferencesKey("download_quality")
    val DIRECTORY = stringPreferencesKey("download_directory")
    val AUTO_YTDLP = booleanPreferencesKey("auto_update_ytdlp")
    val AUTOPLAY = booleanPreferencesKey("player_autoplay")
    val DEFAULT_MUTE = booleanPreferencesKey("player_default_mute")
    val PLAYBACK_SPEED = stringPreferencesKey("player_speed")
    val EDITOR_RATIO = stringPreferencesKey("editor_ratio")
    val EXPORT_FPS = stringPreferencesKey("export_fps")
    val EXPORT_BITRATE = stringPreferencesKey("export_bitrate")
    val NOTIFICATIONS = booleanPreferencesKey("notifications")
    val CLIPBOARD = booleanPreferencesKey("clipboard_auto_detect")
  }
}
