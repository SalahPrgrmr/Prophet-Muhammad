package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.ProphetMuhammadApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AdhanMuezzinOption(val id: String, val labelAr: String, val descAr: String, val rawResId: Int?) {
  MAKKAH("makkah", "أذان الحرم المكي (هادئ)", "نغمة حجازية هادئة ومريحة للأذن", R.raw.adhan_makkah),
  MADINAH("madinah", "أذان المسجد النبوي (وقور)", "نغمة بياتي مدنية مطمئنة", R.raw.adhan_madinah),
  QUDS("quds", "أذان المسجد الأقصى", "نغمة روحانية دافئة", R.raw.adhan_quds),
  CUSTOM("custom", "ملف صوتي مخصص من الجهاز", "اختيار ملف MP3 أو WAV بصيغة آمنة", null),
  ;

  companion object {
    fun fromId(id: String): AdhanMuezzinOption = entries.firstOrNull { it.id == id } ?: MAKKAH
  }
}

class AdhanPlaybackService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var mediaPlayer: MediaPlayer? = null
  private var audioManager: AudioManager? = null
  private var focusRequest: AudioFocusRequest? = null

  override fun onCreate() {
    super.onCreate()
    audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    ensureChannel()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val action = intent?.action ?: ACTION_PLAY_ADHAN
    if (action == ACTION_STOP_ADHAN) {
      stopPlaybackAndSelf()
      return START_NOT_STICKY
    }

    val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME_AR).orEmpty().ifBlank { "الصلاة" }
    val isPreview = action == ACTION_PREVIEW_ADHAN

    // Immediately promote to foreground within Android's strict 5-second limit
    val notificationTitle = if (isPreview) "معاينة صوت الأذان" else "حان الآن موعد صلاة $prayerName"
    val notificationBody = if (isPreview) "جاري تشغيل نغمة الأذان المختارة..." else "الله أكبر الله أكبر — اضغط لإيقاف الصوت"
    startForeground(NOTIFICATION_ID, buildNotification(notificationTitle, notificationBody))

    val app = applicationContext as? ProphetMuhammadApp
    val settings = app?.settingsDataStore?.settingsState?.value
    val soundId = intent?.getStringExtra(EXTRA_SOUND_ID)?.takeIf { it.isNotBlank() }
      ?: settings?.adhanSoundId ?: "makkah"
    val customUri = intent?.getStringExtra(EXTRA_CUSTOM_URI)?.takeIf { it.isNotBlank() }
      ?: settings?.adhanCustomUri ?: ""

    playAdhanAudio(soundId, customUri, prayerName, isPreview)
    return START_NOT_STICKY
  }

  private fun playAdhanAudio(
    soundId: String,
    customUriStr: String,
    prayerName: String,
    isPreview: Boolean,
  ) {
    releaseMediaPlayer()
    requestAudioFocus()
    _isPlaying.value = true

    val player = MediaPlayer().apply {
      setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build(),
      )
      setOnCompletionListener {
        stopPlaybackAndSelf()
      }
      setOnErrorListener { _, what, extra ->
        Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
        if (soundId == "custom") {
          handleCustomAudioFailure("تعذر تشغيل ملف الأذان المخصص ($what)، تم الرجوع تلقائياً لأذان مكة الافتراضي.")
          playRawResource(R.raw.adhan_makkah)
        } else {
          stopPlaybackAndSelf()
        }
        true
      }
    }
    mediaPlayer = player

    if (soundId == "custom") {
      if (customUriStr.isBlank()) {
        handleCustomAudioFailure("لم يتم تحديد ملف أذان مخصص، تم الرجوع تلقائياً لأذان مكة الافتراضي.")
        playRawResource(R.raw.adhan_makkah)
        return
      }
      try {
        val uri = Uri.parse(customUriStr)
        val pfd = contentResolver.openFileDescriptor(uri, "r")
          ?: throw IllegalStateException("File descriptor was null")
        pfd.use {
          player.setDataSource(it.fileDescriptor)
          player.prepare()
          player.start()
        }
        return
      } catch (e: Exception) {
        Log.e(TAG, "Custom Adhan URI failed: $customUriStr", e)
        handleCustomAudioFailure(
          "تم حذف أو نقل ملف الأذان المخصص أو فقدان صلاحية الوصول إليه، لذا تم الرجوع تلقائياً لأذان مكة الافتراضي.",
        )
        playRawResource(R.raw.adhan_makkah)
        return
      }
    }

    val rawRes = AdhanMuezzinOption.fromId(soundId).rawResId ?: R.raw.adhan_makkah
    playRawResource(rawRes)
  }

  private fun playRawResource(rawResId: Int) {
    try {
      releaseMediaPlayer()
      val afd = resources.openRawResourceFd(rawResId)
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
        )
        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        afd.close()
        setOnCompletionListener { stopPlaybackAndSelf() }
        setOnErrorListener { _, _, _ ->
          stopPlaybackAndSelf()
          true
        }
        prepare()
        start()
      }
      mediaPlayer = player
    } catch (e: Exception) {
      Log.e(TAG, "Fallback raw Adhan failed", e)
      stopPlaybackAndSelf()
    }
  }

  private fun handleCustomAudioFailure(message: String) {
    val app = applicationContext as? ProphetMuhammadApp ?: return
    serviceScope.launch(Dispatchers.IO) {
      app.settingsDataStore.revertCustomAdhanToDefault(message)
    }
    postFallbackWarningNotification(message)
  }

  private fun postFallbackWarningNotification(message: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    val openIntent = PendingIntent.getActivity(
      this,
      7803,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notif = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle("تنبيه صوت الأذان المخصص")
      .setContentText(message)
      .setStyle(NotificationCompat.BigTextStyle().bigText(message))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openIntent)
      .build()
    NotificationManagerCompat.from(this).notify(FALLBACK_NOTIFICATION_ID, notif)
  }

  private fun buildNotification(title: String, body: String) =
    NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle(title)
      .setContentText(body)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setOngoing(true)
      .setContentIntent(
        PendingIntent.getActivity(
          this,
          7801,
          Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
          },
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ),
      )
      .addAction(
        R.drawable.ic_notification_audio,
        "إيقاف الأذان",
        PendingIntent.getService(
          this,
          7802,
          Intent(this, AdhanPlaybackService::class.java).apply { action = ACTION_STOP_ADHAN },
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ),
      )
      .build()

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(NotificationManager::class.java) ?: return
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "الأذان وتنبيهات الصلاة",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "تشغيل الأذان في الخلفية والتنبيه قبل أوقات الصلاة"
        }
        nm.createNotificationChannel(channel)
      }
    }
  }

  private fun requestAudioFocus() {
    val am = audioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
        )
        .setOnAudioFocusChangeListener { change ->
          if (change == AudioManager.AUDIOFOCUS_LOSS) {
            stopPlaybackAndSelf()
          }
        }
        .build()
      focusRequest = req
      am.requestAudioFocus(req)
    }
  }

  private fun releaseMediaPlayer() {
    runCatching {
      mediaPlayer?.stop()
    }
    runCatching {
      mediaPlayer?.release()
    }
    mediaPlayer = null
  }

  private fun stopPlaybackAndSelf() {
    _isPlaying.value = false
    releaseMediaPlayer()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest?.let { req -> runCatching { audioManager?.abandonAudioFocusRequest(req) } }
    }
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  override fun onDestroy() {
    _isPlaying.value = false
    releaseMediaPlayer()
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val TAG = "AdhanPlaybackService"
    const val CHANNEL_ID = "adhan_playback_channel_v1"
    const val NOTIFICATION_ID = 7800
    const val FALLBACK_NOTIFICATION_ID = 7809

    const val ACTION_PLAY_ADHAN = "com.example.action.PLAY_ADHAN"
    const val ACTION_PREVIEW_ADHAN = "com.example.action.PREVIEW_ADHAN"
    const val ACTION_STOP_ADHAN = "com.example.action.STOP_ADHAN"

    const val EXTRA_PRAYER_NAME_AR = "extra_prayer_name_ar"
    const val EXTRA_SOUND_ID = "extra_sound_id"
    const val EXTRA_CUSTOM_URI = "extra_custom_uri"

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun startAdhan(context: Context, prayerNameAr: String, soundId: String? = null, customUri: String? = null) {
      val intent = Intent(context, AdhanPlaybackService::class.java).apply {
        action = ACTION_PLAY_ADHAN
        putExtra(EXTRA_PRAYER_NAME_AR, prayerNameAr)
        if (!soundId.isNullOrBlank()) putExtra(EXTRA_SOUND_ID, soundId)
        if (!customUri.isNullOrBlank()) putExtra(EXTRA_CUSTOM_URI, customUri)
      }
      ContextCompat.startForegroundService(context, intent)
    }

    fun previewAdhan(context: Context, soundId: String, customUri: String) {
      val intent = Intent(context, AdhanPlaybackService::class.java).apply {
        action = ACTION_PREVIEW_ADHAN
        putExtra(EXTRA_PRAYER_NAME_AR, "معاينة الأذان")
        putExtra(EXTRA_SOUND_ID, soundId)
        putExtra(EXTRA_CUSTOM_URI, customUri)
      }
      ContextCompat.startForegroundService(context, intent)
    }

    fun stopAdhan(context: Context) {
      val intent = Intent(context, AdhanPlaybackService::class.java).apply {
        action = ACTION_STOP_ADHAN
      }
      runCatching { context.startService(intent) }
    }
  }
}
