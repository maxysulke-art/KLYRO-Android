package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

object ThemeDefinitions {
  fun resolve(style: KlyroVisualStyle, mode: KlyroColorMode): KlyroThemeSpec {
    val light = mode == KlyroColorMode.LIGHT
    val amoled = mode == KlyroColorMode.AMOLED
    val background = when {
      amoled -> Color(0xFF000000)
      light -> Color(0xFFF3F6F2)
      else -> Color(0xFF000000)
    }
    val surface = when {
      light -> Color(0xFFFFFFFF)
      amoled -> Color(0xFF101522)
      else -> Color(0xFF171D2B)
    }
    val elevated = when {
      light -> Color(0xFFE8EEE7)
      else -> Color(0xFF25263B)
    }
    val text = if (light) Color(0xFF20232B) else Color(0xFFF4F4F1)
    val secondary = if (light) Color(0xFF62675D) else Color(0xFFB9BEC8)
    val outline = if (light) Color(0xFFD1D9D0) else Color(0xFF34384A)
    val mint = Color(0xFF7CE3A0)
    return KlyroThemeSpec(
      style = KlyroVisualStyle.ORION_EXPRESSIVE, mode = mode,
      background = background, surface = surface, elevatedSurface = elevated,
      accent = mint, accentVariant = Color(0xFFB8F0C8), outline = outline,
      textPrimary = text, textSecondary = secondary, cornerRadius = 27.dp,
      borderWidth = 0.dp, cardElevation = 2.dp, shadowElevation = 7.dp,
      secondaryShadowElevation = 0.dp, glowColor = mint, cardPadding = 18.dp,
      componentSpacing = 14.dp, density = KlyroCardDensity.SPACIOUS,
      surfaceTreatment = KlyroSurfaceTreatment.ORGANIC, typographyWeight = FontWeight.SemiBold,
      surfaceAlpha = 1f, gradientStart = Color(0xFF202A40), gradientEnd = Color(0xFF171D2B),
      backdropStart = if (light) Color(0xFFF7F7F0) else Color(0xFF202A40).copy(alpha = .28f),
      backdropEnd = if (light) Color(0xFFE7EBDD) else Color(0xFF171D2B).copy(alpha = .24f),
    )
  }
}
