package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class KlyroAccentTheme(
  val title: String,
  val primary: Color,
  val deepGlow: Color,
  val onAccentInk: Color,
) {
  ELECTRIC_CYAN("Electric Cyan", Color(0xFF38BDF8), Color(0xFF0EA5E9), Color(0xFF04131C)),
  EMERALD_MINT("Emerald Mint", Color(0xFF34D399), Color(0xFF10B981), Color(0xFF041710)),
  ROYAL_VIOLET("Royal Violet", Color(0xFFA78BFA), Color(0xFF8B5CF6), Color(0xFF120726)),
  CRIMSON_CORAL("Crimson Coral", Color(0xFFFB7185), Color(0xFFF43F5E), Color(0xFF1F050B)),
  SOLAR_AMBER("Solar Amber", Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFF1C1202)),
}
