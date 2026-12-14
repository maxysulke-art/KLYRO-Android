package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

object ThemeDefinitions {
  fun resolve(style: KlyroVisualStyle, mode: KlyroColorMode, accentTheme: KlyroAccentTheme = KlyroAccentTheme.ELECTRIC_CYAN): KlyroThemeSpec {
    val light = mode == KlyroColorMode.LIGHT
    val amoled = mode == KlyroColorMode.AMOLED
    val background = when {
      amoled -> Color(0xFF000000)
      light -> Color(0xFFF3F6F2)
      else -> Color(0xFF080B0E)
    }
    val surface = when {
      light -> Color(0xFFFFFFFF)
      amoled -> Color(0xFF141A20)
      else -> Color(0xFF141A20)
    }
    val elevated = when {
      light -> Color(0xFFE8EEE7)
      else -> Color(0xFF1B242D)
    }
    val text = if (light) Color(0xFF20232B) else Color(0xFFF4F4F1)
    val secondary = if (light) Color(0xFF62675D) else Color(0xFFB9BEC8)
    val outline = if (light) Color(0xFFD1D9D0) else Color(0xFF222B36)
    val accent = accentTheme.primary
    val deepAccent = accentTheme.deepGlow
    return KlyroThemeSpec(
      style = KlyroVisualStyle.ORION_EXPRESSIVE, mode = mode,
      background = background, surface = surface, elevatedSurface = elevated,
      accent = accent, accentVariant = deepAccent, onAccentInk = accentTheme.onAccentInk, outline = outline,
      textPrimary = text, textSecondary = secondary, cornerRadius = 27.dp,
      borderWidth = 1.dp, cardElevation = 0.dp, shadowElevation = 4.dp,
      secondaryShadowElevation = 0.dp, glowColor = accent, cardPadding = 18.dp,
      componentSpacing = 14.dp, density = KlyroCardDensity.SPACIOUS,
      surfaceTreatment = KlyroSurfaceTreatment.ORGANIC, typographyWeight = FontWeight.SemiBold,
      surfaceAlpha = 1f, gradientStart = Color(0xFF232D38), gradientEnd = Color(0xFF141A20),
      backdropStart = if (light) Color(0xFFF7F7F0) else Color(0xFF202A40).copy(alpha = .28f),
      backdropEnd = if (light) Color(0xFFE7EBDD) else Color(0xFF171D2B).copy(alpha = .24f),
    )
  }
}
