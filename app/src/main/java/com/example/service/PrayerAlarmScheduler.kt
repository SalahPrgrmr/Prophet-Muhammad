package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.ProphetMuhammadApp
import com.example.R
import com.example.data.local.UserSettings
import com.example.data.seed.AdhkarSeedData
import com.example.data.seed.SeerahSeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class PrayerAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val app = context.applicationContext as? ProphetMuhammadApp ?: return@launch
        val settings = app.settingsDataStore.settingsFlow.first()
        if (settings.doNotDisturbEnabled) return@launch

        when (action) {
          PrayerAlarmScheduler.ACTION_PRE_PRAYER -> {
            if (!settings.prePrayerAlertEnabled) return@launch
            val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME_AR).orEmpty().ifBlank { "الصلاة" }
            val offsetMins = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_OFFSET_MIN, settings.prePrayerOffsetMinutes)
            PrayerAlarmScheduler.postPrePrayerNotification(context, prayerName, offsetMins)
          }

          PrayerAlarmScheduler.ACTION_ADHAN -> {
            val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME_AR).orEmpty().ifBlank { "الصلاة" }
            PrayerAlarmScheduler.postPrayerTimeNotification(context, prayerName)
            if (settings.adhanEnabled) {
              AdhanPlaybackService.startAdhan(
                context = context,
                prayerNameAr = prayerName,
                soundId = settings.adhanSoundId,
                customUri = settings.adhanCustomUri,
              )
            }
            // Schedule next day's alarms cleanly
            PrayerAlarmScheduler.scheduleAll(context, settings)
          }

          PrayerAlarmScheduler.ACTION_ADHKAR_POPUP -> {
            if (!settings.adhkarPopupEnabled) return@launch
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (!ReminderScheduler.isWithinWindow(hour, settings.reminderStartHour, settings.reminderEndHour)) {
              return@launch
            }
            PrayerAlarmScheduler.postAdhkarPopupNotification(context, settings.adhkarEssentialOnly)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class PrayerBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED
    ) {
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val app = context.applicationContext as? ProphetMuhammadApp ?: return@launch
          val settings = app.settingsDataStore.settingsFlow.first()
          ReminderScheduler.scheduleReminders(context, settings)
          PrayerAlarmScheduler.scheduleAll(context, settings)
        } finally {
          pendingResult.finish()
        }
      }
    }
  }
}

object PrayerAlarmScheduler {
  const val PRAYER_CHANNEL_ID = "prayer_alerts_channel_v1"
  const val ADHKAR_POPUP_CHANNEL_ID = "adhkar_popup_channel_v1"

  const val ACTION_PRE_PRAYER = "com.example.action.PRE_PRAYER_ALERT"
  const val ACTION_ADHAN = "com.example.action.EXACT_ADHAN_ALERT"
  const val ACTION_ADHKAR_POPUP = "com.example.action.ADHKAR_POPUP_REMINDER"

  const val EXTRA_PRAYER_NAME_AR = "extra_prayer_name"
  const val EXTRA_OFFSET_MIN = "extra_offset_min"
  const val EXTRA_SHOW_ADHKAR_POPUP = "extra_show_adhkar_popup"
  const val EXTRA_ADHKAR_ID = "extra_adhkar_id"

