package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Six deliberately different structural recipes, each resolved in three colour modes. */
object ThemeDefinitions {
  private data class Recipe(
    val accent: Color,
    val accentVariant: Color,
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val outline: Color,
    val glow: Color,
    val radius: Int,
    val border: Float,
    val elevation: Int,
    val shadow: Int,
    val secondaryShadow: Int,
    val padding: Int,
    val spacing: Int,
    val density: KlyroCardDensity,
    val treatment: KlyroSurfaceTreatment,
    val weight: FontWeight,
    val surfaceAlpha: Float,
    val gradientStart: Color,
    val gradientEnd: Color,
  )

  private fun recipe(style: KlyroVisualStyle): Recipe = when (style) {
    KlyroVisualStyle.ORION_EXPRESSIVE -> Recipe(
      Color(0xFF7CE3A0), Color(0xFFB8F0C8), Color(0xFF000000), Color(0xFF171D2B),
      Color(0xFF25263B), Color(0xFF34384A), Color(0xFF7CE3A0), 27, 0f, 2, 7, 0,
      18, 14, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.ORGANIC,
      FontWeight.SemiBold, 1f, Color(0xFF202A40), Color(0xFF171D2B)
    )
    KlyroVisualStyle.NEOBRUTALISM -> Recipe(
      Color(0xFFFFD426), Color(0xFF34D353), Color(0xFFF5F0E6), Color(0xFFFFFCF4),
      Color(0xFFFFD426), Color(0xFF171717), Color(0xFF34D353), 8, 2f, 0, 0, 0,
      18, 12, KlyroCardDensity.COMFORTABLE, KlyroSurfaceTreatment.NEOBRUTAL,
      FontWeight.Black, 1f, Color(0xFFFFD426), Color(0xFFFFFCF4)
    )
    KlyroVisualStyle.SOFT_NEUMORPHISM -> Recipe(
      Color(0xFFB8B0E8), Color(0xFFE3DFF7), Color(0xFFE3E5EA), Color(0xFFE7E9EF),
      Color(0xFFEBEDF3), Color(0xFFD0D3DC), Color(0xFFB8B0E8), 25, 0f, 3, 10, 9,
      20, 16, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.NEUMORPHIC,
      FontWeight.Medium, 1f, Color(0xFFF2F3F7), Color(0xFFDDE0E8)
    )
    KlyroVisualStyle.LIQUID_GLASS -> Recipe(
      Color(0xFF9BE8F2), Color(0xFFD7C8FF), Color(0xFF111522), Color(0xB8294058),
      Color(0xCC304D68), Color(0x805F8DB4), Color(0xFF9BE8F2), 26, 1.2f, 7, 12, 5,
      20, 16, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.LIQUID_GLASS,
      FontWeight.Medium, .78f, Color(0xFF79E4ED), Color(0xFFFFC8B7)
    )
    KlyroVisualStyle.BOLD_POP_BENTO -> Recipe(
      Color(0xFFFFFFFF), Color(0xFFDDF948), Color(0xFF050505), Color(0xFF171717),
      Color(0xFF242424), Color(0xFF3B3B3B), Color(0xFFDDF948), 20, 0f, 1, 5, 0,
      18, 14, KlyroCardDensity.COMFORTABLE, KlyroSurfaceTreatment.POP_BENTO,
      FontWeight.Bold, 1f, Color(0xFFDDF948), Color(0xFF2CE574)
    )
    KlyroVisualStyle.FLAT_EDITORIAL -> Recipe(
      Color(0xFF8CB33E), Color(0xFFB6CF7D), Color(0xFFEDF4E2), Color(0xFFF7F8EF),
      Color(0xFFE3EBD7), Color(0xFFC9D4B9), Color(0xFF8CB33E), 18, 0f, 0, 0, 0,
      18, 12, KlyroCardDensity.COMFORTABLE, KlyroSurfaceTreatment.EDITORIAL,
      FontWeight.Bold, 1f, Color(0xFFEDF4E2), Color(0xFFE3EBD7)
    )
  }

