package com.example.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.AdhkarSeedData
import com.example.data.seed.DhikrItem
import com.example.data.seed.SeerahSeedData
import com.example.service.PrayerCalcMethod
import com.example.viewmodel.SettingsViewModel

@Composable
fun SettingsNotificationsSubScreen(
  viewModel: SettingsViewModel,
  onPreviewAdhkarPopup: (DhikrItem) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  var showCityDialog by remember { mutableStateOf(false) }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      viewModel.setDailyReminder(true)
      Toast.makeText(context, "تم تفعيل الإشعارات بنجاح", Toast.LENGTH_SHORT).show()
    } else {
      Toast.makeText(context, "يرجى السماح بالإشعارات من إعدادات الجهاز", Toast.LENGTH_LONG).show()
    }
  }

  fun ensureNotificationPermission(action: () -> Unit) {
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

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingsSubScreenHeader(
      title = "التنبيهات والأذكار والصلاة",
      subtitle = "الأذان، تنبيه ما قبل الصلاة، النوافذ المنبثقة للأذكار، والتذكيرات",
      onBack = onBack,
    )

    // Pre-Prayer & Adhan Alerts
    SettingsCardGroup(title = "تنبيهات الصلاة والأذان") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.Mosque, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text("تشغيل الأذان تلقائياً عند دخول الوقت", style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
          checked = settings.adhanEnabled,
          onCheckedChange = { enabled ->
            if (enabled) ensureNotificationPermission { viewModel.setPrayerAdhanConfig(adhanEnabled = true) }
            else viewModel.setPrayerAdhanConfig(adhanEnabled = false)
          },
          modifier = Modifier.testTag("adhan_enabled_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تنبيه مسبق قبل وقت الصلاة", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.prePrayerAlertEnabled,
          onCheckedChange = { enabled ->
            if (enabled) ensureNotificationPermission { viewModel.setPrayerAdhanConfig(prePrayerAlertEnabled = true) }
            else viewModel.setPrayerAdhanConfig(prePrayerAlertEnabled = false)
          },
          modifier = Modifier.testTag("pre_prayer_alert_switch"),
        )
      }

      if (settings.prePrayerAlertEnabled) {
        Text("توقيت التنبيه قبل الصلاة:", style = MaterialTheme.typography.bodySmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(5, 10, 15, 20, 30)) { mins ->
            FilterChip(
              selected = settings.prePrayerOffsetMinutes == mins,
              onClick = { viewModel.setPrayerAdhanConfig(prePrayerOffsetMinutes = mins) },
              label = { Text("قبل $mins د") },
              modifier = Modifier.testTag("pre_prayer_offset_$mins"),
            )
          }
        }
      }
    }

    // Daily Adhkar Popup Settings
    SettingsCardGroup(title = "النوافذ المنبثقة للأذكار اليومية") {
      Text(
        text = "تعرض نافذة شفافة أنيقة بذكر يومي مع خيارات «قرأته» أو «تجاهل» أو «إغلاق».",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تفعيل تذكير النوافذ المنبثقة للأذكار", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.adhkarPopupEnabled,
          onCheckedChange = { enabled -> viewModel.setAdhkarPopupConfig(enabled = enabled) },
          modifier = Modifier.testTag("adhkar_popup_enabled_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("الاقتصار على الأذكار الأساسية فقط", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.adhkarEssentialOnly,
          onCheckedChange = { essential -> viewModel.setAdhkarPopupConfig(essentialOnly = essential) },
          modifier = Modifier.testTag("adhkar_essential_only_switch"),
        )
      }

      Text("فترة تكرار نافذة الذكر:", style = MaterialTheme.typography.bodySmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf(30 to "كل 30 د", 60 to "كل ساعة", 90 to "كل 90 د", 180 to "كل 3 ساعات", 360 to "كل 6 ساعات")) { (mins, label) ->
          FilterChip(
            selected = settings.adhkarPopupIntervalMinutes == mins,
            onClick = { viewModel.setAdhkarPopupConfig(intervalMinutes = mins) },
            label = { Text(label) },
          )
        }
      }

      OutlinedButton(
        onClick = {
          onPreviewAdhkarPopup(AdhkarSeedData.pickPopupDhikr(settings.adhkarEssentialOnly))
        },
        modifier = Modifier.fillMaxWidth().testTag("adhkar_popup_test_btn"),
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("معاينة النافذة المنبثقة للذكر الآن")
      }
    }

    // Spiritual Reminders + Do Not Disturb
    SettingsCardGroup(title = "التذكيرات الإيمانية وعدم الإزعاج") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تفعيل التذكيرات التلقائية بالخلفية", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.dailyReminderEnabled,
          onCheckedChange = { enabled ->
            if (enabled) ensureNotificationPermission { viewModel.setDailyReminder(true) }
            else viewModel.setDailyReminder(false)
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
          onCheckedChange = { dnd -> viewModel.setReminderConfig(doNotDisturb = dnd) },
          modifier = Modifier.testTag("reminders_dnd_switch"),
        )
      }

      Text("تكرار الظهور:", style = MaterialTheme.typography.bodySmall)
      val intervalOptions = listOf(15 to "كل 15 د", 30 to "كل 30 د", 60 to "كل ساعة", 120 to "كل ساعتين", 240 to "كل 4 ساعات", 1440 to "يومياً")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(intervalOptions) { (mins, label) ->
          FilterChip(
            selected = settings.reminderIntervalMinutes == mins,
            onClick = { viewModel.setReminderConfig(intervalMinutes = mins) },
            label = { Text(label) },
          )
        }
      }

      Text("نوع التذكير:", style = MaterialTheme.typography.bodySmall)
      val contentTypes = listOf("ALL" to "الكل منوع", "AYAH" to "آية وتفسير", "DUA" to "دعاء نبوي", "HADITH" to "حديث شريف", "DHIKR" to "ذكر وتسبيح", "WIRD" to "الورد اليومي")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(contentTypes) { (key, label) ->
          FilterChip(
            selected = settings.reminderContentType == key,
            onClick = { viewModel.setReminderConfig(contentType = key) },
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
            TextButton(onClick = { viewModel.setReminderConfig(startHour = (settings.reminderStartHour + 23) % 24) }) { Text("-") }
            Text(formatHourAr(settings.reminderStartHour), style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = { viewModel.setReminderConfig(startHour = (settings.reminderStartHour + 1) % 24) }) { Text("+") }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("النهاية:", style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = { viewModel.setReminderConfig(endHour = (settings.reminderEndHour + 23) % 24) }) { Text("-") }
            Text(formatHourAr(settings.reminderEndHour), style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = { viewModel.setReminderConfig(endHour = (settings.reminderEndHour + 1) % 24) }) { Text("+") }
          }
        }
      }

      Button(
        onClick = {
          ensureNotificationPermission {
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

    // Prayer City & Method
    SettingsCardGroup(title = "المدينة وطريقة حساب المواقيت") {
      val selectedCity = SeerahSeedData.presetCities.getOrElse(settings.selectedCityIndex) { SeerahSeedData.presetCities.first() }
      OutlinedButton(
        onClick = { showCityDialog = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_city_picker_btn"),
      ) {
        Text("المدينة الافتراضية: ${selectedCity.nameAr}، ${selectedCity.countryAr}")
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PrayerCalcMethod.entries.forEachIndexed { idx, method ->
          FilterChip(
            selected = settings.prayerMethodIndex == idx,
            onClick = { viewModel.setPrayerMethodIndex(idx) },
            label = { Text(method.labelAr.substringBefore(" ("), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    Spacer(Modifier.height(16.dp))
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
              modifier = Modifier.fillMaxWidth().clickable {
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
      confirmButton = { TextButton(onClick = { showCityDialog = false }) { Text("إغلاق") } },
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
