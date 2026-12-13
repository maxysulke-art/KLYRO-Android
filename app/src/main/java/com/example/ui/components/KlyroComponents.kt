package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KlyroAmber
import com.example.ui.theme.KlyroAmberContainer
import com.example.ui.theme.KlyroDisplayFontFamily
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.KlyroOutline
import com.example.ui.theme.KlyroPurple
import com.example.ui.theme.KlyroPurpleContainer
import com.example.ui.theme.KlyroPurpleDeep
import com.example.ui.theme.KlyroPurpleSoft
import com.example.ui.theme.KlyroSurface
import com.example.ui.theme.KlyroSurfaceElevated
import com.example.ui.theme.KlyroSurfaceHighest
import com.example.ui.theme.KlyroTextMuted
import com.example.ui.theme.KlyroTextPrimary
import com.example.ui.theme.KlyroTextSecondary
import com.example.ui.theme.KlyroVoid

@Composable
fun KlyroLogoMark(modifier: Modifier = Modifier, size: Dp = 32.dp) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(10.dp))
        .background(
          Brush.linearGradient(
            colors = listOf(KlyroPurpleContainer, KlyroSurfaceElevated),
          )
        )
        .border(1.dp, KlyroPurple.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
      val w = this.size.width
      val h = this.size.height
      // Left vertical prism bar of K
      drawRect(
        color = KlyroTextPrimary,
        topLeft = Offset(0f, 0f),
        size = androidx.compose.ui.geometry.Size(w * 0.24f, h),
      )
      // Glowing violet play-cut triangle forming the K chevron
      val triangle =
        Path().apply {
          moveTo(w * 0.36f, h * 0.14f)
          lineTo(w * 0.96f, h * 0.50f)
          lineTo(w * 0.36f, h * 0.86f)
          close()
        }
      drawPath(
        path = triangle,
        brush = Brush.linearGradient(listOf(KlyroPurpleSoft, KlyroPurple, KlyroPurpleDeep)),
      )
    }
  }
}

@Composable
fun KlyroTopBar(
  title: String,
  subtitle: String,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  trailingBadgeText: String = "",
  onSettings: (() -> Unit)? = null,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(KlyroVoid, KlyroVoid.copy(alpha = 0.92f), Color.Transparent),
          )
        )
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        if (onBack != null) {
          IconButton(
            onClick = onBack,
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(KlyroSurfaceElevated)
                .border(1.dp, KlyroOutline, CircleShape)
                .testTag("top_bar_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Navigate back",
              tint = KlyroTextPrimary,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
        } else {
          KlyroLogoMark(size = 38.dp)
          Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
              Text(
                text = "KLYRO",
                fontFamily = KlyroDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
                color = KlyroPurpleSoft,
              )
              Text(
                text = "  •  ",
                color = KlyroTextMuted,
                fontSize = 11.sp,
              )
            }
            Text(
              text = subtitle.uppercase(),
              fontFamily = KlyroMonoFontFamily,
              fontSize = 10.sp,
              letterSpacing = 1.2.sp,
              color = KlyroTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = KlyroTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      if (onSettings != null) {
        IconButton(
          onClick = onSettings,
          modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Icon(imageVector = Icons.Rounded.Tune, contentDescription = "Customize appearance", tint = MaterialTheme.colorScheme.primary)
        }
      } else if (trailingBadgeText.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            text = trailingBadgeText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
fun KlyroStudioCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = KlyroSurface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (highlighted) KlyroPurple.copy(alpha = 0.55f) else KlyroOutline,
      ),
    tonalElevation = if (highlighted) 4.dp else 1.dp,
  ) {
    Column(
      modifier =
        Modifier
          .background(
            Brush.verticalGradient(
              colors =
                if (highlighted) {
                  listOf(KlyroPurpleContainer.copy(alpha = 0.32f), KlyroSurface)
                } else {
                  listOf(KlyroSurfaceElevated.copy(alpha = 0.35f), KlyroSurface)
                }
            )
          )
          .padding(contentPadding),
      content = content,
    )
  }
}

@Composable
fun PrototypeNoticeBanner(
  text: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = KlyroAmberContainer.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, KlyroAmber.copy(alpha = 0.32f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Info,
        contentDescription = "Prototype notice",
        tint = KlyroAmber,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = KlyroTextSecondary,
      )
    }
  }
}