  private val obligatoryKeys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(NotificationManager::class.java) ?: return
      if (nm.getNotificationChannel(PRAYER_CHANNEL_ID) == null) {
        val prayerCh = NotificationChannel(
          PRAYER_CHANNEL_ID,
          "تنبيهات ما قبل الصلاة والأذان",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "تنبيه قبل دخول وقت الصلاة وعند حلول الأذان"
        }
        nm.createNotificationChannel(prayerCh)
      }
      if (nm.getNotificationChannel(ADHKAR_POPUP_CHANNEL_ID) == null) {
        val adhkarCh = NotificationChannel(
          ADHKAR_POPUP_CHANNEL_ID,
          "تذكير الأذكار اليومية",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "إشعارات تذكيرية بالأذكار اليومية تفتح نافذة الذكر التفاعلية"
        }
        nm.createNotificationChannel(adhkarCh)
      }
    }
  }

  fun scheduleAll(context: Context, settings: UserSettings) {
    ensureChannels(context)
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

    // Cancel existing prayer alarms
    obligatoryKeys.forEachIndexed { idx, _ ->
      am.cancel(buildPrayerPendingIntent(context, ACTION_PRE_PRAYER, "", 0, 8100 + idx))
      am.cancel(buildPrayerPendingIntent(context, ACTION_ADHAN, "", 0, 8200 + idx))
    }
    am.cancel(buildAdhkarPopupPendingIntent(context))

    if (settings.doNotDisturbEnabled) return

    val city = SeerahSeedData.presetCities.getOrElse(settings.selectedCityIndex) { SeerahSeedData.presetCities.first() }
    val method = PrayerCalcMethod.entries.getOrElse(settings.prayerMethodIndex) { PrayerCalcMethod.UMM_AL_QURA }
    val nowCal = Calendar.getInstance()

    // Calculate today and tomorrow prayer schedules
    val todaySchedule = IslamicCalendarAndPrayer.calculatePrayerTimes(
      city.latitude, city.longitude, city.timeZoneHours, method, nowCal,
    )
    val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val tomorrowSchedule = IslamicCalendarAndPrayer.calculatePrayerTimes(
      city.latitude, city.longitude, city.timeZoneHours, method, tomorrowCal,
    )

    val nowMs = System.currentTimeMillis()
    val offsetMins = settings.prePrayerOffsetMinutes.coerceIn(5, 45)

    obligatoryKeys.forEachIndexed { idx, key ->
      val todayEntry = todaySchedule.prayers.firstOrNull { it.key == key }
      val tomorrowEntry = tomorrowSchedule.prayers.firstOrNull { it.key == key }

      if (settings.prePrayerAlertEnabled && todayEntry != null) {
        val todayPreMs = timeForMinutesOnCalendar(nowCal, todayEntry.minutesSinceMidnight) - offsetMins * 60_000L
        val targetPreMs = if (todayPreMs > nowMs + 5_000L) {
          todayPreMs
        } else if (tomorrowEntry != null) {
          timeForMinutesOnCalendar(tomorrowCal, tomorrowEntry.minutesSinceMidnight) - offsetMins * 60_000L
        } else {
          todayPreMs + 24 * 3600_000L
        }
        val pi = buildPrayerPendingIntent(context, ACTION_PRE_PRAYER, todayEntry.nameAr, offsetMins, 8100 + idx)
        scheduleExactOrFallback(am, targetPreMs, pi)
      }

      if (settings.adhanEnabled && todayEntry != null) {
        val todayAdhanMs = timeForMinutesOnCalendar(nowCal, todayEntry.minutesSinceMidnight)
        val targetAdhanMs = if (todayAdhanMs > nowMs + 5_000L) {
          todayAdhanMs
        } else if (tomorrowEntry != null) {
          timeForMinutesOnCalendar(tomorrowCal, tomorrowEntry.minutesSinceMidnight)
        } else {
          todayAdhanMs + 24 * 3600_000L
        }
        val pi = buildPrayerPendingIntent(context, ACTION_ADHAN, todayEntry.nameAr, 0, 8200 + idx)
        scheduleExactOrFallback(am, targetAdhanMs, pi)
      }
    }

    if (settings.adhkarPopupEnabled) {
      val intervalMs = settings.adhkarPopupIntervalMinutes.coerceAtLeast(15) * 60_000L
      am.setInexactRepeating(
        AlarmManager.ELAPSED_REALTIME_WAKEUP,
        SystemClock.elapsedRealtime() + intervalMs,
        intervalMs,
        buildAdhkarPopupPendingIntent(context),
      )
    }
  }

  private fun scheduleExactOrFallback(am: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
    val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      am.canScheduleExactAlarms()
    } else {
      true
    }
    if (canExact) {
      am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    } else {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }
  }

  private fun timeForMinutesOnCalendar(base: Calendar, minutesSinceMidnight: Int): Long {
    val c = base.clone() as Calendar
    c.set(Calendar.HOUR_OF_DAY, (minutesSinceMidnight / 60).coerceIn(0, 23))
    c.set(Calendar.MINUTE, (minutesSinceMidnight % 60).coerceIn(0, 59))
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
  }

  fun postPrePrayerNotification(context: Context, prayerNameAr: String, offsetMinutes: Int) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val openIntent = PendingIntent.getActivity(
      context,
      8301,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val title = "اقترب موعد صلاة $prayerNameAr"
    val body = "متبقي $offsetMinutes دقيقة على أذان $prayerNameAr — استعد للوضوء والصلاة بارك الله فيك."
    val notif = NotificationCompat.Builder(context, PRAYER_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openIntent)
      .build()
    NotificationManagerCompat.from(context).notify(8301 + prayerNameAr.hashCode(), notif)
  }

  fun postPrayerTimeNotification(context: Context, prayerNameAr: String) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val openIntent = PendingIntent.getActivity(
      context,
      8302,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notif = NotificationCompat.Builder(context, PRAYER_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle("حان الآن وقت صلاة $prayerNameAr")
      .setContentText("حيّ على الصلاة، حيّ على الفلاح")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openIntent)
      .build()
    NotificationManagerCompat.from(context).notify(8302, notif)
  }

  fun postAdhkarPopupNotification(context: Context, essentialOnly: Boolean) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val dhikr = AdhkarSeedData.pickPopupDhikr(essentialOnly)
    val openIntent = PendingIntent.getActivity(
      context,
      8401,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_SHOW_ADHKAR_POPUP, true)
        putExtra(EXTRA_ADHKAR_ID, dhikr.id)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notif = NotificationCompat.Builder(context, ADHKAR_POPUP_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle("تذكير الأذكار اليومية • ${dhikr.titleAr}")
      .setContentText(dhikr.textAr)
      .setStyle(NotificationCompat.BigTextStyle().bigText("${dhikr.textAr}\n\nاضغط لفتح نافذة الذكر وتسجيل إنجازك"))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openIntent)
      .build()
    NotificationManagerCompat.from(context).notify(8401, notif)
  }

  private fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  private fun buildPrayerPendingIntent(
    context: Context,
    action: String,
    prayerNameAr: String,
    offsetMinutes: Int,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      this.action = action
      putExtra(EXTRA_PRAYER_NAME_AR, prayerNameAr)
      putExtra(EXTRA_OFFSET_MIN, offsetMinutes)
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun buildAdhkarPopupPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_ADHKAR_POPUP
    }
    return PendingIntent.getBroadcast(
      context,
      8400,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
