package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class TtsUiState(
  val isReady: Boolean = true,
  val isLoadingAudio: Boolean = false,
  val isSpeaking: Boolean = false,
  val activeId: String? = null,
  val activeTitle: String = "",
  val activeVoiceLabel: String = NeuralVoiceOption.HAMED.shortLabelAr,
  val usingNeuralVoice: Boolean = true,
  val isMiniBarVisible: Boolean = false,
  val speed: Float = 0.90f,
  val voiceOption: NeuralVoiceOption = NeuralVoiceOption.HAMED,
  val deepPitchEnabled: Boolean = true,
  val arabicSupported: Boolean = true,
  val errorMessage: String? = null,
)

/**
 * Arabic audio reader for Hadiths, Duas, and Seerah.
 * Primary engine: Free realistic deep husky male Arabic neural voice via EdgeTtsClient + ExoPlayer.
 * Fallback engine: On-device Android TextToSpeech selecting male Arabic voice with lowered deep pitch.
 */
@OptIn(UnstableApi::class)
class ArabicTtsManager(private val context: Context) {

  private val _state = MutableStateFlow(TtsUiState())
  val state: StateFlow<TtsUiState> = _state.asStateFlow()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private val edgeTtsClient = EdgeTtsClient(context.applicationContext)

  private var exoPlayer: ExoPlayer? = null
  private var fallbackTts: TextToSpeech? = null
  private var fallbackReady: Boolean = false
  private var fallbackSupported: Boolean = false

  private var activeSynthesisJob: Job? = null
  private var lastText: String? = null
  private var lastId: String? = null
  private var lastTitle: String = "قراءة صوتية"

  var onBeforeStartPlayback: (() -> Unit)? = null

  init {
    initFallbackEngine()
  }

  private fun getOrCreatePlayer(): ExoPlayer {
    exoPlayer?.let { return it }
    val player = ExoPlayer.Builder(context.applicationContext)
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
          .setUsage(C.USAGE_MEDIA)
          .build(),
        true,
      )
      .setHandleAudioBecomingNoisy(true)
      .build()

