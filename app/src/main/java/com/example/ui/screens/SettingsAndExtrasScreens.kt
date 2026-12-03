package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BookmarkItemType
import com.example.data.seed.QuranMetaSeedData
import com.example.data.seed.SeerahSeedData
import com.example.service.NeuralVoiceOption
import com.example.service.PrayerCalcMethod
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.components.ShareCardGenerator
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ArabicFontChoice
import com.example.ui.theme.LocalIslamicColors
import com.example.ui.theme.SupportedFontSizes
import com.example.viewmodel.HomeAndSearchViewModel
import com.example.viewmodel.QuranViewMode
import com.example.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  onOpenLegalGuide: (Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val extra = LocalIslamicColors.current
  val context = LocalContext.current
  var showReciterDialog by remember { mutableStateOf(false) }
  var showTafsirDialog by remember { mutableStateOf(false) }
  var showCityDialog by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      viewModel.setDailyReminder(true)
      viewModel.sendTestReminder()
      Toast.makeText(context, "تم تفعيل الإشعارات التذكيرية بنجاح", Toast.LENGTH_SHORT).show()
    } else {
      Toast.makeText(context, "يرجى السماح بالإشعارات من إعدادات الجهاز لاستقبال التذكيرات", Toast.LENGTH_LONG).show()
    }
  }

  fun ensureNotificationPermissionAndRun(action: () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        return
      }
    }
    action()
  }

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
    Text(
      text = "الإعدادات والتخصيص الشامل",
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.primary,
    )

    // Live Instant Preview Card
    ArabesqueCardFrame(
      modifier = Modifier.fillMaxWidth(),
      containerColor = MaterialTheme.colorScheme.surface,
      borderColor = extra.goldAccent,
    ) {
      Column {
        Text(
          text = "معاينة فورية للنص والمظهر (${settings.fontChoice.labelAr} • درجة ${fontStepIndex + 1}/10)",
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

    // Theme Mode
    SettingsSectionCard(title = "المظهر والألوان (تباين عالٍ)") {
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

    // 10 Locally Bundled Arabic Fonts + 10 Font Size Levels + Line Height + Reading Screen Options
    SettingsSectionCard(title = "الخطوط العربية (${ArabicFontChoice.entries.size} خطوط) و 10 درجات للحجم") {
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
          if (pair.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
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
            onClick = {
              val prev = (fontStepIndex - 1).coerceAtLeast(0)
              viewModel.setFontSize(SupportedFontSizes[prev])
            },
            enabled = fontStepIndex > 0,
            modifier = Modifier.testTag("font_size_decrease"),
          ) {
            Icon(Icons.Default.Remove, contentDescription = "تصغير الخط")
          }
          IconButton(
            onClick = {
              val next = (fontStepIndex + 1).coerceAtMost(SupportedFontSizes.lastIndex)
              viewModel.setFontSize(SupportedFontSizes[next])
            },
            enabled = fontStepIndex < SupportedFontSizes.lastIndex,
            modifier = Modifier.testTag("font_size_increase"),
          ) {
            Icon(Icons.Default.Add, contentDescription = "تكبير الخط")
          }
        }
      }

      Slider(
        value = fontStepIndex.toFloat(),
        onValueChange = { raw ->
          val idx = raw.roundToInt().coerceIn(0, SupportedFontSizes.lastIndex)
          viewModel.setFontSize(SupportedFontSizes[idx])
        },
        valueRange = 0f..9f,
        steps = 8,
        modifier = Modifier.testTag("font_size_slider"),
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(SupportedFontSizes.indices.toList()) { idx ->
          val size = SupportedFontSizes[idx]
          FilterChip(
            selected = settings.fontSizeSp == size,
            onClick = { viewModel.setFontSize(size) },
            label = {
              Text(
                text = if (idx == 4) "${idx + 1} (وسط)" else "${idx + 1}",
                style = MaterialTheme.typography.labelSmall,
              )
            },
          )
        }
      }

      Spacer(Modifier.height(6.dp))
      Text("تباعد الأسطر: ${String.format("%.2f", settings.lineHeightMultiplier)}", style = MaterialTheme.typography.bodyMedium)
      Slider(
        value = settings.lineHeightMultiplier,
        onValueChange = { viewModel.setLineHeight(it) },
        valueRange = 1.2f..2.5f,
      )
      Spacer(Modifier.height(6.dp))
      Text("نمط عرض المصحف الافتراضي:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        QuranViewMode.entries.forEach { mode ->
          FilterChip(
            selected = settings.defaultQuranViewMode == mode.name,
            onClick = { viewModel.setDefaultQuranViewMode(mode.name) },
            label = { Text(mode.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            modifier = Modifier.weight(1f).testTag("settings_quran_mode_${mode.name}"),
          )
        }
      }

      val defaultTafsir = QuranMetaSeedData.tafsirs.firstOrNull { it.id == settings.selectedTafsirId }
      OutlinedButton(
        onClick = { showTafsirDialog = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_tafsir_picker_btn"),
      ) {
        Text("التفسير الافتراضي: ${defaultTafsir?.nameAr ?: settings.selectedTafsirId}")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("عرض مضغوط للقوائم", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = settings.compactReadingMode, onCheckedChange = viewModel::setCompactMode)
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("إبقاء الشاشة مضاءة أثناء القراءة", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.keepScreenOn,
          onCheckedChange = viewModel::setKeepScreenOn,
          modifier = Modifier.testTag("keep_screen_on_switch"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text("إظهار التشكيل في التفاسير والشروح", style = MaterialTheme.typography.bodyMedium)
          Text(
            text = "القرآن الكريم والأحاديث النبوية يحتفظان بالتشكيل افتراضياً دائماً.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.showDiacriticsInExplanations,
          onCheckedChange = viewModel::setShowDiacriticsInExplanations,
          modifier = Modifier.testTag("diacritics_explanations_switch"),
        )
      }
    }

    // Blue Light Filter
    SettingsSectionCard(title = "فلتر إزالة الضوء الأزرق (راحة العين)") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تفعيل الفلتر الدافئ", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.blueLightEnabled,
          onCheckedChange = { enabled ->
            viewModel.setBlueLightFilter(enabled, settings.blueLightIntensity, settings.blueLightAutoSchedule)
          },
          modifier = Modifier.testTag("blue_light_switch"),
        )
      }
      Text("الشدة: ${(settings.blueLightIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
      Slider(
        value = settings.blueLightIntensity,
        onValueChange = { intensity ->
          viewModel.setBlueLightFilter(settings.blueLightEnabled, intensity, settings.blueLightAutoSchedule)
        },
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
          onCheckedChange = { auto ->
            viewModel.setBlueLightFilter(settings.blueLightEnabled, settings.blueLightIntensity, auto)
          },
        )
      }
    }

    // Quran Audio Player & Reciter Settings
    SettingsSectionCard(title = "إعدادات مشغل القرآن والتلاوة (${QuranMetaSeedData.reciters.size} قارئاً)") {
      val currentReciter = QuranMetaSeedData.reciters.firstOrNull { it.id == settings.selectedReciterId }
      OutlinedButton(
        onClick = { showReciterDialog = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_reciter_picker_btn"),
      ) {
        Text("القارئ الافتراضي: ${currentReciter?.nameAr ?: settings.selectedReciterId}")
      }
      if (currentReciter != null) {
        Text(
          text = "نمط التلاوة: ${currentReciter.styleAr}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تكرار السورة الحالية تلقائياً", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.repeatSurahEnabled,
          onCheckedChange = { repeat ->
            viewModel.setPlayerSettings(repeat, settings.autoPlayNextSurah, settings.ayahRepeatCount, settings.playbackSpeed)
          },
          modifier = Modifier.testTag("settings_repeat_surah_switch"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("الانتقال وفتح السورة التالية تلقائياً", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.autoPlayNextSurah,
          onCheckedChange = { autoNext ->
            viewModel.setPlayerSettings(settings.repeatSurahEnabled, autoNext, settings.ayahRepeatCount, settings.playbackSpeed)
          },
          modifier = Modifier.testTag("settings_auto_next_surah_switch"),
        )
      }
      Text("تكرار كل آية (للمراجعة والحفظ):", style = MaterialTheme.typography.bodySmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf(1, 2, 3, 5, 7)) { count ->
          FilterChip(
            selected = settings.ayahRepeatCount == count,
            onClick = {
              viewModel.setPlayerSettings(settings.repeatSurahEnabled, settings.autoPlayNextSurah, count, settings.playbackSpeed)
            },
            label = { Text("$count×") },
          )
        }
      }
      Text("سرعة تلاوة القرآن:", style = MaterialTheme.typography.bodySmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf(0.75f, 1.0f, 1.25f, 1.5f)) { spd ->
          FilterChip(
            selected = settings.playbackSpeed == spd,
            onClick = {
              viewModel.setPlayerSettings(settings.repeatSurahEnabled, settings.autoPlayNextSurah, settings.ayahRepeatCount, spd)
            },
            label = { Text("${spd}x") },
          )
        }
      }
    }

    // Deep Male Neural Voice Reader (for Hadith, Duas, Seerah)
    SettingsSectionCard(title = "قارئ الأحاديث والأدعية والسيرة (صوت رجولي طبيعي)") {
      Text(
        text = "قراءة صوتية طبيعية بصوت رجل أجش وعميق بدلاً من النطق الآلي، تدعم التشغيل في الخلفية.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NeuralVoiceOption.entries.forEach { voice ->
          val selected = settings.neuralVoiceId == voice.voiceId
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { viewModel.setNeuralVoice(voice.voiceId, settings.neuralDeepPitchEnabled) }
              .testTag("neural_voice_${voice.name}"),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  Icons.Default.RecordVoiceOver,
                  contentDescription = null,
                  tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = voice.labelAr,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
              }
              if (selected) {
                Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text("نبرة الصوت الرجولية العميقة (صوت أجش)", style = MaterialTheme.typography.bodyMedium)
          Text(
            text = "تعميق طبقة الصوت وإضفاء وقار وخشونة طبيعية للقراءة.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.neuralDeepPitchEnabled,
          onCheckedChange = { deep -> viewModel.setNeuralVoice(settings.neuralVoiceId, deep) },
          modifier = Modifier.testTag("neural_deep_pitch_switch"),
        )
      }
      Text("سرعة القارئ الرجولي: ${String.format("%.1fx", settings.ttsSpeed)}", style = MaterialTheme.typography.bodySmall)
      Slider(
        value = settings.ttsSpeed,
        onValueChange = viewModel::setTtsSpeed,
        valueRange = 0.6f..1.6f,
      )
      OutlinedButton(
        onClick = { viewModel.testNeuralVoice() },
        modifier = Modifier.fillMaxWidth().testTag("test_neural_voice_btn"),
      ) {
        Icon(Icons.Default.VolumeUp, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("تجربة صوت قارئ الأحاديث الآن")
      }
    }

    // Spiritual Background Reminders + Do Not Disturb
    SettingsSectionCard(title = "التذكيرات الإيمانية وعدم الإزعاج") {
      Text(
        text = "تظهر تذكيرات لطيفة بالآيات والأدعية والأذكار والورد اليومي أعلى الشاشة أثناء تصفح الهاتف حتى عند إغلاق التطبيق.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تفعيل التذكيرات التلقائية", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.dailyReminderEnabled,
          onCheckedChange = { enabled ->
            if (enabled) {
              ensureNotificationPermissionAndRun { viewModel.setDailyReminder(true) }
            } else {
              viewModel.setDailyReminder(false)
            }
          },
          modifier = Modifier.testTag("reminders_enable_switch"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (settings.doNotDisturbEnabled) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = if (settings.doNotDisturbEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("وضع عدم الإزعاج / إيقاف التشتيت", style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
          checked = settings.doNotDisturbEnabled,
          onCheckedChange = { dnd ->
            viewModel.setReminderConfig(
              enabled = settings.dailyReminderEnabled,
              doNotDisturb = dnd,
              intervalMinutes = settings.reminderIntervalMinutes,
              startHour = settings.reminderStartHour,
              endHour = settings.reminderEndHour,
              contentType = settings.reminderContentType,
            )
          },
          modifier = Modifier.testTag("reminders_dnd_switch"),
        )
      }

      Text("تكرار الظهور:", style = MaterialTheme.typography.bodySmall)
      val intervalOptions = listOf(
        15 to "كل 15 د",
        30 to "كل 30 د",
        60 to "كل ساعة",
        120 to "كل ساعتين",
        240 to "كل 4 ساعات",
        1440 to "يومياً",
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(intervalOptions) { (mins, label) ->
          FilterChip(
            selected = settings.reminderIntervalMinutes == mins,
            onClick = {
              viewModel.setReminderConfig(
                enabled = settings.dailyReminderEnabled,
                doNotDisturb = settings.doNotDisturbEnabled,
                intervalMinutes = mins,
                startHour = settings.reminderStartHour,
                endHour = settings.reminderEndHour,
                contentType = settings.reminderContentType,
              )
            },
            label = { Text(label) },
          )
        }
      }

      Text("نوع التذكير:", style = MaterialTheme.typography.bodySmall)
      val contentTypes = listOf(
        "ALL" to "الكل منوع",
        "AYAH" to "آية وتفسير",
        "DUA" to "دعاء نبوي",
        "HADITH" to "حديث شريف",
        "DHIKR" to "ذكر وتسبيح",
        "WIRD" to "الورد اليومي",
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(contentTypes) { (key, label) ->
          FilterChip(
            selected = settings.reminderContentType == key,
            onClick = {
              viewModel.setReminderConfig(
                enabled = settings.dailyReminderEnabled,
                doNotDisturb = settings.doNotDisturbEnabled,
                intervalMinutes = settings.reminderIntervalMinutes,
                startHour = settings.reminderStartHour,
                endHour = settings.reminderEndHour,
                contentType = key,
              )
            },
            label = { Text(label) },
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "فترة النشاط: من ${formatHourAr(settings.reminderStartHour)} إلى ${formatHourAr(settings.reminderEndHour)}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("البداية:", style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = {
              viewModel.setReminderConfig(
                settings.dailyReminderEnabled,
                settings.doNotDisturbEnabled,
                settings.reminderIntervalMinutes,
                (settings.reminderStartHour + 23) % 24,
                settings.reminderEndHour,
                settings.reminderContentType,
              )
            }) { Text("-") }
            Text(formatHourAr(settings.reminderStartHour), style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = {
              viewModel.setReminderConfig(
                settings.dailyReminderEnabled,
                settings.doNotDisturbEnabled,
                settings.reminderIntervalMinutes,
                (settings.reminderStartHour + 1) % 24,
                settings.reminderEndHour,
                settings.reminderContentType,
              )
            }) { Text("+") }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("النهاية:", style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = {
              viewModel.setReminderConfig(
                settings.dailyReminderEnabled,
                settings.doNotDisturbEnabled,
                settings.reminderIntervalMinutes,
                settings.reminderStartHour,
                (settings.reminderEndHour + 23) % 24,
                settings.reminderContentType,
              )
            }) { Text("-") }
            Text(formatHourAr(settings.reminderEndHour), style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = {
              viewModel.setReminderConfig(
                settings.dailyReminderEnabled,
                settings.doNotDisturbEnabled,
                settings.reminderIntervalMinutes,
                settings.reminderStartHour,
                (settings.reminderEndHour + 1) % 24,
                settings.reminderContentType,
              )
            }) { Text("+") }
          }
        }
      }

      Button(
        onClick = {
          ensureNotificationPermissionAndRun {
            viewModel.sendTestReminder()
            Toast.makeText(context, "تم إرسال إشعار تذكيري الآن", Toast.LENGTH_SHORT).show()
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("reminders_test_button"),
      ) {
        Icon(Icons.Default.NotificationsActive, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("معاينة إشعار تذكيري الآن")
      }
    }

    // Prayer Times & City Settings
    SettingsSectionCard(title = "مواقيت الصلاة والقبلة والمدينة") {
      val selectedCity = SeerahSeedData.presetCities.getOrElse(settings.selectedCityIndex) { SeerahSeedData.presetCities.first() }
      OutlinedButton(
        onClick = { showCityDialog = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_city_picker_btn"),
      ) {
        Text("المدينة الافتراضية: ${selectedCity.nameAr}، ${selectedCity.countryAr}")
      }
      Text("طريقة حساب المواقيت:", style = MaterialTheme.typography.bodySmall)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PrayerCalcMethod.entries.forEachIndexed { idx, method ->
          FilterChip(
            selected = settings.prayerMethodIndex == idx,
            onClick = { viewModel.setPrayerLocationSettings(settings.selectedCityIndex, settings.useGpsLocation, idx) },
            label = { Text(method.labelAr.substringBefore(" ("), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Legal, Guide, Terms, Privacy & User Rights
    SettingsSectionCard(title = "الإرشادات والخصوصية وحقوق المستخدم") {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onOpenLegalGuide(0) },
          modifier = Modifier.weight(1f).testTag("settings_open_guide_btn"),
        ) {
          Icon(Icons.Default.MenuBook, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الإرشادات")
        }
        OutlinedButton(
          onClick = { onOpenLegalGuide(1) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.Gavel, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الشروط")
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onOpenLegalGuide(2) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.PrivacyTip, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الخصوصية")
        }
        OutlinedButton(
          onClick = { onOpenLegalGuide(3) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.VerifiedUser, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الحقوق")
        }
      }
    }

    // Reset Preferences & About
    SettingsSectionCard(title = "عن التطبيق وإعادة الضبط") {
      Text("تطبيق «محمد ﷺ» — الإصدار الموسّع 2.0", style = MaterialTheme.typography.titleMedium)
      Text(
        text = "المصادر المعتمدة: القرآن الكريم (AlQuran.Cloud)، الكتب الستة والأربعون النووية وموطأ مالك، تفاسير أهل السنة بمختلف مناهجها (ابن كثير، الطبري، القرطبي، السعدي، البغوي، الوسيط، الجلالين، الميسر)، حصن المسلم والأذكار، والرحيق المختوم.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = { showResetConfirm = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_reset_defaults_btn"),
      ) {
        Icon(Icons.Default.RestartAlt, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("استعادة الإعدادات الافتراضية")
      }
    }

    Spacer(Modifier.height(24.dp))
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("استعادة الإعدادات الافتراضية") },
      text = { Text("سيتم إرجاع الخط والحجم والمظهر وإعدادات المشغل والتذكيرات للوضع الافتراضي مع الحفاظ على مفضلاتك ومصحفك.") },
      confirmButton = {
        Button(onClick = {
          showResetConfirm = false
          viewModel.resetAllPreferences()
          Toast.makeText(context, "تمت استعادة الإعدادات الافتراضية", Toast.LENGTH_SHORT).show()
        }) { Text("تأكيد") }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
      },
    )
  }

  if (showReciterDialog) {
    var reciterQuery by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showReciterDialog = false },
      title = { Text("اختر القارئ (${QuranMetaSeedData.reciters.size} قارئاً)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = reciterQuery,
            onValueChange = { reciterQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("ابحث باسم القارئ...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
            singleLine = true,
          )
          val filteredReciters = QuranMetaSeedData.reciters.filter {
            reciterQuery.isBlank() || it.nameAr.contains(reciterQuery, true) || it.styleAr.contains(reciterQuery, true)
          }
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(filteredReciters, key = { it.id }) { reciter ->
              val isSelected = reciter.id == settings.selectedReciterId
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    showReciterDialog = false
                    viewModel.setReciter(reciter.id)
                  },
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(reciter.nameAr, style = MaterialTheme.typography.titleMedium, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                  Text(reciter.styleAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") }
      },
    )
  }

  if (showTafsirDialog) {
    AlertDialog(
      onDismissRequest = { showTafsirDialog = false },
      title = { Text("اختر التفسير الافتراضي (${QuranMetaSeedData.tafsirs.size} تفاسير)") },
      text = {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(QuranMetaSeedData.tafsirs, key = { it.id }) { tafsir ->
            val isSelected = tafsir.id == settings.selectedTafsirId
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  showTafsirDialog = false
                  viewModel.setDefaultTafsir(tafsir.id)
                },
              color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = tafsir.nameAr,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${tafsir.schoolAr} • ${tafsir.authorAr}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showTafsirDialog = false }) { Text("إغلاق") }
      },
    )
  }

  if (showCityDialog) {
    AlertDialog(
      onDismissRequest = { showCityDialog = false },
      title = { Text("اختر المدينة الافتراضية") },
      text = {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(SeerahSeedData.presetCities.indices.toList()) { idx ->
            val c = SeerahSeedData.presetCities[idx]
            val isSelected = idx == settings.selectedCityIndex
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  showCityDialog = false
                  viewModel.setPrayerLocationSettings(idx, false, settings.prayerMethodIndex)
                },
              color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text("${c.nameAr} — ${c.countryAr}", style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCityDialog = false }) { Text("إغلاق") }
      },
    )
  }
}

private fun formatHourAr(hour24: Int): String {
  val h = hour24.coerceIn(0, 23)
  return when {
    h == 0 -> "12 ص"
    h < 12 -> "$h ص"
    h == 12 -> "12 م"
    else -> "${h - 12} م"
  }
}

@Composable
fun LegalAndGuideScreen(
  initialTab: Int = 0,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
  val tabs = listOf("الإرشادات", "الشروط والأحكام", "سياسة الخصوصية", "حقوق المستخدم")

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Column {
        Text("الإرشادات والخصوصية والحقوق", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text("دليل الاستخدام والشفافية الكاملة للمستخدم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
      tabs.forEachIndexed { idx, label ->
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = { Text(label) },
        )
      }
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (selectedTab) {
        0 -> {
          LegalSectionCard(
            title = "١. أدعية المواقف (٦٢ موقفاً شاملاً)",
            body = "استخدم شريط المشاعر أو اكتب حالتك (مثل: عند الضيق، طلب العلم، السفر، البلاء) للوصول للدعاء الصحيح من الكتاب والسنة، مع زر النطق الصوتي العربي الذي يعمل في الخلفية وربط كل موقف بأحداث السيرة النبوية والآيات.",
          )
          LegalSectionCard(
            title = "٢. المصحف والتفاسير الـ ٩ والقراء الـ ٢٤ والمشغل الدائم",
            body = "عند النقر على أي آية تفتح نافذة متعددة المناهج تضم ٩ تفاسير معتمدة مع إمكانية عرض كل التفاسير معاً أو المقارنة بين تفسيرين، إضافة إلى ٢٤ قارئاً وتكرار السورة والآيات والانتقال التلقائي للسورة التالية وعمل المشغل المصغر بالخلفية.",
          )
          LegalSectionCard(
            title = "٣. الحديث الشريف والبحث الشامل ومقارنة الرواة",
            body = "تصفح دواوين السنة الثمانية، أو استخدم البحث الشامل عبر الكتب الثمانية بدون تشكيل، أو انتقل لتبويب «الرواة والشروح والمقارنة» لاستعراض سلسلة النقل والمقارنة المباشرة بين الرواة والأئمة.",
          )
          LegalSectionCard(
            title = "٤. المشاركة الذكية والتذكيرات الإيمانية",
            body = "يمكنك مشاركة أي آية أو سورة أو حديث أو دعاء أو ورد يومي كبطاقة صورة عالية الدقة مرفقة بالتفسير المختصر والمصدر ورابط التطبيق، كما يمكنك تخصيص التذكيرات الإيمانية ووضع عدم الإزعاج من تبويب الإعدادات.",
          )
        }

        1 -> {
          LegalSectionCard(
            title = "الشروط والأحكام العامة",
            body = "١. الغرض التعليمي والدعوي: هذا التطبيق مرجع إسلامي مجاني بالكامل لتيسير قراءة القرآن والحديث والسيرة والأدعية الصحيحة.\n" +
              "٢. المصداقية العلمية: تم تحري نسبة الآيات والأحاديث والتفاسير لأصحابها ومصادرها الموثوقة، وعلى المستخدم الرجوع للعلماء المختصين في الفتاوى الشرعية الخاصة.\n" +
              "٣. الاستخدام السليم: يُحظر استغلال نصوص التطبيق أو مواده في أي سياق يسيء إلى المحتوى الديني أو القوانين المعمول بها.\n" +
              "٤. توفر الخدمات الشبكية: تعمل ميزات التلاوة وتنزيل السور والأبواب الحديثة عبر خوادم علمية عامة، بينما تظل بياناتك وتفضيلاتك محفوظة محلياً في أي وقت.",
          )
        }

        2 -> {
          LegalSectionCard(
            title = "سياسة الخصوصية وحماية البيانات",
            body = "• التخزين المحلي الكامل: تُحفظ جميع إشاراتك المرجعية وملاحظاتك الشخصية وتقدم الحفظ والورد اليومي ورصيد المسبحة وإعدادات الخط والمظهر محلياً على جهازك فقط عبر قاعدتي Room وDataStore.\n" +
              "• لا تسجيل دخول ولا تتبع: لا يطلب التطبيق إنشاء حساب، ولا يجمع أي بيانات شخصية، ولا يتضمن إعلانات أو حزم تتبع تسويقية.\n" +
              "• إذن الموقع الجغرافي والإشعارات (اختياريان): يُستخدم الموقع لحساب المواقيت والقبلة محلياً، وتُستخدم الإشعارات للتذكيرات الإيمانية والتحكم بتشغيل الصوت في الخلفية فقط.",
          )
        }

        3 -> {
          LegalSectionCard(
            title = "حقوق المستخدم والملكية الفكرية",
            body = "• حق التحكم الكامل: يحق لك حذف أي إشارة مرجعية أو ملاحظة أو سورة صوتية محملة أو إيقاف التذكيرات في أي لحظة عبر وضع عدم الإزعاج دون قيود.\n" +
              "• حق إتاحة المعرفة دون إعلانات: التطبيق خالٍ تماماً من النوافذ الإعلانية المزعجة لتهيئة جو إيماني هادئ للذكر والقراءة.\n" +
              "• حق التخصيص والوصول: يوفر التطبيق ١٠ خطوط عربية واضحة و١٠ درجات لحجم القراءة ومظهرين نهاريين ووضعاً ليلياً وفلتر إزالة الضوء الأزرق مراعاةً لكبار السن وضعاف البصر.\n" +
              "• شكر وتنويه بالمصادر: نصوص القرآن والتلاوات والتفاسير والأحاديث مستمدة من مشاريع علمية مفتوحة المصدر لخدمة كتاب الله وسنة نبيه ﷺ.",
          )
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun LegalSectionCard(title: String, body: String) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val lines = remember(body) {
    body.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
  }
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = primaryColor)
      lines.forEach { line ->
        val colonIndex = line.indexOf(':')
        val annotated = remember(line, primaryColor) {
          buildAnnotatedString {
            if (colonIndex in 1..48) {
              withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                append(line.substring(0, colonIndex + 1))
              }
              append(line.substring(colonIndex + 1))
            } else {
              append(line)
            }
          }
        }
        Text(
          text = annotated,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
          textAlign = TextAlign.Start,
        )
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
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

@Composable
fun BookmarksAndNotesScreen(
  viewModel: HomeAndSearchViewModel,
  onBack: () -> Unit,
  onOpenDua: (String) -> Unit,
  onOpenAyah: (Int, Int) -> Unit,
  onOpenSeerah: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val bookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
  val notes by viewModel.allNotes.collectAsStateWithLifecycle()
  var tab by remember { mutableIntStateOf(0) }

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Text("المفضلة والملاحظات الشخصية", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
    }

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("المفضلة (${bookmarks.size})") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الملاحظات (${notes.size})") })
    }

    if (tab == 0) {
      if (bookmarks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("لم تقم بحفظ أي إشارات مرجعية بعد.")
        }
      } else {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(bookmarks, key = { it.id }) { bm ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable {
                when (bm.itemType) {
                  BookmarkItemType.DUA.name -> onOpenDua(bm.itemKey)
                  BookmarkItemType.AYAH.name -> {
                    val parts = bm.itemKey.split(":")
                    onOpenAyah(parts.getOrNull(0)?.toIntOrNull() ?: 1, parts.getOrNull(1)?.toIntOrNull() ?: 1)
                  }
                  BookmarkItemType.SEERAH.name -> onOpenSeerah(bm.itemKey)
                }
              },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${bm.folderName} • ${bm.titleAr}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                  Text(bm.snippetAr, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                  Text(bm.referenceAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { viewModel.deleteBookmark(bm.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    } else {
      if (notes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("لا توجد ملاحظات شخصية بعد. انقر على أي آية أو حديث لإضافة ملاحظة.")
        }
      } else {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(notes, key = { "${it.itemType}_${it.itemKey}" }) { note ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(note.titleAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                  Text(note.noteText, style = MaterialTheme.typography.bodyMedium)
                }
                IconButton(onClick = { viewModel.deleteNote(note.itemType, note.itemKey) }) {
                  Icon(Icons.Default.Delete, contentDescription = "حذف الملاحظة", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CompanionModulesScreen(
  initialTab: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var tab by remember { mutableIntStateOf(initialTab) }
  val context = LocalContext.current

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Text("ركن النشء ودليل المناسك", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
    }

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("ركن النشء (القصص)") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("دليل الحج والعمرة") })
    }

    if (tab == 0) {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(SeerahSeedData.kidsStories, key = { it.id }) { story ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(story.prophetOrTheme, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = {
                  ShareCardGenerator.shareRichCard(
                    context = context,
                    title = story.titleAr,
                    body = story.storyAr,
                    tafsirOrExplanation = "الدرس المستفاد: ${story.lessonAr}",
                    reference = "ركن النشء • ${story.prophetOrTheme}",
                  )
                }) {
                  Icon(Icons.Default.Share, contentDescription = "مشاركة القصة", tint = MaterialTheme.colorScheme.primary)
                }
              }
              Text(story.titleAr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(story.storyAr, style = MaterialTheme.typography.bodyMedium)
              Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp)) {
                Text("الدرس المستفاد: ${story.lessonAr}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
              }
              Text("دعاء القصة: ${story.duaText}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    } else {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(SeerahSeedData.manasikSteps, key = { it.order }) { step ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${step.order}. ${step.titleAr} (${step.typeAr})",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                  ShareCardGenerator.shareRichCard(
                    context = context,
                    title = "${step.titleAr} (${step.typeAr})",
                    body = step.duaText,
                    tafsirOrExplanation = step.descriptionAr,
                    reference = step.reference,
                  )
                }) {
                  Icon(Icons.Default.Share, contentDescription = "مشاركة المنسك", tint = MaterialTheme.colorScheme.primary)
                }
              }
              Text(step.descriptionAr, style = MaterialTheme.typography.bodyMedium)
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                Text(step.duaText, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(10.dp))
              }
              Text("المرجع: ${step.reference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}
