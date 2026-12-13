package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Complete structural recipes for the ten KLYRO interface systems. */
object ThemeDefinitions {
  private data class Recipe(
    val accent: Color, val accentVariant: Color, val darkBackground: Color,
    val darkSurface: Color, val darkElevated: Color, val outline: Color, val glow: Color,
    val radius: Int, val border: Float, val elevation: Int, val shadow: Int,
    val secondaryShadow: Int, val padding: Int, val spacing: Int,
    val density: KlyroCardDensity, val treatment: KlyroSurfaceTreatment,
    val weight: FontWeight, val surfaceAlpha: Float, val gradientStart: Color, val gradientEnd: Color,
  )

  private fun recipe(style: KlyroVisualStyle): Recipe = when (style) {
    KlyroVisualStyle.MINIMALISM -> Recipe(Color(0xFF8060D8), Color(0xFFB9A5F4), Color(0xFF111116), Color(0xFF1B1B22), Color(0xFF24242D), Color(0xFF34343E), Color(0xFF8060D8), 16, .7f, 1, 2, 0, 16, 12, KlyroCardDensity.COMFORTABLE, KlyroSurfaceTreatment.SOLID, FontWeight.Medium, 1f, Color(0xFF24232D), Color(0xFF1B1B22))
    KlyroVisualStyle.GLASSMORPHISM -> Recipe(Color(0xFF76BFFF), Color(0xFFC3E5FF), Color(0xFF0C1522), Color(0xB8294058), Color(0xCC304D68), Color(0x805F8DB4), Color(0xFF75C8FF), 24, 1.1f, 8, 12, 5, 18, 14, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.GLASS, FontWeight.Medium, .78f, Color(0xA83A6D94), Color(0xB51B2D48))
    KlyroVisualStyle.NEUMORPHISM -> Recipe(Color(0xFFB7A5FF), Color(0xFFE0D8FF), Color(0xFF20202A), Color(0xFF292936), Color(0xFF30303E), Color(0xFF3D3D4C), Color(0xFFB7A5FF), 28, 0f, 7, 12, 8, 20, 16, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.SOFT_DEPTH, FontWeight.Medium, 1f, Color(0xFF343443), Color(0xFF292936))
    KlyroVisualStyle.CLAYMORPHISM -> Recipe(Color(0xFFE58DB0), Color(0xFFFFD2E2), Color(0xFF241A25), Color(0xFF382B3A), Color(0xFF453448), Color(0xFF604B63), Color(0xFFFFA8CB), 30, .8f, 9, 13, 7, 22, 18, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.CLAY, FontWeight.SemiBold, 1f, Color(0xFF513B50), Color(0xFF382B3A))
    KlyroVisualStyle.BENTO -> Recipe(Color(0xFF55BCA8), Color(0xFFA9EBDD), Color(0xFF10191B), Color(0xFF1B292B), Color(0xFF26383A), Color(0xFF3B5557), Color(0xFF55BCA8), 14, 1f, 2, 3, 0, 14, 10, KlyroCardDensity.COMPACT, KlyroSurfaceTreatment.BENTO, FontWeight.SemiBold, 1f, Color(0xFF253B3C), Color(0xFF1B292B))
    KlyroVisualStyle.BRUTALISM -> Recipe(Color(0xFFFFC928), Color(0xFFFFE58A), Color(0xFF171717), Color(0xFF252525), Color(0xFF303030), Color(0xFFFFD94A), Color(0xFFFFC928), 5, 2f, 0, 5, 0, 16, 12, KlyroCardDensity.COMPACT, KlyroSurfaceTreatment.OUTLINED, FontWeight.Black, 1f, Color(0xFF303030), Color(0xFF252525))
    KlyroVisualStyle.SKEUOMORPHISM -> Recipe(Color(0xFFC69A58), Color(0xFFF0D7A9), Color(0xFF1D1B18), Color(0xFF302B24), Color(0xFF40392F), Color(0xFF675A47), Color(0xFFD6B27A), 14, 1.2f, 6, 10, 4, 18, 12, KlyroCardDensity.COMFORTABLE, KlyroSurfaceTreatment.MATERIAL, FontWeight.SemiBold, 1f, Color(0xFF4A4033), Color(0xFF302B24))
    KlyroVisualStyle.FLAT -> Recipe(Color(0xFF397FC5), Color(0xFFA9D1FF), Color(0xFF101820), Color(0xFF1B2936), Color(0xFF263747), Color(0xFF40576A), Color(0xFF58A6FF), 10, .5f, 0, 0, 0, 14, 10, KlyroCardDensity.COMPACT, KlyroSurfaceTreatment.FLAT, FontWeight.Medium, 1f, Color(0xFF1B2936), Color(0xFF1B2936))
    KlyroVisualStyle.AURORA -> Recipe(Color(0xFF65CDAF), Color(0xFFB9F2DF), Color(0xFF101522), Color(0xFF1B2638), Color(0xFF26374B), Color(0xFF486176), Color(0xFF6FE2C3), 25, .9f, 5, 10, 4, 20, 16, KlyroCardDensity.SPACIOUS, KlyroSurfaceTreatment.AURORA, FontWeight.Medium, .96f, Color(0xFF285B68), Color(0xFF342B63))
    KlyroVisualStyle.CYBERPUNK -> Recipe(Color(0xFFFF4FD8), Color(0xFF8DF7FF), Color(0xFF090B18), Color(0xFF17152B), Color(0xFF24203D), Color(0xFF604276), Color(0xFFFF4FD8), 9, 1.5f, 3, 8, 3, 14, 10, KlyroCardDensity.COMPACT, KlyroSurfaceTreatment.NEON, FontWeight.Bold, 1f, Color(0xFF35204A), Color(0xFF17152B))
  }

