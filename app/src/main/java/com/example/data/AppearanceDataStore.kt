package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "klyro_appearance",
)

data class AppearancePreferences(
  val themeId: String = "MINIMALISM",
  val colorModeId: String = "DARK",
)

class AppearanceDataStore(context: Context) {
  private val dataStore = context.applicationContext.appearanceDataStore

  val preferences: Flow<AppearancePreferences> = dataStore.data.map { values ->
    AppearancePreferences(
      themeId = values[THEME_ID] ?: "MINIMALISM",
      colorModeId = values[COLOR_MODE_ID] ?: "DARK",
    )
  }

  suspend fun setTheme(themeId: String) {
    dataStore.edit { it[THEME_ID] = themeId }
  }

  suspend fun setColorMode(colorModeId: String) {
    dataStore.edit { it[COLOR_MODE_ID] = colorModeId }
  }

  suspend fun setAppearance(themeId: String, colorModeId: String) {
    dataStore.edit {
      it[THEME_ID] = themeId
      it[COLOR_MODE_ID] = colorModeId
    }
  }

  private companion object {
    val THEME_ID = stringPreferencesKey("theme_id")
    val COLOR_MODE_ID = stringPreferencesKey("color_mode_id")
  }
}
