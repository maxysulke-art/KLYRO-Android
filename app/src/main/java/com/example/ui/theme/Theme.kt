package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KlyroDarkColorScheme =
  darkColorScheme(
    primary = KlyroPurple,
    onPrimary = KlyroVoid,
    primaryContainer = KlyroPurpleContainer,
    onPrimaryContainer = KlyroPurpleSoft,
    secondary = KlyroPurpleSoft,
    onSecondary = KlyroVoid,
    secondaryContainer = KlyroSurfaceHighest,
    onSecondaryContainer = KlyroTextPrimary,
    tertiary = KlyroMint,
    onTertiary = KlyroVoid,
    tertiaryContainer = KlyroMintContainer,
    onTertiaryContainer = KlyroMint,
    background = KlyroVoid,
    onBackground = KlyroTextPrimary,
    surface = KlyroCharcoal,
    onSurface = KlyroTextPrimary,
    surfaceVariant = KlyroSurfaceElevated,
    onSurfaceVariant = KlyroTextSecondary,
    surfaceContainerLowest = KlyroVoid,
    surfaceContainerLow = KlyroCharcoal,
    surfaceContainer = KlyroSurface,
    surfaceContainerHigh = KlyroSurfaceElevated,
    surfaceContainerHighest = KlyroSurfaceHighest,
    outline = KlyroOutline,
    outlineVariant = KlyroOutline.copy(alpha = 0.6f),
    error = KlyroCoral,
    onError = KlyroVoid,
    errorContainer = KlyroCoralContainer,
    onErrorContainer = KlyroCoral,
  )

val KlyroShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun KlyroTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = KlyroDarkColorScheme,
    typography = Typography,
    shapes = KlyroShapes,
    content = content,
  )
}