  fun resolve(style: KlyroVisualStyle, mode: KlyroColorMode): KlyroThemeSpec {
    val r = recipe(style)
    val light = mode == KlyroColorMode.LIGHT
    val amoled = mode == KlyroColorMode.AMOLED
    val background = when { light -> Color(0xFFF4F5F8); amoled -> Color.Black; else -> r.darkBackground }
    val surface = when {
      light -> when (style) {
        KlyroVisualStyle.GLASSMORPHISM -> Color(0xDFFFFFFF)
        KlyroVisualStyle.NEUMORPHISM -> Color(0xFFE8EAF0)
        KlyroVisualStyle.CLAYMORPHISM -> Color(0xFFFFF0F5)
        KlyroVisualStyle.SKEUOMORPHISM -> Color(0xFFF0E8DA)
        else -> Color.White
      }
      amoled -> Color(0xFF050505)
      else -> r.darkSurface
    }
    val elevated = when {
      light -> when (style) {
        KlyroVisualStyle.NEUMORPHISM -> Color(0xFFF0F1F6)
        KlyroVisualStyle.CLAYMORPHISM -> Color(0xFFFFF7FA)
        KlyroVisualStyle.SKEUOMORPHISM -> Color(0xFFFFF5E5)
        else -> Color.White
      }
      amoled -> Color(0xFF101010)
      else -> r.darkElevated
    }
    val outline = if (light) Color(0xFF737987).copy(alpha = if (style == KlyroVisualStyle.BRUTALISM) .9f else .32f) else r.outline
    val onSurface = if (light) Color(0xFF191B22) else Color(0xFFF4F3FA)
    val secondary = if (light) Color(0xFF626875) else Color(0xFFB7B5C2)
    val gradientStart = if (light) r.gradientStart.copy(alpha = .14f) else r.gradientStart
    val gradientEnd = if (light) surface else r.gradientEnd
    return KlyroThemeSpec(
      style, mode, background, surface, elevated, r.accent, r.accentVariant, outline,
      onSurface, secondary, r.radius.dp, r.border.dp, r.elevation.dp, r.shadow.dp,
      r.secondaryShadow.dp, r.glow.copy(alpha = if (light) .18f else .28f), r.padding.dp,
      r.spacing.dp, r.density, r.treatment, r.weight, if (light) .94f else r.surfaceAlpha,
      gradientStart, gradientEnd,
      if (light) Color(0xFFF9FAFC) else r.gradientStart.copy(alpha = .28f),
      if (light) Color(0xFFE9ECF4) else r.gradientEnd.copy(alpha = .22f),
    )
  }
}