@Composable
fun KlyroTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  singleLine: Boolean = true,
  isMonospace: Boolean = false,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = singleLine,
    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    placeholder = {
      Text(
        text = placeholder,
        style =
          if (isMonospace) {
            MaterialTheme.typography.bodyMedium.copy(fontFamily = KlyroMonoFontFamily)
          } else {
            MaterialTheme.typography.bodyMedium
          },
        color = KlyroTextMuted,
      )
    },
    leadingIcon =
      leadingIcon?.let { icon ->
        {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = KlyroPurpleSoft,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    trailingIcon = trailingContent,
    textStyle =
      if (isMonospace) {
        MaterialTheme.typography.bodyMedium.copy(
          fontFamily = KlyroMonoFontFamily,
          color = KlyroTextPrimary,
        )
      } else {
        MaterialTheme.typography.bodyLarge.copy(color = KlyroTextPrimary)
      },
    shape = RoundedCornerShape(com.example.ui.theme.LocalKlyroThemeSpec.current.cornerRadius * 0.65f),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = MaterialTheme.colorScheme.outline,
      focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
      unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
      focusedLabelColor = MaterialTheme.colorScheme.primary,
      unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
      cursorColor = MaterialTheme.colorScheme.primary,
    ),
    modifier = modifier.fillMaxWidth(),
  )
}

@Composable
fun KlyroPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = KlyroPurple,
        contentColor = KlyroVoid,
        disabledContainerColor = KlyroSurfaceHighest,
        disabledContentColor = KlyroTextMuted,
      ),
    modifier = modifier.fillMaxWidth().height(52.dp),
  ) {
    if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
  }
}

@Composable
fun KlyroSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  isDestructive: Boolean = false,
  enabled: Boolean = true,
) {
  val tint = if (isDestructive) com.example.ui.theme.KlyroCoral else KlyroTextPrimary
  val borderColor =
    if (isDestructive) com.example.ui.theme.KlyroCoral.copy(alpha = 0.5f) else KlyroOutline
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, borderColor),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    colors =
      ButtonDefaults.outlinedButtonColors(
        containerColor = KlyroSurfaceElevated.copy(alpha = 0.6f),
        contentColor = tint,
      ),
    modifier = modifier.height(50.dp),
  ) {
    if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(text = text, style = MaterialTheme.typography.labelLarge)
  }
}

/** Adaptive card surface driven by the active structural theme. */
@Composable
fun KlyroCard(
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  val shape = RoundedCornerShape(spec.cornerRadius)
  val elevated = modifier
    .then(if (spec.secondaryShadowElevation > 0.dp) Modifier.shadow(spec.secondaryShadowElevation, shape, clip = false) else Modifier)
    .then(if (spec.shadowElevation > 0.dp) Modifier.shadow(spec.shadowElevation, shape, clip = false) else Modifier)
  Surface(
    onClick = onClick ?: {},
    enabled = onClick != null,
    modifier = elevated.fillMaxWidth(),
    shape = shape,
    color = spec.surface.copy(alpha = spec.surfaceAlpha),
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = if (spec.borderWidth > 0.dp) BorderStroke(spec.borderWidth, spec.outline) else null,
    tonalElevation = spec.cardElevation,
    shadowElevation = spec.cardElevation,
  ) {
    Column(
      Modifier.background(
        when (spec.surfaceTreatment) {
          com.example.ui.theme.KlyroSurfaceTreatment.GLASS,
          com.example.ui.theme.KlyroSurfaceTreatment.AURORA,
          com.example.ui.theme.KlyroSurfaceTreatment.NEON -> Brush.linearGradient(listOf(spec.gradientStart, spec.gradientEnd))
          com.example.ui.theme.KlyroSurfaceTreatment.SOFT_DEPTH,
          com.example.ui.theme.KlyroSurfaceTreatment.CLAY,
          com.example.ui.theme.KlyroSurfaceTreatment.MATERIAL -> Brush.verticalGradient(listOf(spec.gradientStart, spec.gradientEnd))
          else -> Brush.verticalGradient(listOf(spec.surface, spec.elevatedSurface))
        }
      ).padding(contentPadding ?: PaddingValues(spec.cardPadding)),
      content = content,
    )
  }
}

