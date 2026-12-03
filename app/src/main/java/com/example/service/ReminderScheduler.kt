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
import com.example.data.seed.DuasSeedData
import com.example.data.seed.HadithSeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

private data class SpiritualReminderPayload(
  val categoryLabel: String,
  val title: String,
  val body: String,
  val footer: String,
)

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val app = context.applicationContext as? ProphetMuhammadApp ?: return@launch
        val settings = app.settingsDataStore.settingsFlow.first()
        if (!settings.dailyReminderEnabled || settings.doNotDisturbEnabled) {
          return@launch
        }
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (!ReminderScheduler.isWithinWindow(currentHour, settings.reminderStartHour, settings.reminderEndHour)) {
          return@launch
        }
        ReminderScheduler.postReminderNotification(context, settings.reminderContentType)
      } finally {
        pendingResult.finish()
      }
    }
  }
}

object ReminderScheduler {
  private const val CHANNEL_ID = "spiritual_reminders_channel_v2"
  private const val REQUEST_CODE = 5102

  private val sampleAyahs = listOf(
    Triple(
      "﴿وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ﴾",
      "تفسير السعدي: أي قريب ممن دعاه، مجيب لندائه، فليستجب العبد لربه بالإيمان والعمل.",
      "سورة البقرة: ١٨٦",
    ),
    Triple(
      "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
      "تفسير ابن كثير: تسكن قلوب المؤمنين وتستقر بذكر الله وتسبيحه وتلاوة كتابه.",
      "سورة الرعد: ٢٨",
    ),
    Triple(
      "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾",
      "تفسير الطبري: لكل شدة فرج قريب، ولن يغلب عسر واحد يسرين.",
      "سورة الشرح: ٥-٦",
    ),
    Triple(
      "﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ﴾",
      "تفسير القرطبي: من اعتمد بقلبه على الله كفاه همّه ويسّر له أمره.",
      "سورة الطلاق: ٣",
    ),
  )

  private val sampleAdhkar = listOf(
    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ" to "كلمتان خفيفتان على اللسان ثقيلتان في الميزان حبيبتان إلى الرحمن",
    "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ" to "من صلى عليّ صلاة صلى الله عليه بها عشراً",
    "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ" to "كنز من كنوز الجنة وفرج لكل هم",
    "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ" to "مفتاح الرزق وانشراح الصدر وتفريج الكروب",
  )

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(NotificationManager::class.java) ?: return
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "التذكيرات الإيمانية والورد اليومي",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "إشعارات تذكيرية لطيفة للأدعية والآيات والأحاديث والأذكار"
          enableLights(true)
          lightColor = 0xFF0284C7.toInt()
        }
        nm.createNotificationChannel(channel)
      }
    }
  }

  fun scheduleReminders(context: Context, settings: UserSettings) {
    ensureChannel(context)
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = pendingIntent(context)
    am.cancel(pi)

    if (!settings.dailyReminderEnabled || settings.doNotDisturbEnabled) {
      return
    }

    val intervalMs = settings.reminderIntervalMinutes.coerceAtLeast(15) * 60_000L
    val firstTriggerAt = SystemClock.elapsedRealtime() + intervalMs
    am.setInexactRepeating(
      AlarmManager.ELAPSED_REALTIME_WAKEUP,
      firstTriggerAt,
      intervalMs,
      pi,
    )
  }

  fun cancelReminders(context: Context) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    am.cancel(pendingIntent(context))
  }

  fun showTestReminder(context: Context, contentType: String) {
    postReminderNotification(context, contentType)
  }

  fun postReminderNotification(context: Context, contentType: String) {
    ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val payload = pickPayload(contentType)
    val openIntent = PendingIntent.getActivity(
      context,
      5103,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle("${payload.categoryLabel} • ${payload.title}")
      .setContentText(payload.body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .bigText("${payload.body}\n\n${payload.footer}"),
      )
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setColor(0xFF0284C7.toInt())
      .setAutoCancel(true)
      .setContentIntent(openIntent)
      .build()

    NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % 10000).toInt() + 6000, notification)
  }

  fun isWithinWindow(hour: Int, startHour: Int, endHour: Int): Boolean {
    return if (startHour <= endHour) {
      hour in startHour..endHour
    } else {
      hour >= startHour || hour <= endHour
    }
  }

  private fun pickPayload(contentType: String): SpiritualReminderPayload {
    val seed = ((System.currentTimeMillis() / 1000L) + Calendar.getInstance().get(Calendar.MINUTE)).toInt()
      .let { kotlin.math.abs(it) }
    val resolvedType = if (contentType == "ALL") {
      listOf("AYAH", "DUA", "HADITH", "DHIKR", "WIRD")[seed % 5]
    } else contentType

    return when (resolvedType) {
      "AYAH" -> {
        val (ayah, tafsir, ref) = sampleAyahs[seed % sampleAyahs.size]
        SpiritualReminderPayload("آية وتدبّر", ref, ayah, tafsir)
      }
      "DUA" -> {
        val dua = DuasSeedData.allDuas[seed % DuasSeedData.allDuas.size]
        SpiritualReminderPayload("دعاء نبوي", dua.titleAr, dua.duaText, dua.duaReference)
      }
      "HADITH" -> {
        val h = HadithSeedData.bundledHadiths[seed % HadithSeedData.bundledHadiths.size]
        SpiritualReminderPayload("من هدي النبوة", h.bookTitleAr, h.textAr, "الراوي: ${h.narratorAr}")
      }
      "DHIKR" -> {
        val (dhikr, virtue) = sampleAdhkar[seed % sampleAdhkar.size]
        SpiritualReminderPayload("روضة الذكر", "رتّب قلبك بالذكر", dhikr, virtue)
      }
      else -> SpiritualReminderPayload(
        "الورد اليومي للمسلم",
        "هل أتممت وردك اليوم؟",
        "دقائق معدودة مع آية وحديث وأذكار الصباح والمساء تملأ يومك طمأنينة وبركة.",
        "افتح تطبيق محمد ﷺ لمتابعة تقدمك",
      )
    }
  }

  private fun pendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java)
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
