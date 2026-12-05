package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.QuranMetaSeedData
import com.example.data.seed.SeerahSeedData
import com.example.service.AdhanMuezzinOption
import com.example.viewmodel.QuranViewMode
import com.example.viewmodel.SettingsViewModel

@Composable
fun SettingsMenuScreen(
  viewModel: SettingsViewModel,
  onOpenAppearance: () -> Unit,
  onOpenAudio: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenReading: () -> Unit,
  onOpenBackup: () -> Unit,
  onOpenAbout: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

  val currentReciter = QuranMetaSeedData.reciters.firstOrNull { it.id == settings.selectedReciterId }
  val currentTafsir = QuranMetaSeedData.tafsirs.firstOrNull { it.id == settings.selectedTafsirId }
  val currentCity = SeerahSeedData.presetCities.getOrElse(settings.selectedCityIndex) { SeerahSeedData.presetCities.first() }
  val viewModeLabel = QuranViewMode.entries.firstOrNull { it.name == settings.defaultQuranViewMode }?.labelAr ?: "قائمة الآيات"
  val adhanLabel = AdhanMuezzinOption.fromId(settings.adhanSoundId).labelAr

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = "الإعدادات",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp),
      )
      Text(
        text = "تخصيص المظهر والصوتيات والتنبيهات والقراءة والنسخ الاحتياطي",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (settings.adhanFallbackNotice.isNotBlank()) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = settings.adhanFallbackNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { viewModel.clearAdhanFallbackNotice() }) {
              Text("حسناً")
            }
          }
        }
      }
    }

    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          SettingsMenuRow(
            title = "المظهر والخطوط",
            subtitle = "${settings.themeMode.labelAr} • ${settings.fontChoice.labelAr} • حجم ${settings.fontSizeSp}",
            icon = Icons.Default.Palette,
            testTag = "settings_menu_appearance",
            onClick = onOpenAppearance,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          SettingsMenuRow(
            title = "الصوت والنطق والأذان",
            subtitle = "${currentReciter?.nameAr ?: "القارئ"} • ${settings.downloadQualityKbps} kbps • ${ttsState.activeEngineTier.shortLabelAr} • $adhanLabel",
            icon = Icons.Default.GraphicEq,
            testTag = "settings_menu_audio",
            onClick = onOpenAudio,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          SettingsMenuRow(
            title = "التنبيهات والأذكار والصلاة",
            subtitle = "${currentCity.nameAr} • تنبيه قبل الصلاة: ${if (settings.prePrayerAlertEnabled) "${settings.prePrayerOffsetMinutes} د" else "متوقف"} • نافذة الأذكار: ${if (settings.adhkarPopupEnabled) "مفعّلة" else "متوقفة"}",
            icon = Icons.Default.NotificationsActive,
            testTag = "settings_menu_notifications",
            onClick = onOpenNotifications,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          SettingsMenuRow(
            title = "القراءة والمصحف",
            subtitle = "النمط: $viewModeLabel • ${currentTafsir?.nameAr ?: "التفسير"}",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            testTag = "settings_menu_reading",
            onClick = onOpenReading,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          SettingsMenuRow(
            title = "البيانات والنسخ الاحتياطي",
            subtitle = "تصدير واستيراد السجل الشخصي، مسح الكاش المؤقت، وإعادة الضبط",
            icon = Icons.Default.Backup,
            testTag = "settings_menu_backup",
            onClick = onOpenBackup,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          SettingsMenuRow(
            title = "عن التطبيق والأذونات",
            subtitle = "الإصدار 2.0 • المصادر الموثوقة، الخصوصية، وحالة الأذونات",
            icon = Icons.Default.Info,
            testTag = "settings_menu_about",
            onClick = onOpenAbout,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsMenuRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
) {
  ListItem(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(testTag),
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    leadingContent = {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.size(42.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(9.dp),
        )
      }
    },
    headlineContent = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
    },
    supportingContent = {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    trailingContent = {
      Icon(
        imageVector = Icons.Filled.KeyboardArrowLeft,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
  )
}

@Composable
internal fun SettingsSubScreenHeader(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_sub_back")) {
      Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
    }
    Spacer(Modifier.width(4.dp))
    Column {
      Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
internal fun SettingsCardGroup(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
      content()
    }
  }
}
