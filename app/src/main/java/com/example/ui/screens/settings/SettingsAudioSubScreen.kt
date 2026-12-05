package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.QuranMetaSeedData
import com.example.service.AdhanMuezzinOption
import com.example.service.tts.PiperVoiceStyle
import com.example.service.tts.TtsEngineTier
import com.example.viewmodel.SettingsViewModel

@Composable
fun SettingsAudioSubScreen(
  viewModel: SettingsViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
  val adhanIsPlaying by viewModel.adhanIsPlaying.collectAsStateWithLifecycle()

  var showReciterDialog by remember { mutableStateOf(false) }
  var showOfflineReciterDialog by remember { mutableStateOf(false) }

  val customAdhanPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      try {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      } catch (_: Exception) {
      }
      val displayName = resolveDisplayName(context, uri) ?: "ملف أذان مخصص"
      viewModel.setPrayerAdhanConfig(
        adhanSoundId = AdhanMuezzinOption.CUSTOM.id,
        adhanCustomUri = uri.toString(),
        adhanCustomTitle = displayName,
        adhanFallbackNotice = "",
      )
      Toast.makeText(context, "تم اعتماد ملف الأذان: $displayName", Toast.LENGTH_SHORT).show()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingsSubScreenHeader(
      title = "الصوت والنطق والأذان",
      subtitle = "أصوات المؤذنين، تلاوة القرآن، ومحرك النطق العربي الطبيعي",
      onBack = onBack,
    )

    // Adhan Sound & Muezzin Picker
    SettingsCardGroup(title = "صوت الأذان والمؤذن") {
      if (settings.adhanFallbackNotice.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = settings.adhanFallbackNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { viewModel.clearAdhanFallbackNotice() }) { Text("إغلاق") }
          }
        }
      }

      AdhanMuezzinOption.entries.forEach { option ->
        val selected = settings.adhanSoundId == option.id
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              if (option == AdhanMuezzinOption.CUSTOM) {
                if (settings.adhanCustomUri.isNotBlank()) {
                  viewModel.setPrayerAdhanConfig(adhanSoundId = option.id)
                } else {
                  customAdhanPicker.launch(arrayOf("audio/mpeg", "audio/x-wav", "audio/wav", "audio/*"))
                }
              } else {
                viewModel.setPrayerAdhanConfig(adhanSoundId = option.id, adhanFallbackNotice = "")
              }
            }
            .testTag("adhan_option_${option.id}"),
          color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(12.dp),
          border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = option.labelAr,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              )
              Text(
                text = if (option == AdhanMuezzinOption.CUSTOM && settings.adhanCustomTitle.isNotBlank()) {
                  "الملف المختار: ${settings.adhanCustomTitle}"
                } else {
                  option.descAr
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (selected) {
              Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = {
            customAdhanPicker.launch(arrayOf("audio/mpeg", "audio/x-wav", "audio/wav", "audio/*"))
          },
          modifier = Modifier.weight(1f).testTag("adhan_pick_custom_btn"),
        ) {
          Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("اختيار MP3 / WAV")
        }
        Button(
          onClick = {
            if (adhanIsPlaying) viewModel.stopAdhanPreview() else viewModel.previewAdhanSound()
          },
          modifier = Modifier.weight(1f).testTag("adhan_preview_btn"),
        ) {
          Icon(
            imageVector = if (adhanIsPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (adhanIsPlaying) "إيقاف الأذان" else "معاينة الأذان")
        }
      }
    }

    // Quran Audio Player Settings
    SettingsCardGroup(title = "مشغل القرآن والتلاوة (${QuranMetaSeedData.reciters.size} قارئاً)") {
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

      val offlineReciterName = if (settings.offlinePreferredReciterId.isBlank()) {
        "تلقائي (أي قارئ منزّل)"
      } else {
        QuranMetaSeedData.reciters.firstOrNull { it.id == settings.offlinePreferredReciterId }?.nameAr
          ?: settings.offlinePreferredReciterId
      }
      OutlinedButton(
        onClick = { showOfflineReciterDialog = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_offline_reciter_btn"),
      ) {
        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("القارئ عند عدم الاتصال: $offlineReciterName")
      }

      ReciterAudioQualitySection(
        selectedQualityKbps = settings.downloadQualityKbps,
        onSelectQuality = viewModel::setDownloadQualityKbps,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تكرار السورة الحالية تلقائياً", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.repeatSurahEnabled,
          onCheckedChange = viewModel::setRepeatSurah,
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
          onCheckedChange = viewModel::setAutoNextSurah,
          modifier = Modifier.testTag("settings_auto_next_surah_switch"),
        )
      }
      Text("تكرار كل آية (للمراجعة والحفظ):", style = MaterialTheme.typography.bodySmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf(1, 2, 3, 5, 7)) { count ->
          FilterChip(
            selected = settings.ayahRepeatCount == count,
            onClick = { viewModel.setAyahRepeatCount(count) },
            label = { Text("$count×") },
          )
        }
      }
      Text("سرعة تلاوة القرآن:", style = MaterialTheme.typography.bodySmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf(0.75f, 1.0f, 1.25f, 1.5f)) { spd ->
          FilterChip(
            selected = settings.playbackSpeed == spd,
            onClick = { viewModel.setPlaybackSpeed(spd) },
            label = { Text("${spd}x") },
          )
        }
      }
    }

    // Arabic Voice TTS Settings
    SettingsCardGroup(title = "قارئ الأدعية والسيرة (Piper العربي الطبيعي)") {
      val statusSurfaceColor = when {
        ttsState.errorMessage != null || ttsState.piperFailed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        ttsState.isEmergencyGoogle -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
      }
      Surface(
        color = statusSurfaceColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "المحرك النشط الآن: ${ttsState.activeVoiceLabel} (${ttsState.activeEngineTier.shortLabelAr})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = when {
              ttsState.activeEngineTier == TtsEngineTier.PIPER && ttsState.isReady ->
                "يعمل محلياً بالكامل بدون إنترنت ويعتمد التشكيل الكامل للنطق السليم."
              ttsState.isEmergencyGoogle ->
                "تحذير: محرك Google للطوارئ فقط وقد يقرأ العربية بلكنة آلية."
              ttsState.piperFailed ->
                "تعذر تحميل نموذج Piper؛ يمكنك إعادة المحاولة أو التبديل لمحرك النظام."
              else ->
                "المحرك جاهز للقراءة الصوتية في الخلفية."
            },
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }

      Text("اختيار محرك النطق:", style = MaterialTheme.typography.labelLarge)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TtsEngineTier.entries.forEach { tier ->
          val selected = settings.ttsEngineTierId == tier.id
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { viewModel.setTtsEngineTier(tier) }
              .testTag("tts_engine_tier_${tier.name}"),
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
                  text = tier.labelAr,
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

      Text("نبرة الصوت الرجولية:", style = MaterialTheme.typography.labelLarge)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PiperVoiceStyle.entries.forEach { styleOpt ->
          val selected = PiperVoiceStyle.fromId(settings.neuralVoiceId) == styleOpt
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { viewModel.setNeuralVoiceId(styleOpt.id) }
              .testTag("neural_voice_${styleOpt.name}"),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = styleOpt.labelAr,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
              )
              if (selected) {
                Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }

      Text("سرعة القراءة الصوتية: ${String.format("%.1fx", settings.ttsSpeed)}", style = MaterialTheme.typography.bodySmall)
      Slider(
        value = settings.ttsSpeed.coerceIn(0.5f, 2.0f),
        onValueChange = viewModel::setTtsSpeed,
        valueRange = 0.5f..2.0f,
        modifier = Modifier.testTag("tts_speed_slider"),
      )
      Button(
        onClick = { viewModel.testNeuralVoice() },
        modifier = Modifier.fillMaxWidth().testTag("test_neural_voice_btn"),
      ) {
        Icon(Icons.Default.VolumeUp, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("اختبار الصوت (دعاء قصير مشكول)")
      }

      val alertMsg = ttsState.errorMessage ?: ttsState.warningMessage
      if (alertMsg != null || ttsState.piperFailed) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = alertMsg ?: "حدث تعذر في محرك Piper العربي.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { viewModel.retryPiperEngine() },
                modifier = Modifier.weight(1f).testTag("tts_retry_piper_btn"),
              ) { Text("إعادة المحاولة", maxLines = 1) }
              OutlinedButton(
                onClick = { viewModel.switchToSystemTtsEngine(replayLastIfErrored = false) },
                modifier = Modifier.weight(1f).testTag("tts_switch_system_btn"),
              ) { Text("التبديل إلى محرك النظام", maxLines = 1) }
            }
            TextButton(
              onClick = { viewModel.openSystemTtsSettings() },
              modifier = Modifier.fillMaxWidth().testTag("tts_open_android_settings_btn"),
            ) { Text("فتح إعدادات تحويل النص إلى كلام في النظام (TTS)") }
          }
        }
      }
    }
    Spacer(Modifier.height(16.dp))
  }

  if (showReciterDialog) {
    ReciterPickerDialog(
      title = "اختر القارئ (${QuranMetaSeedData.reciters.size} قارئاً)",
      selectedId = settings.selectedReciterId,
      includeAutoOption = false,
      onSelect = {
        showReciterDialog = false
        viewModel.setReciter(it)
      },
      onDismiss = { showReciterDialog = false },
    )
  }

  if (showOfflineReciterDialog) {
    ReciterPickerDialog(
      title = "القارئ المفضل عند انقطاع الإنترنت",
      selectedId = settings.offlinePreferredReciterId,
      includeAutoOption = true,
      onSelect = {
        showOfflineReciterDialog = false
        viewModel.setOfflinePreferredReciter(it)
      },
      onDismiss = { showOfflineReciterDialog = false },
    )
  }
}