  fun resolve(style: KlyroVisualStyle, mode: KlyroColorMode): KlyroThemeSpec {
    val r = recipe(style)
    val light = mode == KlyroColorMode.LIGHT
    val amoled = mode == KlyroColorMode.AMOLED
    val background = when {
      amoled -> Color(0xFF000000)
      light -> when (style) {
        KlyroVisualStyle.ORION_EXPRESSIVE -> Color(0xFFF3F6F2)
        KlyroVisualStyle.NEOBRUTALISM -> Color(0xFFF5F0E6)
        KlyroVisualStyle.SOFT_NEUMORPHISM -> Color(0xFFE3E5EA)
        KlyroVisualStyle.LIQUID_GLASS -> Color(0xFFEAF1F7)
        KlyroVisualStyle.BOLD_POP_BENTO -> Color(0xFFF7F5F0)
        KlyroVisualStyle.FLAT_EDITORIAL -> Color(0xFFEDF4E2)
      }
      style == KlyroVisualStyle.ORION_EXPRESSIVE || style == KlyroVisualStyle.BOLD_POP_BENTO -> Color(0xFF000000)
      style == KlyroVisualStyle.NEOBRUTALISM -> Color(0xFF24211B)
      style == KlyroVisualStyle.SOFT_NEUMORPHISM -> Color(0xFF252630)
      style == KlyroVisualStyle.FLAT_EDITORIAL -> Color(0xFF141612)
      else -> r.background
    }
    val surface = when {
      light -> r.surface
      amoled && style == KlyroVisualStyle.ORION_EXPRESSIVE -> Color(0xFF101522)
      amoled && style == KlyroVisualStyle.BOLD_POP_BENTO -> Color(0xFF151515)
      amoled && style == KlyroVisualStyle.LIQUID_GLASS -> Color(0xB8182638)
      amoled -> r.surface
      style == KlyroVisualStyle.NEOBRUTALISM -> Color(0xFF29261F)
      style == KlyroVisualStyle.SOFT_NEUMORPHISM -> Color(0xFF30313C)
      style == KlyroVisualStyle.FLAT_EDITORIAL -> Color(0xFF252A21)
      else -> r.surface
    }
    val elevated = when {
      light -> r.elevated
      style == KlyroVisualStyle.NEOBRUTALISM -> Color(0xFF393326)
      style == KlyroVisualStyle.SOFT_NEUMORPHISM -> Color(0xFF373844)
      style == KlyroVisualStyle.FLAT_EDITORIAL -> Color(0xFF30372A)
      else -> r.elevated
    }
    val primaryText = when {
      style == KlyroVisualStyle.NEOBRUTALISM && light -> Color(0xFF171717)
      style == KlyroVisualStyle.NEOBRUTALISM -> Color(0xFFFFFCF4)
      style == KlyroVisualStyle.SOFT_NEUMORPHISM && light -> Color(0xFF30313A)
      style == KlyroVisualStyle.FLAT_EDITORIAL && light -> Color(0xFF141612)
      style == KlyroVisualStyle.BOLD_POP_BENTO && light -> Color(0xFFF7F7F7)
      light -> Color(0xFF20232B)
      else -> Color(0xFFF4F4F1)
    }
    val secondaryText = if (light) Color(0xFF62675D) else Color(0xFFB9BEC8)
    val outline = if (style == KlyroVisualStyle.NEOBRUTALISM) Color(0xFF171717)
      else if (light) r.outline.copy(alpha = .75f) else r.outline
    val accent = if (style == KlyroVisualStyle.BOLD_POP_BENTO) Color(0xFFFFFFFF) else r.accent
    return KlyroThemeSpec(
      style = style, mode = mode, background = background, surface = surface, elevatedSurface = elevated,
      accent = accent, accentVariant = r.accentVariant, outline = outline, textPrimary = primaryText,
      textSecondary = secondaryText, cornerRadius = r.radius.dp, borderWidth = r.border.dp,
      cardElevation = r.elevation.dp, shadowElevation = r.shadow.dp,
      secondaryShadowElevation = r.secondaryShadow.dp, glowColor = r.glow,
      cardPadding = r.padding.dp, componentSpacing = r.spacing.dp, density = r.density,
      surfaceTreatment = r.treatment, typographyWeight = r.weight,
      surfaceAlpha = if (light) .98f else r.surfaceAlpha,
      gradientStart = r.gradientStart, gradientEnd = r.gradientEnd,
      backdropStart = if (light) Color(0xFFF7F7F0) else r.gradientStart.copy(alpha = .28f),
      backdropEnd = if (light) Color(0xFFE7EBDD) else r.gradientEnd.copy(alpha = .24f),
    )
  }
}
