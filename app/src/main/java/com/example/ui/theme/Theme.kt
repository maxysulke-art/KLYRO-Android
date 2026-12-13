package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun KlyroTheme(
  style: KlyroVisualStyle = KlyroVisualStyle.ORION_EXPRESSIVE,
  mode: KlyroColorMode = KlyroColorMode.DARK,
  content: @Composable () -> Unit,
) {
  val spec = ThemeDefinitions.resolve(style, mode)
  val scheme = if (mode == KlyroColorMode.LIGHT) {
    lightColorScheme(
      primary = spec.accent, onPrimary = if (style == KlyroVisualStyle.BOLD_POP_BENTO) Color.Black else Color.White,
      primaryContainer = spec.accentVariant, onPrimaryContainer = spec.textPrimary,
      secondary = spec.accentVariant, onSecondary = spec.textPrimary,
      secondaryContainer = spec.elevatedSurface, onSecondaryContainer = spec.textPrimary,
      background = spec.background, onBackground = spec.textPrimary,
      surface = spec.surface, onSurface = spec.textPrimary,
      surfaceVariant = spec.elevatedSurface, onSurfaceVariant = spec.textSecondary,
      outline = spec.outline, outlineVariant = spec.outline.copy(alpha = .62f),
      error = Color(0xFFBA1A1A),
    )
  } else {
    darkColorScheme(
      primary = spec.accent, onPrimary = if (style == KlyroVisualStyle.BOLD_POP_BENTO) Color.Black else Color(0xFF101017),
      primaryContainer = spec.elevatedSurface, onPrimaryContainer = spec.accentVariant,
      secondary = spec.accentVariant, onSecondary = spec.background,
      secondaryContainer = spec.surface, onSecondaryContainer = spec.textPrimary,
      tertiary = Color(0xFF72DDB8), background = spec.background,
      onBackground = spec.textPrimary, surface = spec.surface, onSurface = spec.textPrimary,
      surfaceVariant = spec.elevatedSurface, onSurfaceVariant = spec.textSecondary,
      outline = spec.outline, outlineVariant = spec.outline.copy(alpha = .68f),
      error = Color(0xFFFF7185),
    )
  }
  val radius = spec.cornerRadius
  CompositionLocalProvider(LocalKlyroThemeSpec provides spec) {
    MaterialTheme(
      colorScheme = scheme,
      typography = Typography.copy(
        titleLarge = Typography.titleLarge.copy(fontWeight = spec.typographyWeight),
        titleMedium = Typography.titleMedium.copy(fontWeight = spec.typographyWeight),
        labelLarge = Typography.labelLarge.copy(fontWeight = spec.typographyWeight),
      ),
      shapes = Shapes(
        extraSmall = RoundedCornerShape((radius.value * .28f).dp),
        small = RoundedCornerShape((radius.value * .55f).dp),
        medium = RoundedCornerShape((radius.value * .76f).dp),
        large = RoundedCornerShape(radius),
        extraLarge = RoundedCornerShape(radius + 8.dp),
      ),
      content = content,
    )
  }
}
