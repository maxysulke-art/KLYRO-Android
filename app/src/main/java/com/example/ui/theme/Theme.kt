package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class StylePalette(val accent: Color, val accentSoft: Color, val background: Color, val surface: Color, val outline: Color)

private fun palette(style: KlyroVisualStyle): StylePalette = when (style) {
  KlyroVisualStyle.MINIMALISM -> StylePalette(Color(0xFF9D72FF), Color(0xFFC4B5FD), Color(0xFF101017), Color(0xFF1B1B24), Color(0xFF34313F))
  KlyroVisualStyle.GLASSMORPHISM -> StylePalette(Color(0xFF8BC8FF), Color(0xFFC5E6FF), Color(0xFF0C1421), Color(0xFF18283A), Color(0xFF466078))
  KlyroVisualStyle.NEUMORPHISM -> StylePalette(Color(0xFFB6A4FF), Color(0xFFD7CEFF), Color(0xFF20202A), Color(0xFF292936), Color(0xFF3D3D4C))
  KlyroVisualStyle.CLAYMORPHISM -> StylePalette(Color(0xFFFFA7C7), Color(0xFFFFD2E2), Color(0xFF211722), Color(0xFF332333), Color(0xFF594057))
  KlyroVisualStyle.BENTO -> StylePalette(Color(0xFF7DDCC5), Color(0xFFB8F3E5), Color(0xFF10191B), Color(0xFF1B292B), Color(0xFF354A4C))
  KlyroVisualStyle.BRUTALISM -> StylePalette(Color(0xFFFFD447), Color(0xFFFFE99A), Color(0xFF171717), Color(0xFF252525), Color(0xFFE8E0C8))
  KlyroVisualStyle.SKEUOMORPHISM -> StylePalette(Color(0xFFD6B27A), Color(0xFFF0D7A9), Color(0xFF1D1B18), Color(0xFF302B24), Color(0xFF51483A))
  KlyroVisualStyle.FLAT -> StylePalette(Color(0xFF58A6FF), Color(0xFFB6D7FF), Color(0xFF101820), Color(0xFF1B2936), Color(0xFF34495C))
  KlyroVisualStyle.AURORA -> StylePalette(Color(0xFF8BE4C8), Color(0xFFC1F6E3), Color(0xFF101522), Color(0xFF1B2638), Color(0xFF3B5260))
  KlyroVisualStyle.CYBERPUNK -> StylePalette(Color(0xFFFF4FD8), Color(0xFF8DF7FF), Color(0xFF090B18), Color(0xFF17152B), Color(0xFF48345F))
}

val KlyroShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KlyroTheme(
  style: KlyroVisualStyle = KlyroVisualStyle.MINIMALISM,
  mode: KlyroColorMode = KlyroColorMode.DARK,
  content: @Composable () -> Unit,
) {
  val p = palette(style)
  val isLight = mode == KlyroColorMode.LIGHT
  val bg = when (mode) {
    KlyroColorMode.AMOLED -> Color.Black
    KlyroColorMode.LIGHT -> Color(0xFFF6F5FA)
    KlyroColorMode.DARK -> p.background
  }
  val surface = if (isLight) Color.White else if (mode == KlyroColorMode.AMOLED) Color(0xFF090909) else p.surface
  val scheme = if (isLight) {
    lightColorScheme(
      primary = p.accent, onPrimary = Color.White, primaryContainer = p.accentSoft,
      onPrimaryContainer = Color(0xFF171321), secondary = p.accent, background = bg,
      onBackground = Color(0xFF191821), surface = surface, onSurface = Color(0xFF191821),
      surfaceVariant = Color(0xFFEAE8F0), onSurfaceVariant = Color(0xFF625F6D),
      outline = p.outline, outlineVariant = p.outline.copy(alpha = 0.55f)
    )
  } else {
    darkColorScheme(
      primary = p.accent, onPrimary = Color(0xFF101017), primaryContainer = p.surface,
      onPrimaryContainer = p.accentSoft, secondary = p.accentSoft, onSecondary = bg,
      secondaryContainer = p.surface, onSecondaryContainer = Color(0xFFF4F1FA),
      tertiary = Color(0xFF72DDB8), background = bg, onBackground = Color(0xFFF3F2FA),
      surface = surface, onSurface = Color(0xFFF3F2FA), surfaceVariant = p.surface,
      onSurfaceVariant = Color(0xFFB6B0C4), outline = p.outline,
      outlineVariant = p.outline.copy(alpha = 0.65f), error = Color(0xFFFF7185)
    )
  }
  val radius = when (style) {
    KlyroVisualStyle.BRUTALISM -> 8.dp
    KlyroVisualStyle.CLAYMORPHISM, KlyroVisualStyle.NEUMORPHISM -> 28.dp
    KlyroVisualStyle.FLAT -> 12.dp
    else -> 20.dp
  }
  MaterialTheme(
    colorScheme = scheme,
    typography = Typography,
    shapes = Shapes(
      extraSmall = RoundedCornerShape(6.dp),
      small = RoundedCornerShape(radius * 0.55f),
      medium = RoundedCornerShape(radius * 0.75f),
      large = RoundedCornerShape(radius),
      extraLarge = RoundedCornerShape(radius + 8.dp),
    ),
    content = content,
  )
}
