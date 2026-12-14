package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(name = "klyro_appearance")

data class AppearancePreferences(val colorModeId: String = "DARK", val accentThemeId: String = "ELECTRIC_CYAN")

data class SettingsPreferences(
  val downloadQuality: String = "720p",
  val lastSelectedQuality: String = "",
  val defaultMute: Boolean = false,
  val editorAspectRatio: String = "9:16",
  val clipboardAutoDetect: Boolean = true,
)

class AppearanceDataStore(context: Context) {
  private val dataStore = context.applicationContext.appearanceDataStore

  val preferences: Flow<AppearancePreferences> = dataStore.data.map { values ->
    AppearancePreferences(values[COLOR_MODE_ID] ?: "DARK", values[ACCENT_THEME_ID] ?: "ELECTRIC_CYAN")
  }

  val settings: Flow<SettingsPreferences> = dataStore.data.map { values ->
    SettingsPreferences(
      downloadQuality = values[QUALITY]?.let { if (it == "Best available") "720p" else it } ?: "720p",
      lastSelectedQuality = values[LAST_QUALITY] ?: "",
      defaultMute = values[DEFAULT_MUTE] ?: false,
      editorAspectRatio = values[EDITOR_RATIO] ?: "9:16",
      clipboardAutoDetect = values[CLIPBOARD] ?: true,
    )
  }

  suspend fun setColorMode(colorModeId: String) {
    dataStore.edit { it[COLOR_MODE_ID] = colorModeId }
  }

  suspend fun setAccentTheme(themeId: String) {
    dataStore.edit { it[ACCENT_THEME_ID] = themeId }
  }

  suspend fun setStringSetting(key: String, value: String) {
    val preference = when (key) {
      "quality" -> QUALITY
      "editor_ratio" -> EDITOR_RATIO
      "last_quality" -> LAST_QUALITY
      else -> return
    }
    dataStore.edit { it[preference] = value }
  }

  suspend fun setBooleanSetting(key: String, value: Boolean) {
    val preference = when (key) {
      "default_mute" -> DEFAULT_MUTE
      "clipboard" -> CLIPBOARD
      else -> return
    }
    dataStore.edit { it[preference] = value }
  }

  private companion object {
    val COLOR_MODE_ID = stringPreferencesKey("color_mode_id")
    val ACCENT_THEME_ID = stringPreferencesKey("accent_theme_id")
    val QUALITY = stringPreferencesKey("download_quality")
    val LAST_QUALITY = stringPreferencesKey("last_selected_quality")
    val DEFAULT_MUTE = booleanPreferencesKey("player_default_mute")
    val EDITOR_RATIO = stringPreferencesKey("editor_ratio")
    val CLIPBOARD = booleanPreferencesKey("clipboard_auto_detect")
  }
}
