package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import com.example.MainActivity
import com.example.ProphetMuhammadApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class MediaPlaybackService : MediaSessionService() {

  private var mediaSession: MediaSession? = null
  private var isTtsForegroundActive = false
  private var isForegroundPosted = false
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onCreate() {
    super.onCreate()
    isServiceRunning = true
    ensureChannel()
    val app = application as ProphetMuhammadApp
    val contentIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    mediaSession = MediaSession.Builder(this, app.quranAudioPlayer.exoPlayer)
      .setSessionActivity(contentIntent)
      .build()

    // Live-sync system notification when Quran or TTS playback state changes in background
    serviceScope.launch {
      combine(app.quranAudioPlayer.state, app.ttsManager.state) { qState, ttsState ->
        qState to ttsState
      }.collect { (qState, ttsState) ->
        if (!isForegroundPosted) return@collect
        val nm = getSystemService(NotificationManager::class.java) ?: return@collect
        when {
          qState.isPlaying || qState.isBuffering || (qState.isMiniPlayerVisible && !ttsState.isSpeaking) -> {
            val title = if (qState.currentAyahInSurah > 0) {
              "سورة ${qState.surahNameAr} • آية ${qState.currentAyahInSurah}"
            } else {
              "سورة ${qState.surahNameAr}"
            }
            val subtitle = buildString {
              append(qState.reciterNameAr)
              if (qState.isBuffering) append(" • جاري التحميل...")
              else if (!qState.isPlaying) append(" • متوقف مؤقتاً")
            }
            nm.notify(MEDIA_NOTIFICATION_ID, buildQuranNotification(title, subtitle, qState.isPlaying))
          }
          ttsState.isSpeaking || ttsState.isLoadingAudio -> {
            val title = ttsState.activeTitle.ifBlank { "القارئ الصوتي" }
            val sub = if (ttsState.isLoadingAudio) "جاري التحضير: ${ttsState.activeVoiceLabel}" else ttsState.activeVoiceLabel
            nm.notify(TTS_NOTIFICATION_ID, buildTtsNotification(title, sub))
          }
        }
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    ensureChannel()
    val app = application as ProphetMuhammadApp

    when (intent?.action) {
      ACTION_START_MEDIA -> {
        val qState = app.quranAudioPlayer.state.value
        val extraSurah = intent.getStringExtra(EXTRA_SURAH_TITLE)
        val extraReciter = intent.getStringExtra(EXTRA_RECITER_NAME)
        val title = extraSurah?.takeIf { it.isNotBlank() } ?: if (qState.currentAyahInSurah > 0) {
          "سورة ${qState.surahNameAr} • آية ${qState.currentAyahInSurah}"
        } else {
          "سورة ${qState.surahNameAr}"
        }
        val subtitle = extraReciter?.takeIf { it.isNotBlank() } ?: "${qState.reciterNameAr} — تلاوة القرآن الكريم"
        promoteToForeground(MEDIA_NOTIFICATION_ID, buildQuranNotification(title, subtitle, isPlaying = true))
      }

      ACTION_START_TTS -> {
        val title = intent.getStringExtra(EXTRA_TTS_TITLE) ?: "قراءة صوتية"
        isTtsForegroundActive = true
        val voice = app.ttsManager.state.value.activeVoiceLabel
        promoteToForeground(TTS_NOTIFICATION_ID, buildTtsNotification(title, voice))
      }

      ACTION_QURAN_TOGGLE -> {
        app.quranAudioPlayer.togglePlayPause()
      }

      ACTION_QURAN_NEXT -> {
        app.quranAudioPlayer.seekToNextAyah()
      }

      ACTION_QURAN_PREV -> {
        app.quranAudioPlayer.seekToPreviousAyah()
      }

      ACTION_STOP_ALL -> {
        isTtsForegroundActive = false
        app.quranAudioPlayer.dismissInternalFromService()
        app.ttsManager.dismissInternalFromService()
        if (!isForegroundPosted) {
          promoteToForeground(MEDIA_NOTIFICATION_ID, buildQuranNotification("تطبيق محمد ﷺ", "جاري الإيقاف...", false))
        }
        removeForegroundAndStop()
        return START_NOT_STICKY
      }

      ACTION_STOP_TTS -> {
        isTtsForegroundActive = false
        app.ttsManager.stopInternalFromService()
        val qState = app.quranAudioPlayer.state.value
        if (!qState.isPlaying && !qState.isMiniPlayerVisible) {
          if (!isForegroundPosted) {
            promoteToForeground(TTS_NOTIFICATION_ID, buildTtsNotification("تطبيق محمد ﷺ", "متوقف"))
          }
          removeForegroundAndStop()
          return START_NOT_STICKY
        }
      }

      else -> {
        if (!isForegroundPosted) {
          promoteToForeground(
            MEDIA_NOTIFICATION_ID,
            buildQuranNotification("تطبيق محمد ﷺ", "تشغيل التلاوة والصوتيات في الخلفية", isPlaying = false),
          )
        }
      }
    }
    return super.onStartCommand(intent, flags, startId)
  }

  private fun promoteToForeground(notificationId: Int, notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        notificationId,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
      )
    } else {
      startForeground(notificationId, notification)
    }
    isForegroundPosted = true
  }

  private fun removeForegroundAndStop() {
    isForegroundPosted = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    stopSelf()
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
    return mediaSession
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    val app = application as? ProphetMuhammadApp
    val qState = app?.quranAudioPlayer?.state?.value
    val ttsState = app?.ttsManager?.state?.value
    val keepAlive = (qState?.isPlaying == true) ||
      (qState?.isBuffering == true) ||
      (ttsState?.isSpeaking == true) ||
      isTtsForegroundActive
    if (!keepAlive) {
      removeForegroundAndStop()
    }
  }

  override fun onDestroy() {
    isServiceRunning = false
    isForegroundPosted = false
    serviceScope.cancel()
    mediaSession?.run {
      release()
      mediaSession = null
    }
    super.onDestroy()
  }

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(NotificationManager::class.java) ?: return
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "تشغيل التلاوة والصوتيات",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "إبقاء تلاوة القرآن الكريم والنطق الصوتي قيد التشغيل في الخلفية مع أزرار التحكم"
          setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
      }
    }
  }

  private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, MediaPlaybackService::class.java).setAction(action)
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun buildQuranNotification(title: String, subtitle: String, isPlaying: Boolean): Notification {
    val openIntent = PendingIntent.getActivity(
      this,
      1,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val toggleAction = NotificationCompat.Action(
      if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
      if (isPlaying) "إيقاف مؤقت" else "تشغيل",
      serviceActionPendingIntent(ACTION_QURAN_TOGGLE, 21),
    )
    val nextAction = NotificationCompat.Action(
      android.R.drawable.ic_media_next,
      "التالي",
      serviceActionPendingIntent(ACTION_QURAN_NEXT, 22),
    )
    val stopExitAction = NotificationCompat.Action(
      android.R.drawable.ic_menu_close_clear_cancel,
      "إيقاف وإغلاق",
      serviceActionPendingIntent(ACTION_STOP_ALL, 23),
    )

    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setContentIntent(openIntent)
      .setOngoing(isPlaying)
      .setSilent(true)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .addAction(toggleAction)
      .addAction(nextAction)
      .addAction(stopExitAction)
      .setColor(0xFF0284C7.toInt())

    mediaSession?.let { session ->
      builder.setStyle(
        MediaStyleNotificationHelper.MediaStyle(session)
          .setShowActionsInCompactView(0, 1, 2),
      )
    }
    return builder.build()
  }

  private fun buildTtsNotification(title: String, subtitle: String): Notification {
    val openIntent = PendingIntent.getActivity(
      this,
      10,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_audio)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setContentIntent(openIntent)
      .setOngoing(true)
      .setSilent(true)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .addAction(
        android.R.drawable.ic_menu_close_clear_cancel,
        "إيقاف وإغلاق",
        serviceActionPendingIntent(ACTION_STOP_ALL, 24),
      )
      .setColor(0xFF0284C7.toInt())
      .build()
  }

  companion object {
    const val CHANNEL_ID = "prophet_muhammad_media_channel"
    const val MEDIA_NOTIFICATION_ID = 1001
    const val TTS_NOTIFICATION_ID = 4041
    const val ACTION_START_MEDIA = "com.example.action.START_MEDIA"
    const val ACTION_START_TTS = "com.example.action.START_TTS"
    const val ACTION_STOP_TTS = "com.example.action.STOP_TTS"
    const val ACTION_QURAN_TOGGLE = "com.example.action.QURAN_TOGGLE"
    const val ACTION_QURAN_NEXT = "com.example.action.QURAN_NEXT"
    const val ACTION_QURAN_PREV = "com.example.action.QURAN_PREV"
    const val ACTION_STOP_ALL = "com.example.action.STOP_ALL"
    const val EXTRA_TTS_TITLE = "extra_tts_title"
    const val EXTRA_SURAH_TITLE = "extra_surah_title"
    const val EXTRA_RECITER_NAME = "extra_reciter_name"

    @Volatile
    private var isServiceRunning: Boolean = false

    fun startForQuran(
      context: Context,
      surahTitle: String = "",
      reciterName: String = "",
    ) {
      runCatching {
        val intent = Intent(context, MediaPlaybackService::class.java).apply {
          action = ACTION_START_MEDIA
          if (surahTitle.isNotBlank()) putExtra(EXTRA_SURAH_TITLE, surahTitle)
          if (reciterName.isNotBlank()) putExtra(EXTRA_RECITER_NAME, reciterName)
        }
        ContextCompat.startForegroundService(context, intent)
      }
    }

    fun startForTts(context: Context, title: String) {
      runCatching {
        val intent = Intent(context, MediaPlaybackService::class.java).apply {
          action = ACTION_START_TTS
          putExtra(EXTRA_TTS_TITLE, title)
        }
        ContextCompat.startForegroundService(context, intent)
      }
    }

    fun stopTts(context: Context) {
      if (!isServiceRunning) return
      runCatching {
        val intent = Intent(context, MediaPlaybackService::class.java).setAction(ACTION_STOP_TTS)
        context.startService(intent)
      }
    }

    fun stopAll(context: Context) {
      if (!isServiceRunning) return
      runCatching {
        val intent = Intent(context, MediaPlaybackService::class.java).setAction(ACTION_STOP_ALL)
        context.startService(intent)
      }
    }
  }
}