    player.addListener(object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
          _state.update { it.copy(isSpeaking = true, isLoadingAudio = false, errorMessage = null) }
        }
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED) {
          MediaPlaybackService.stopTts(context)
          _state.update { it.copy(isSpeaking = false, isLoadingAudio = false, activeId = null) }
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        val text = lastText
        val id = lastId
        if (text != null && id != null) {
          speakWithLocalFallback(id, text, _state.value.speed)
        } else {
          MediaPlaybackService.stopTts(context)
          _state.update {
            it.copy(
              isSpeaking = false,
              isLoadingAudio = false,
              activeId = null,
              errorMessage = "تعذر تشغيل القراءة الصوتية.",
            )
          }
        }
      }
    })
    exoPlayer = player
    return player
  }

  private fun initFallbackEngine() {
    fallbackTts = TextToSpeech(context.applicationContext) { status ->
      if (status == TextToSpeech.SUCCESS) {
        val engine = fallbackTts ?: return@TextToSpeech
        val res = engine.setLanguage(Locale("ar"))
        val supported = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        if (supported) {
          // Prefer an installed male Arabic voice if available
          runCatching {
            val maleVoice = engine.voices
              ?.firstOrNull { v ->
                v.locale.language == "ar" && (
                  v.name.contains("male", ignoreCase = true) ||
                    v.name.contains("ard", ignoreCase = true) ||
                    v.name.contains("arz", ignoreCase = true) ||
                    v.name.contains("hamed", ignoreCase = true)
                  )
              }
            if (maleVoice != null) {
              engine.voice = maleVoice
            }
          }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {
            _state.update {
              it.copy(
                isSpeaking = true,
                isLoadingAudio = false,
                activeId = utteranceId,
                usingNeuralVoice = false,
                activeVoiceLabel = "النطق المحلي (نبرة رجولية عميقة)",
                isMiniBarVisible = true,
                errorMessage = null,
              )
            }
          }

          override fun onDone(utteranceId: String?) {
            MediaPlaybackService.stopTts(context)
            _state.update { it.copy(isSpeaking = false, isLoadingAudio = false, activeId = null) }
          }

          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            MediaPlaybackService.stopTts(context)
            _state.update {
              it.copy(
                isSpeaking = false,
                isLoadingAudio = false,
                activeId = null,
                errorMessage = "تعذر تشغيل النطق الصوتي. تحقق من اتصال الإنترنت أو إعدادات الصوت.",
              )
            }
          }
        })
        fallbackReady = true
        fallbackSupported = supported
      }
    }
  }

  fun syncPreferences(speed: Float, voiceId: String, deepPitchEnabled: Boolean) {
    val clampedSpeed = speed.coerceIn(0.6f, 1.6f)
    val voice = NeuralVoiceOption.fromId(voiceId)
    _state.update {
      it.copy(
        speed = clampedSpeed,
        voiceOption = voice,
        deepPitchEnabled = deepPitchEnabled,
        activeVoiceLabel = if (it.usingNeuralVoice) voice.shortLabelAr else it.activeVoiceLabel,
      )
    }
  }

  fun speakOrToggle(
    id: String,
    text: String,
    speed: Float = _state.value.speed,
    title: String = "استماع صوتي",
  ) {
    val current = _state.value
    if ((current.isSpeaking || current.isLoadingAudio) && current.activeId == id) {
      stop()
      return
    }

    stopCurrentPlaybackOnly()
    onBeforeStartPlayback?.invoke()

    lastText = text
    lastId = id
    lastTitle = title

    val clampedSpeed = speed.coerceIn(0.6f, 1.6f)
    val voice = current.voiceOption
    val deepPitch = current.deepPitchEnabled

    MediaPlaybackService.startForTts(context, title)

    _state.update {
      it.copy(
        isLoadingAudio = true,
        isSpeaking = false,
        activeId = id,
        activeTitle = title,
        isMiniBarVisible = true,
        speed = clampedSpeed,
        usingNeuralVoice = true,
        activeVoiceLabel = voice.shortLabelAr,
        errorMessage = null,
      )
    }

    activeSynthesisJob = scope.launch {
      val result = edgeTtsClient.synthesizeToCache(
        text = text,
        voiceOption = voice,
        deepPitchEnabled = deepPitch,
        speed = clampedSpeed,
      )

      if (_state.value.activeId != id) return@launch

      result.fold(
        onSuccess = { mp3File ->
          val player = getOrCreatePlayer()
          player.setMediaItem(MediaItem.fromUri(Uri.fromFile(mp3File)))
          player.prepare()
          player.play()
          _state.update {
            it.copy(
              isLoadingAudio = false,
              isSpeaking = true,
              usingNeuralVoice = true,
              activeVoiceLabel = voice.shortLabelAr,
              errorMessage = null,
            )
          }
        },
        onFailure = {
          // Graceful fallback to local TTS with deep male pitch
          speakWithLocalFallback(id, text, clampedSpeed)
        },
      )
    }
  }

  private fun speakWithLocalFallback(id: String, text: String, speed: Float) {
    val engine = fallbackTts
    if (engine != null && fallbackReady && fallbackSupported) {
      engine.setSpeechRate(speed.coerceIn(0.6f, 1.6f))
      // Deep male pitch on fallback TTS so it avoids high-pitched robotic tone
      engine.setPitch(if (_state.value.deepPitchEnabled) 0.78f else 0.90f)
      val cleanSpeech = text.replace("ﷺ", "صلى الله عليه وسلم")
      engine.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, id)
      _state.update {
        it.copy(
          isLoadingAudio = false,
          isSpeaking = true,
          activeId = id,
          usingNeuralVoice = false,
          activeVoiceLabel = "النطق المحلي (نبرة عميقة)",
          isMiniBarVisible = true,
          errorMessage = null,
        )
      }
    } else {
      MediaPlaybackService.stopTts(context)
      _state.update {
        it.copy(
          isLoadingAudio = false,
          isSpeaking = false,
          activeId = null,
          errorMessage = "يرجى الاتصال بالإنترنت لتشغيل القارئ الرجولي الطبيعي أو تفعيل اللغة العربية في الجهاز.",
        )
      }
    }
  }

  fun setSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.6f, 1.6f)
    _state.update { it.copy(speed = clamped) }
    val currentId = _state.value.activeId
    val text = lastText
    if (_state.value.isSpeaking && currentId != null && text != null) {
      speakOrToggle(currentId, text, clamped, lastTitle)
    }
  }

  fun replay() {
    val id = lastId ?: return
    val text = lastText ?: return
    stopCurrentPlaybackOnly()
    _state.update { it.copy(activeId = null) }
    speakOrToggle(id, text, _state.value.speed, lastTitle)
  }

  private fun stopCurrentPlaybackOnly() {
    activeSynthesisJob?.cancel()
    activeSynthesisJob = null
    runCatching { exoPlayer?.stop() }
    runCatching { fallbackTts?.stop() }
  }

  fun stop() {
    stopCurrentPlaybackOnly()
    MediaPlaybackService.stopTts(context)
    _state.update { it.copy(isSpeaking = false, isLoadingAudio = false, activeId = null) }
  }

  fun dismissMiniBar() {
    stop()
    _state.update { it.copy(isMiniBarVisible = false, activeTitle = "") }
  }

  internal fun stopInternalFromService() {
    stopCurrentPlaybackOnly()
    _state.update { it.copy(isSpeaking = false, isLoadingAudio = false, activeId = null) }
  }

  fun openSystemTtsSettings() {
    val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  fun release() {
    stopCurrentPlaybackOnly()
    runCatching { exoPlayer?.release() }
    exoPlayer = null
    runCatching {
      fallbackTts?.stop()
      fallbackTts?.shutdown()
    }
    fallbackTts = null
  }
}
