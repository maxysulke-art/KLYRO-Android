package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class KlyroSurfaceTreatment {
  SOLID, GLASS, SOFT_DEPTH, CLAY, BENTO, OUTLINED, MATERIAL, FLAT, AURORA, NEON,
  ORGANIC, NEOBRUTAL, NEUMORPHIC, LIQUID_GLASS, POP_BENTO, EDITORIAL
}
enum class KlyroCardDensity { COMPACT, COMFORTABLE, SPACIOUS }

/** Structural design tokens shared by every KLYRO Compose primitive. */
data class KlyroThemeSpec(
  val style: KlyroVisualStyle,
  val mode: KlyroColorMode,
  val background: Color,
  val surface: Color,
  val elevatedSurface: Color,
  val accent: Color,
  val accentVariant: Color,
  val outline: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val cornerRadius: Dp,
  val borderWidth: Dp,
  val cardElevation: Dp,
  val shadowElevation: Dp,
  val secondaryShadowElevation: Dp,
  val glowColor: Color,
  val cardPadding: Dp,
  val componentSpacing: Dp,
  val density: KlyroCardDensity,
  val surfaceTreatment: KlyroSurfaceTreatment,
  val typographyWeight: FontWeight,
  val surfaceAlpha: Float,
  val gradientStart: Color,
  val gradientEnd: Color,
  val backdropStart: Color,
  val backdropEnd: Color,
) {
  val isLight: Boolean get() = mode == KlyroColorMode.LIGHT
  val isAmoled: Boolean get() = mode == KlyroColorMode.AMOLED
  val isOrion: Boolean get() = style == KlyroVisualStyle.ORION_EXPRESSIVE
  val isHardShadow: Boolean get() = style == KlyroVisualStyle.NEOBRUTALISM
  val isGlass: Boolean get() = style == KlyroVisualStyle.LIQUID_GLASS
}

val LocalKlyroThemeSpec = staticCompositionLocalOf {
  ThemeDefinitions.resolve(KlyroVisualStyle.ORION_EXPRESSIVE, KlyroColorMode.DARK)
}
