package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.navigation.KlyroNavGraph
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroTheme
import com.example.ui.theme.KlyroVisualStyle
import com.example.ui.theme.KlyroVoid

class MainActivity : ComponentActivity() {
  private val preferences by lazy { getSharedPreferences("klyro_appearance", MODE_PRIVATE) }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    var style by mutableStateOf(runCatching { KlyroVisualStyle.valueOf(preferences.getString("style", "MINIMALISM")!!) }.getOrDefault(KlyroVisualStyle.MINIMALISM))
    var mode by mutableStateOf(runCatching { KlyroColorMode.valueOf(preferences.getString("mode", "DARK")!!) }.getOrDefault(KlyroColorMode.DARK))
    setContent {
      KlyroTheme(style = style, mode = mode) {
        Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
          KlyroNavGraph(
            appearanceStyle = style,
            appearanceMode = mode,
            onAppearanceStyleChange = { style = it; preferences.edit().putString("style", it.name).apply() },
            onAppearanceModeChange = { mode = it; preferences.edit().putString("mode", it.name).apply() },
          )
        }
      }
    }
  }
}
