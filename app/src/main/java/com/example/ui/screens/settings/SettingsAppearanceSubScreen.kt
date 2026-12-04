package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ArabicFontChoice
import com.example.ui.theme.LocalIslamicColors
import com.example.ui.theme.SupportedFontSizes
import com.example.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsAppearanceSubScreen(
  viewModel: SettingsViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val extra = LocalIslamicColors.current

  val fontStepIndex = SupportedFontSizes.indexOfFirst { it == settings.fontSizeSp }
    .takeIf { it >= 0 } ?: SupportedFontSizes.indexOfFirst { it >= settings.fontSizeSp }.let {
    if (it >= 0) it else 4
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingsSubScreenHeader(
      title = "المظهر والخطوط",
      subtitle = "الألوان، الخطوط العربية، حجم القراءة، وفلتر الضوء الأزرق",
      onBack = onBack,
    )

    ArabesqueCardFrame(
      modifier = Modifier.fillMaxWidth(),
      containerColor = MaterialTheme.colorScheme.surface,
      borderColor = extra.goldAccent,
    ) {
      Column {
        Text(
          text = "معاينة فورية (${settings.fontChoice.labelAr} • درجة ${fontStepIndex + 1}/10)",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
          style = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = settings.fontChoice.fontFamily,
            fontSize = settings.fontSizeSp.sp,
            lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
          ),
        )
      }
    }

    SettingsCardGroup(title = "نمط الألوان والسمة") {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AppThemeMode.entries.take(2).forEach { mode ->
          FilterChip(
            selected = settings.themeMode == mode,
            onClick = { viewModel.setThemeMode(mode) },
            label = { Text(mode.labelAr) },
            modifier = Modifier.weight(1f).testTag("theme_chip_${mode.name}"),
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AppThemeMode.entries.drop(2).forEach { mode ->
          FilterChip(
            selected = settings.themeMode == mode,
            onClick = { viewModel.setThemeMode(mode) },
            label = { Text(mode.labelAr) },
            modifier = Modifier.weight(1f).testTag("theme_chip_${mode.name}"),
          )
        }
      }
    }

    SettingsCardGroup(title = "الخطوط العربية (${ArabicFontChoice.entries.size} خطوط)") {
      ArabicFontChoice.entries.chunked(2).forEach { pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          pair.forEach { font ->
            val selected = settings.fontChoice == font
            Surface(
              modifier = Modifier
                .weight(1f)
                .testTag("font_chip_${font.name}")
                .clickable { viewModel.setFontChoice(font) },
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              shape = RoundedCornerShape(12.dp),
              border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = font.labelAr,
                    fontFamily = font.fontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                  )
                  if (selected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
                  }
                }
                Text(
                  text = font.styleDescAr,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
          if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
      }

      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "حجم الخط: درجة ${fontStepIndex + 1} من 10 (${settings.fontSizeSp} sp)",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { viewModel.setFontSize(SupportedFontSizes[(fontStepIndex - 1).coerceAtLeast(0)]) },
            enabled = fontStepIndex > 0,
            modifier = Modifier.testTag("font_size_decrease"),
          ) { Icon(Icons.Default.Remove, contentDescription = "تصغير الخط") }
          IconButton(
            onClick = { viewModel.setFontSize(SupportedFontSizes[(fontStepIndex + 1).coerceAtMost(SupportedFontSizes.lastIndex)]) },
            enabled = fontStepIndex < SupportedFontSizes.lastIndex,
            modifier = Modifier.testTag("font_size_increase"),
          ) { Icon(Icons.Default.Add, contentDescription = "تكبير الخط") }
        }
      }

      Slider(
        value = fontStepIndex.toFloat(),
        onValueChange = { raw -> viewModel.setFontSize(SupportedFontSizes[raw.roundToInt().coerceIn(0, SupportedFontSizes.lastIndex)]) },
        valueRange = 0f..9f,
        steps = 8,
        modifier = Modifier.testTag("font_size_slider"),
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(SupportedFontSizes.indices.toList()) { idx ->
          val size = SupportedFontSizes[idx]
          FilterChip(
            selected = settings.fontSizeSp == size,
            onClick = { viewModel.setFontSize(size) },
            label = { Text(if (idx == 4) "${idx + 1} (وسط)" else "${idx + 1}", style = MaterialTheme.typography.labelSmall) },
          )
        }
      }

      Text("تباعد الأسطر: ${String.format("%.2f", settings.lineHeightMultiplier)}", style = MaterialTheme.typography.bodyMedium)
      Slider(
        value = settings.lineHeightMultiplier,
        onValueChange = viewModel::setLineHeight,
        valueRange = 1.2f..2.5f,
      )
    }

    SettingsCardGroup(title = "فلتر إزالة الضوء الأزرق (راحة العين)") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تفعيل الفلتر الدافئ", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.blueLightEnabled,
          onCheckedChange = viewModel::setBlueLightEnabled,
          modifier = Modifier.testTag("blue_light_switch"),
        )
      }
      Text("الشدة: ${(settings.blueLightIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
      Slider(
        value = settings.blueLightIntensity,
        onValueChange = viewModel::setBlueLightIntensity,
        valueRange = 0f..1f,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("جدولة تلقائية ليلاً (6م - 6ص)", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.blueLightAutoSchedule,
          onCheckedChange = viewModel::setBlueLightAutoSchedule,
        )
      }
    }
    Spacer(Modifier.height(16.dp))
  }
}
