package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KlyroSurfaceTreatment
import com.example.ui.theme.KlyroVisualStyle
import com.example.ui.theme.LocalKlyroThemeSpec

private fun organicPath(width: Float, height: Float, lobes: Int = 10): Path {
  val path = Path()
  val cx = width / 2f
  val cy = height / 2f
  val radius = minOf(width, height) * .47f
  val points = 180
  for (i in 0..points) {
    val angle = (Math.PI * 2.0 * i / points).toFloat()
    val wave = 1f + .105f * kotlin.math.cos(lobes * angle)
    val x = cx + kotlin.math.cos(angle) * radius * wave
    val y = cy + kotlin.math.sin(angle) * radius * wave
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
  }
  path.close()
  return path
}

@Composable
fun KlyroOrganicIconBadge(
  icon: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: androidx.compose.ui.unit.Dp = 48.dp,
  tint: Color = MaterialTheme.colorScheme.onSurface,
) {
  val spec = LocalKlyroThemeSpec.current
  val treatment = spec.surfaceTreatment
  val badgeShape = when (spec.style) {
    KlyroVisualStyle.NEOBRUTALISM -> RoundedCornerShape(10.dp)
    KlyroVisualStyle.LIQUID_GLASS -> CircleShape
    KlyroVisualStyle.SOFT_NEUMORPHISM -> RoundedCornerShape(17.dp)
    KlyroVisualStyle.BOLD_POP_BENTO -> RoundedCornerShape(13.dp)
    KlyroVisualStyle.FLAT_EDITORIAL -> RoundedCornerShape(15.dp)
    else -> CircleShape
  }
  Box(
    modifier = modifier.size(size).then(
      if (spec.style == KlyroVisualStyle.NEOBRUTALISM) Modifier.shadow(0.dp, badgeShape, clip = false)
      else Modifier
    ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.matchParentSize()) {
      val rect = Size(this.size.width, this.size.height)
      when (treatment) {
        KlyroSurfaceTreatment.ORGANIC -> drawPath(
          organicPath(rect.width, rect.height, 10),
          brush = Brush.linearGradient(listOf(Color(0xFFB8F0C8), Color(0xFF6EBE92))),
        )
        KlyroSurfaceTreatment.NEOBRUTAL -> {
          drawRoundRect(Color.Black, topLeft = Offset(4.dp.toPx(), 4.dp.toPx()), size = rect, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
          drawRoundRect(Color(0xFFFFD426), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
          drawRoundRect(Color.Black, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))
        }
        KlyroSurfaceTreatment.NEUMORPHIC -> {
          drawRoundRect(Color.White.copy(alpha = .65f), topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()), size = rect, cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
          drawRoundRect(Color.Black.copy(alpha = .14f), topLeft = Offset(2.dp.toPx(), 3.dp.toPx()), size = rect, cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
          drawRoundRect(spec.surface, cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
        }
        KlyroSurfaceTreatment.LIQUID_GLASS -> {
          drawCircle(brush = Brush.linearGradient(listOf(Color(0xFF8CECF2), Color(0xFFC9B7FF), Color(0xFFFFC8B7))))
          drawCircle(Color.White.copy(alpha = .16f), radius = rect.minDimension * .43f)
          drawCircle(Color.White.copy(alpha = .62f), style = Stroke(1.2.dp.toPx()))
        }
        KlyroSurfaceTreatment.POP_BENTO -> {
          drawRoundRect(Color(0xFFDDF948), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))
          drawRoundRect(Color.White, topLeft = Offset(0f, 0f), size = Size(rect.width, 2.dp.toPx()))
        }
        else -> {
          drawRoundRect(Color(0xFF8CB33E).copy(alpha = .18f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(15.dp.toPx()))
          drawRoundRect(Color(0xFF8CB33E).copy(alpha = .55f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(15.dp.toPx()), style = Stroke(1.dp.toPx()))
        }
      }
    }
    Icon(icon, contentDescription, tint = if (spec.style == KlyroVisualStyle.BOLD_POP_BENTO || spec.style == KlyroVisualStyle.NEOBRUTALISM) Color(0xFF171717) else tint, modifier = Modifier.size(size * .43f))
  }
}

@Composable
fun KlyroBentoCard(
  modifier: Modifier = Modifier,
  containerColor: Color? = null,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  showCornerBlob: Boolean = true,
  content: @Composable ColumnScope.() -> Unit,
) {
  val spec = LocalKlyroThemeSpec.current
  val shape = when (spec.style) {
    KlyroVisualStyle.NEOBRUTALISM -> RoundedCornerShape(8.dp)
    KlyroVisualStyle.SOFT_NEUMORPHISM -> RoundedCornerShape(25.dp)
    KlyroVisualStyle.LIQUID_GLASS -> RoundedCornerShape(26.dp)
    KlyroVisualStyle.BOLD_POP_BENTO -> RoundedCornerShape(20.dp)
    KlyroVisualStyle.FLAT_EDITORIAL -> RoundedCornerShape(18.dp)
    else -> RoundedCornerShape(27.dp)
  }
  val brutal = spec.style == KlyroVisualStyle.NEOBRUTALISM
  val rim = spec.style == KlyroVisualStyle.LIQUID_GLASS
  val soft = spec.style == KlyroVisualStyle.SOFT_NEUMORPHISM
  Box(modifier = modifier.fillMaxWidth()) {
    if (brutal) {
      Canvas(Modifier.matchParentSize()) {
        drawRoundRect(
          Color.Black,
          topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
          size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
          cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
        )
      }
    }
    Box(
      Modifier.fillMaxWidth()
        .then(if (brutal) Modifier.padding(end = 4.dp, bottom = 4.dp) else Modifier)
        .shadow(if (brutal) 0.dp else if (rim) 12.dp else spec.cardElevation, shape, clip = false)
        .clip(shape)
        .background(containerColor ?: spec.surface)
        .then(if (spec.borderWidth > 0.dp) Modifier.border(spec.borderWidth, spec.outline, shape) else Modifier)
        .then(if (rim) Modifier.border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF8CECF2), Color(0xFFC9B7FF), Color(0xFFFFC8B7))), shape) else Modifier)
    ) {
      if (brutal) {
        Box(Modifier.align(Alignment.TopStart).padding(start = 18.dp).width(56.dp).height(6.dp)
          .background(spec.accent, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)))
      }
      if (soft) {
        Canvas(Modifier.matchParentSize()) {
          drawRoundRect(Color.White.copy(alpha = if (spec.isLight) .48f else .10f),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()), size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(25.dp.toPx()), style = Stroke(1.dp.toPx()))
          drawRoundRect(Color.Black.copy(alpha = if (spec.isLight) .12f else .30f),
            topLeft = Offset(2.dp.toPx(), 3.dp.toPx()), size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(25.dp.toPx()), style = Stroke(1.dp.toPx()))
        }
      }
      if (showCornerBlob && spec.style == KlyroVisualStyle.ORION_EXPRESSIVE) {
        Canvas(Modifier.matchParentSize()) {
          val blob = Path().apply {
            moveTo(size.width * .72f, 0f)
            cubicTo(size.width * .92f, size.height * .02f, size.width * 1.02f, size.height * .22f, size.width, size.height * .42f)
            lineTo(size.width, 0f)
            close()
          }
          drawPath(blob, color = spec.accentVariant.copy(alpha = .10f))
          drawCircle(spec.accent.copy(alpha = .055f), radius = size.minDimension * .38f, center = Offset(size.width, 0f))
        }
      }
      Column(Modifier.fillMaxWidth().padding(contentPadding), content = content)
    }
  }
}