@Composable
private fun ReciterPickerDialog(
  title: String,
  selectedId: String,
  includeAutoOption: Boolean,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var reciterQuery by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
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
        if (includeAutoOption) {
          Surface(
            modifier = Modifier.fillMaxWidth().clickable { onSelect("") },
            color = if (selectedId.isBlank()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("تلقائي (تشغيل أي قارئ منزّل للسورة)", style = MaterialTheme.typography.titleMedium)
              Text("يُعطي الأولوية للقارئ الحالي ثم أي تلاوة محملة.", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
        val filtered = QuranMetaSeedData.reciters.filter {
          reciterQuery.isBlank() || it.nameAr.contains(reciterQuery, true) || it.styleAr.contains(reciterQuery, true)
        }
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filtered, key = { it.id }) { reciter ->
            val isSelected = reciter.id == selectedId
            Surface(
              modifier = Modifier.fillMaxWidth().clickable { onSelect(reciter.id) },
              color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(reciter.nameAr, style = MaterialTheme.typography.titleMedium)
                Text(reciter.styleAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } },
  )
}

@Composable
internal fun ReciterAudioQualitySection(
  selectedQualityKbps: Int,
  onSelectQuality: (Int) -> Unit,
) {
  Text(
    text = "جودة صوت القارئ (الاستماع والتنزيل حسب سرعة الإنترنت):",
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold,
  )
  Text(
    text = "تُطبّق الجودة المختارة فوراً على التلاوة المباشرة عبر الإنترنت وكذلك عند تنزيل السور، مع اختيار أقرب جودة أعلى متوفرة تلقائياً لكل قارئ.",
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
  val audioQualityOptions = listOf(
    Triple(64, "جودة اقتصادية (64 kbps)", "مناسبة للإنترنت الضعيف أو توفير استهلاك البيانات"),
    Triple(128, "جودة متوازنة وموصى بها (128 kbps)", "صوت واضح وسرعة تحميل ممتازة لمعظم الشبكات"),
    Triple(192, "جودة عالية النقاء (192 kbps)", "وضوح أعلى للإنترنت الجيد (متوفرة لأغلب القراء)"),
    Triple(320, "أعلى جودة متاحة (320 kbps)", "للإنترنت السريع؛ يُستخدم أعلى بث متاح للقارئ"),
  )
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    audioQualityOptions.forEach { (kbps, titleAr, descAr) ->
      val selected = selectedQualityKbps == kbps
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onSelectQuality(kbps) }
          .testTag("settings_quality_$kbps"),
        color = if (selected) {
          MaterialTheme.colorScheme.primaryContainer
        } else {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(12.dp),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = titleAr,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
            Text(
              text = descAr,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (selected) {
            Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
          }
        }
      }
    }
  }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
  return try {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
    }
  } catch (_: Exception) {
    null
  }
}
