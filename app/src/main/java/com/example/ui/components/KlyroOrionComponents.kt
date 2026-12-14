package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalKlyroThemeSpec

private fun organicPath(width: Float, height: Float, lobes: Int = 10): Path {
  val path = Path()
  val cx = width / 2f
  val cy = height / 2f
  val radius = minOf(width, height) * .47f
  for (i in 0..180) {
    val angle = (Math.PI * 2.0 * i / 180).toFloat()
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
  Box(modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(Modifier.matchParentSize()) {
      drawPath(organicPath(this.size.width, this.size.height), brush = Brush.linearGradient(
        listOf(Color(0xFFB8F0C8), Color(0xFF6EBE92)),
      ))
    }
    Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * .43f))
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
  androidx.compose.material3.Surface(
    modifier = modifier.fillMaxWidth().shadow(spec.cardElevation, RoundedCornerShape(27.dp)),
    shape = RoundedCornerShape(27.dp),
    color = containerColor ?: spec.surface,
    border = if (spec.borderWidth > 0.dp) androidx.compose.foundation.BorderStroke(spec.borderWidth, spec.outline) else null,
  ) {
    Column(Modifier.fillMaxWidth().padding(contentPadding), content = content)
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
  val fill = if (checked) Color(0xFF7CE3A0) else spec.surface
  val ink = if (checked) spec.onAccentInk else spec.textPrimary
  Row(
    modifier = modifier.fillMaxWidth().height(54.dp).clip(CircleShape).background(fill)
      .clickable { onCheckedChange(!checked) }.padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
    Text(title, color = ink, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
      maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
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
    columns = GridCells.Fixed(2),
    modifier = modifier.height(((toggles.size + 1) / 2 * 76).dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    userScrollEnabled = false,
  ) {
    items(toggles, key = { it.id }) { item ->
      KlyroQuickTogglePill(item.title, item.icon, item.checked, onCheckedChange = { onToggle(item.id, it) })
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
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.weight(1f).shadow(16.dp, CircleShape).clip(CircleShape)
        .background(Brush.verticalGradient(listOf(Color(0xFF232D38), Color(0xFF141A20)))).border(1.dp, spec.outline.copy(alpha = .35f), CircleShape)
        .padding(6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      KlyroPrimaryTab.entries.forEach { tab ->
        val selected = selectedTab == tab
        Row(
          modifier = Modifier.clip(CircleShape)
            .background(if (selected) spec.accent else Color.Transparent)
            .clickable { onTabSelected(tab) }
            .padding(horizontal = if (selected) 14.dp else 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(tab.icon, contentDescription = tab.label, tint = if (selected) spec.onAccentInk else spec.textSecondary, modifier = Modifier.size(19.dp))
          if (selected) Text(tab.label, color = spec.onAccentInk, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }
    Box(
      modifier = Modifier.size(54.dp).shadow(10.dp, CircleShape).clip(CircleShape)
        .background(Color(0xFF7CE3A0)).clickable { showActions = true },
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Quick actions", tint = spec.onAccentInk, modifier = Modifier.size(25.dp))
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
  Row(
    modifier = modifier.fillMaxWidth().clip(CircleShape).background(spec.elevatedSurface)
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
  Row(
    modifier = modifier.fillMaxWidth().height(54.dp).clip(CircleShape)
      .background(if (enabled) Brush.verticalGradient(listOf(spec.accent.copy(alpha = .95f), spec.accentVariant)) else Brush.verticalGradient(listOf(Color(0xFF3A3D45), Color(0xFF242830))))
      .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, tint = if (enabled) spec.onAccentInk else Color(0xFFE2E5E0))
      Spacer(Modifier.width(9.dp))
    }
    Text(text, color = if (enabled) spec.onAccentInk else Color(0xFFE2E5E0), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
  }
}
