package com.example

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.navigation.KlyroNavGraph
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroTheme
import com.example.viewmodel.KlyroViewModel

class MainActivity : ComponentActivity() {
  private val viewModel: KlyroViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      window.isNavigationBarContrastEnforced = false
    }
    setContent {
      val appearance by viewModel.appearancePreferences.collectAsState()
      val mode = runCatching { KlyroColorMode.valueOf(appearance.colorModeId) }
        .getOrDefault(KlyroColorMode.DARK)
      val accentTheme = runCatching { com.example.ui.theme.KlyroAccentTheme.valueOf(appearance.accentThemeId) }
        .getOrDefault(com.example.ui.theme.KlyroAccentTheme.ELECTRIC_CYAN)
      KlyroTheme(mode = mode, accentTheme = accentTheme) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = androidx.compose.material3.MaterialTheme.colorScheme.background,
        ) {
          KlyroNavGraph(
            appearanceMode = mode,
            onAppearanceModeChange = { viewModel.setAppearanceColorMode(it.name) },
            accentTheme = accentTheme,
            onAccentThemeChange = { viewModel.setAccentTheme(it.name) },
          )
        }
      }
    }
  }
}
