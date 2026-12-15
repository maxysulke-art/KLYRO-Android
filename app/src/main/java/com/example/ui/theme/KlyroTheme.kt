package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Background = Color(0xFFECEFF7)
private val Surface = Color(0xFFF7F8FC)
private val Ink = Color(0xFF20243A)
private val Muted = Color(0xFF70768D)
private val Indigo = Color(0xFF5E5CE6)

@Composable
fun KlyroFrostedTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = lightColorScheme(
      primary = Indigo, onPrimary = Color.White,
      primaryContainer = Color(0xFFE4E3FF), onPrimaryContainer = Color(0xFF29276E),
      secondary = Color(0xFF7777A8), onSecondary = Color.White,
      background = Background, onBackground = Ink, surface = Surface, onSurface = Ink,
      surfaceVariant = Color(0xFFE8EBF4), onSurfaceVariant = Muted,
      outline = Color(0xFFD9DEEA), outlineVariant = Color(0xFFD9DEEA),
    ),
    content = content,
  )
}

@Composable
fun SculptedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
  Column(
    modifier.shadow(10.dp, RoundedCornerShape(24.dp))
      .background(Surface, RoundedCornerShape(24.dp))
      .border(1.dp, Color.White, RoundedCornerShape(24.dp)),
    content = content,
  )
}

@Composable
fun RecessedWell(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
  Box(
    modifier.background(Color(0xFFE3E7F1), RoundedCornerShape(16.dp))
      .border(1.dp, Color(0xFFD7DCE8), RoundedCornerShape(16.dp)),
    content = content,
  )
}
