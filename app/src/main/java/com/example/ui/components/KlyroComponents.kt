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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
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
  trailingBadgeText: String = "UI PROTOTYPE",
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
      } else {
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
    shape = RoundedCornerShape(14.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = KlyroPurple,
        unfocusedBorderColor = KlyroOutline,
        focusedContainerColor = KlyroVoid.copy(alpha = 0.65f),
        unfocusedContainerColor = KlyroVoid.copy(alpha = 0.45f),
        focusedLabelColor = KlyroPurpleSoft,
        unfocusedLabelColor = KlyroTextSecondary,
        cursorColor = KlyroPurple,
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