data class KlyroQuickToggleItem(
  val id: String,
  val title: String,
  val icon: ImageVector,
  val checked: Boolean,
)

@Composable
fun KlyroQuickTogglePill(
  title: String,
  icon: ImageVector,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val spec = LocalKlyroThemeSpec.current
  val active = when (spec.style) {
    KlyroVisualStyle.ORION_EXPRESSIVE -> Color(0xFF7CE3A0)
    KlyroVisualStyle.NEOBRUTALISM -> Color(0xFFFFD426)
    KlyroVisualStyle.SOFT_NEUMORPHISM -> Color(0xFFD7D0F4)
    KlyroVisualStyle.LIQUID_GLASS -> Color(0xFF9BE8F2)
    KlyroVisualStyle.BOLD_POP_BENTO -> Color(0xFFDDF948)
    KlyroVisualStyle.FLAT_EDITORIAL -> Color(0xFF8CB33E)
  }
  val fill = if (checked) active else spec.surface
  val ink = if (checked) Color(0xFF141612) else spec.textPrimary
  val shape = if (spec.style == KlyroVisualStyle.NEOBRUTALISM) RoundedCornerShape(12.dp) else CircleShape
  Row(
    modifier = modifier.fillMaxWidth().height(54.dp).clip(shape).background(fill)
      .then(if (spec.style == KlyroVisualStyle.NEOBRUTALISM) Modifier.border(2.dp, Color.Black, shape) else Modifier)
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
    Text(title, color = ink, style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
    Box(Modifier.size(8.dp).clip(CircleShape).background(if (checked) ink else spec.textSecondary.copy(alpha = .55f)))
  }
}

@Composable
fun KlyroQuickToggleGrid(
  toggles: List<KlyroQuickToggleItem>,
  onToggle: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyVerticalGrid(
    columns = GridCells.Fixed(2), modifier = modifier.height(((toggles.size + 1) / 2 * 76).dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    userScrollEnabled = false,
  ) {
    items(toggles, key = { it.id }) { item ->
      KlyroQuickTogglePill(item.title, item.icon, item.checked, { onToggle(item.id, it) })
    }
  }
}

enum class KlyroPrimaryTab(val label: String, val icon: ImageVector) {
  HOME("Home", Icons.Rounded.Home),
  DOWNLOADER("Downloader", Icons.Rounded.Download),
  EDITOR("Editor", Icons.Rounded.Movie),
  SETTINGS("Settings", Icons.Rounded.Settings)
}

enum class KlyroQuickAction { PASTE_YOUTUBE_URL, IMPORT_LOCAL_MP4 }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun KlyroFloatingNavBar(
  selectedTab: KlyroPrimaryTab,
  onTabSelected: (KlyroPrimaryTab) -> Unit,
  onQuickAction: (KlyroQuickAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val spec = LocalKlyroThemeSpec.current
  var showActions by remember { mutableStateOf(false) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  Row(
    modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.weight(1f).shadow(16.dp, CircleShape).clip(CircleShape)
         .background(when (spec.style) {
          KlyroVisualStyle.ORION_EXPRESSIVE -> Color(0xFF20232D)
          KlyroVisualStyle.BOLD_POP_BENTO -> Color.White
          else -> spec.surface
        })
        .border(1.dp, spec.outline.copy(alpha = .35f), CircleShape)
        .padding(6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      KlyroPrimaryTab.entries.forEach { tab ->
        val selected = selectedTab == tab
        val activeFill = when (spec.style) {
          KlyroVisualStyle.ORION_EXPRESSIVE -> Color(0xFF7CE3A0)
          KlyroVisualStyle.BOLD_POP_BENTO -> Color(0xFFDDF948)
          else -> spec.accent
        }
        Row(
          modifier = Modifier.clip(CircleShape)
            .background(if (selected) activeFill else Color.Transparent)
            .clickable(onClick = { onTabSelected(tab) })
            .padding(horizontal = if (selected) 14.dp else 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(tab.icon, contentDescription = tab.label, tint = if (selected || spec.style == KlyroVisualStyle.BOLD_POP_BENTO) Color(0xFF141612) else spec.textSecondary, modifier = Modifier.size(19.dp))
          if (selected) Text(tab.label, color = Color(0xFF141612), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }
    Box(
      modifier = Modifier.size(54.dp).shadow(10.dp, CircleShape).clip(CircleShape)
        .background(if (spec.style == KlyroVisualStyle.ORION_EXPRESSIVE) Color(0xFF7CE3A0) else spec.accent)
        .clickable { showActions = true },
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Quick actions", tint = Color(0xFF17201A), modifier = Modifier.size(25.dp))
    }
  }
  if (showActions) {
    ModalBottomSheet(onDismissRequest = { showActions = false }, sheetState = sheetState, containerColor = spec.surface) {
      Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Quick actions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(spec.elevatedSurface).clickable {
          showActions = false; onQuickAction(KlyroQuickAction.PASTE_YOUTUBE_URL)
        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          KlyroOrganicIconBadge(Icons.Rounded.ContentPaste, "Paste YouTube URL", size = 42.dp)
          Text("Paste YouTube URL", style = MaterialTheme.typography.titleMedium)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(spec.elevatedSurface).clickable {
          showActions = false; onQuickAction(KlyroQuickAction.IMPORT_LOCAL_MP4)
        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          KlyroOrganicIconBadge(Icons.Rounded.VideoLibrary, "Import Local MP4", size = 42.dp)
          Text("Import Local MP4", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(18.dp))
      }
    }
  }
}

@Composable
fun KlyroPillInput(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  singleLine: Boolean = true,
) {
  val spec = LocalKlyroThemeSpec.current
  val shape = if (spec.style == KlyroVisualStyle.NEOBRUTALISM) RoundedCornerShape(12.dp) else CircleShape
  Row(
    modifier = modifier.fillMaxWidth()
      .then(if (spec.style == KlyroVisualStyle.NEOBRUTALISM) Modifier.padding(end = 4.dp, bottom = 4.dp).shadow(4.dp, shape, clip = false)
        else if (spec.style == KlyroVisualStyle.SOFT_NEUMORPHISM) Modifier.shadow(spec.cardElevation, shape, clip = false) else Modifier)
      .clip(shape).background(spec.elevatedSurface)
      .then(if (spec.borderWidth > 0.dp) Modifier.border(spec.borderWidth, spec.outline, shape) else Modifier)
      .then(if (spec.style == KlyroVisualStyle.LIQUID_GLASS) Modifier.border(1.dp, Brush.linearGradient(listOf(Color(0xFF8CECF2), Color(0xFFC9B7FF), Color(0xFFFFC8B7))), shape) else Modifier)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, tint = spec.accent)
    BasicTextField(
      value = value, onValueChange = onValueChange, singleLine = singleLine,
      textStyle = MaterialTheme.typography.bodyLarge.copy(color = spec.textPrimary),
      modifier = Modifier.weight(1f),
      decorationBox = { inner ->
        Box {
          if (value.isEmpty()) Text(placeholder, color = spec.textSecondary, style = MaterialTheme.typography.bodyLarge)
          inner()
        }
      },
    )
  }
}

@Composable
fun KlyroActionButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
) {
  val spec = LocalKlyroThemeSpec.current
  val shape = if (spec.style == KlyroVisualStyle.NEOBRUTALISM) RoundedCornerShape(12.dp) else CircleShape
  val fill = when (spec.style) {
    KlyroVisualStyle.ORION_EXPRESSIVE -> Color(0xFF7CE3A0)
    KlyroVisualStyle.NEOBRUTALISM -> Color(0xFFFFD426)
    KlyroVisualStyle.BOLD_POP_BENTO -> Color(0xFFDDF948)
    KlyroVisualStyle.FLAT_EDITORIAL -> Color(0xFF8CB33E)
    else -> spec.accent
  }
  val disabledFill = if (spec.isLight) Color(0xFFD9DCD5) else Color(0xFF3A3D45)
  val buttonFill = if (enabled) fill else disabledFill
  val foreground = if (enabled) Color(0xFF141612) else if (spec.isLight) Color(0xFF555B52) else Color(0xFFE2E5E0)
  Row(
    modifier = modifier.fillMaxWidth().height(54.dp)
      .then(if (spec.style == KlyroVisualStyle.NEOBRUTALISM) Modifier.shadow(4.dp, shape, clip = false)
        else if (spec.style == KlyroVisualStyle.SOFT_NEUMORPHISM) Modifier.shadow(spec.cardElevation, shape, clip = false) else Modifier)
      .clip(shape).background(buttonFill)
      .then(if (spec.style == KlyroVisualStyle.NEOBRUTALISM) Modifier.border(2.dp, Color.Black, shape) else Modifier)
      .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, tint = foreground)
      Spacer(Modifier.width(9.dp))
    }
    Text(text, color = foreground, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
  }
}
