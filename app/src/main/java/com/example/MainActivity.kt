package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.navigation.KlyroNavGraph
import com.example.ui.theme.KlyroTheme
import com.example.ui.theme.KlyroVoid

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    com.maglev.engine.MaglevEngineBridge.attach(applicationContext)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      KlyroTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = KlyroVoid,
        ) {
          KlyroNavGraph()
        }
      }
    }
  }
}