@Composable
fun KlyroButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  outlined: Boolean = false,
) {
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  val shape = RoundedCornerShape(spec.cornerRadius * .72f)
  if (outlined) {
    OutlinedButton(
      onClick = onClick, enabled = enabled, modifier = modifier.height(50.dp), shape = shape,
      border = BorderStroke(spec.borderWidth.coerceAtLeast(1.dp), spec.outline),
      colors = ButtonDefaults.outlinedButtonColors(containerColor = spec.surface, contentColor = spec.accent),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
      if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
      Text(text, fontWeight = spec.typographyWeight)
    }
  } else {
    Button(
      onClick = onClick, enabled = enabled, modifier = modifier.height(52.dp), shape = shape,
      colors = ButtonDefaults.buttonColors(
        containerColor = spec.accent,
        contentColor = if (spec.isLight) Color.White else Color(0xFF101017),
        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
      if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
      Text(text, fontWeight = spec.typographyWeight)
    }
  }
}

@Composable
fun KlyroSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  androidx.compose.material3.Switch(
    checked = checked, onCheckedChange = onCheckedChange, enabled = enabled, modifier = modifier,
    colors = androidx.compose.material3.SwitchDefaults.colors(
      checkedThumbColor = Color.White, checkedTrackColor = spec.accent, checkedBorderColor = spec.accent,
      uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
      uncheckedTrackColor = spec.surface, uncheckedBorderColor = spec.outline,
    ),
  )
}

@Composable
fun KlyroDropdown(
  selected: String, options: List<String>, onSelected: (String) -> Unit,
  modifier: Modifier = Modifier, label: String? = null, enabled: Boolean = true,
) {
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  val expanded = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
  Box(modifier = modifier) {
    OutlinedButton(
      onClick = { expanded.value = true }, enabled = enabled,
      shape = RoundedCornerShape(spec.cornerRadius * .65f),
      border = BorderStroke(spec.borderWidth.coerceAtLeast(1.dp), spec.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (!label.isNullOrBlank()) Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(selected, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
      }
      Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Show options", tint = spec.accent)
    }
    androidx.compose.material3.DropdownMenu(
      expanded = expanded.value, onDismissRequest = { expanded.value = false },
      modifier = Modifier.background(MaterialTheme.colorScheme.surface),
    ) {
      options.forEach { option ->
        androidx.compose.material3.DropdownMenuItem(
          text = { Text(option) },
          onClick = { expanded.value = false; onSelected(option) },
        )
      }
    }
  }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun KlyroBottomSheet(
  visible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!visible) return
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  androidx.compose.material3.ModalBottomSheet(
    onDismissRequest = onDismiss, modifier = modifier,
    shape = RoundedCornerShape(topStart = spec.cornerRadius, topEnd = spec.cornerRadius),
    containerColor = spec.surface, contentColor = MaterialTheme.colorScheme.onSurface,
    scrimColor = Color.Black.copy(alpha = .56f),
  ) {
    Column(
      Modifier.fillMaxWidth().padding(horizontal = spec.cardPadding, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(spec.componentSpacing), content = content,
    )
  }
}

@Composable
fun KlyroDialog(
  visible: Boolean, title: String, message: String,
  confirmText: String = "Continue", dismissText: String = "Cancel",
  onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
  if (!visible) return
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  androidx.compose.material3.AlertDialog(
    onDismissRequest = onDismiss, shape = RoundedCornerShape(spec.cornerRadius),
    containerColor = spec.surface,
    title = { Text(title, fontWeight = spec.typographyWeight) },
    text = { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText, color = spec.accent) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText) } },
  )
}

@Composable
fun KlyroProgressBar(progress: Float, modifier: Modifier = Modifier, showLabel: Boolean = false) {
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (showLabel) Text("${(progress.coerceIn(0f, 1f) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    androidx.compose.material3.LinearProgressIndicator(
      progress = progress.coerceIn(0f, 1f),
      modifier = Modifier.fillMaxWidth().height(if (spec.density == com.example.ui.theme.KlyroCardDensity.COMPACT) 4.dp else 6.dp).clip(RoundedCornerShape(50)),
      color = spec.accent, trackColor = spec.outline.copy(alpha = .32f),
    )
  }
}

@Composable
fun KlyroSectionHeader(
  title: String, subtitle: String? = null, modifier: Modifier = Modifier,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val spec = com.example.ui.theme.LocalKlyroThemeSpec.current
  Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = spec.typographyWeight)
      if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (trailingContent != null) trailingContent()
  }
}
