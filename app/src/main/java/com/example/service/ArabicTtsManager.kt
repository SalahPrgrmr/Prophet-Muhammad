package com.example.service

import android.content.Context
import android.util.Log
import com.example.service.tts.ArabicSpeechTextHelper
import com.example.service.tts.GoogleTtsEngine
import com.example.service.tts.ManagedArabicTtsEngine
import com.example.service.tts.PiperTtsEngine
import com.example.service.tts.PiperVoiceStyle
import com.example.service.tts.SystemArabicTtsEngine
import com.example.service.tts.TtsEngineSelector
import com.example.service.tts.TtsEngineTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TtsUiState(
  val isReady: Boolean = true,
  val isLoadingAudio: Boolean = false,
  val isSpeaking: Boolean = false,
  val activeId: String? = null,
  val activeTitle: String = "",
  val activeVoiceLabel: String = PiperVoiceStyle.KAREEM_CALM.shortLabelAr,
  val selectedEngineTier: TtsEngineTier = TtsEngineTier.AUTO,
  val activeEngineTier: TtsEngineTier = TtsEngineTier.PIPER,
  val voiceStyle: PiperVoiceStyle = PiperVoiceStyle.KAREEM_CALM,
  val isMiniBarVisible: Boolean = false,
  val speed: Float = 0.80f,
  val piperFailed: Boolean = false,
  val isEmergencyGoogle: Boolean = false,
  val noArabicEngineFound: Boolean = false,
  val warningMessage: String? = null,
  val errorMessage: String? = null,
  val installedTtsPackages: List<String> = emptyList(),
)

/**
 * Coordinates the 3-tier Arabic TTS engine architecture for Duas & Seerah:
 * 1. PiperTtsEngine (Sherpa-ONNX offline Kareem ar_JO-kareem-medium voice)
 * 2. SystemArabicTtsEngine (SherpaTTS / NekoTTS / non-Google Arabic system engines)
 * 3. GoogleTtsEngine (emergency fallback only, with clear user warning)
 */
class ArabicTtsManager(private val context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private val piperEngine = PiperTtsEngine(appContext)
  private val systemEngine = SystemArabicTtsEngine(appContext)
  private val googleEngine = GoogleTtsEngine(appContext)
  private val selector = TtsEngineSelector(
    context = appContext,
    piperEngine = piperEngine,
    systemEngine = systemEngine,
    googleEngine = googleEngine,
  )

  private val _state = MutableStateFlow(
    TtsUiState(
      installedTtsPackages = selector.installedEnginePackages(),
    ),
  )
  val state: StateFlow<TtsUiState> = _state.asStateFlow()

  private var activeEngine: ManagedArabicTtsEngine? = null
  private var activeSpeakJob: Job? = null
  private var lastText: String? = null
  private var lastId: String? = null
  private var lastTitle: String = "استماع صوتي"

  var onBeforeStartPlayback: (() -> Unit)? = null

  init {
    val refreshHook = { refreshDiagnosticsState() }
    systemEngine.addOnReadyListener(refreshHook)
    googleEngine.addOnReadyListener(refreshHook)
    scope.launch {
      if (piperEngine.hasModelAssets()) {
        piperEngine.ensureInitialized()
      }
      refreshDiagnosticsState()
    }
  }

  private fun refreshDiagnosticsState() {
    val preferred = _state.value.selectedEngineTier
    val outcome = selector.selectEngine(preferred)
    val label = when {
      outcome.engine != null -> outcome.engine.engineNameAr
      else -> _state.value.voiceStyle.shortLabelAr
    }
    _state.update { cur ->
      cur.copy(
        isReady = outcome.engine?.isReady() == true || outcome.shouldAttemptPiperInitFirst,
        activeEngineTier = outcome.effectiveTier,
        activeVoiceLabel = label,
        piperFailed = piperEngine.lastErrorMessage != null,
        isEmergencyGoogle = outcome.isEmergencyGoogle,
        noArabicEngineFound = outcome.noArabicEngineFound,
        warningMessage = outcome.warningMessageAr,
        installedTtsPackages = selector.installedEnginePackages(),
      )
    }
  }

  fun syncPreferences(
    speed: Float,
    voiceId: String,
    deepPitchEnabled: Boolean,
    engineTierId: String = _state.value.selectedEngineTier.id,
  ) {
    val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
    val style = when {
      voiceId == PiperVoiceStyle.KAREEM_MEASURED.id || !deepPitchEnabled -> PiperVoiceStyle.fromId(voiceId)
      else -> PiperVoiceStyle.fromId(voiceId)
    }
    val tier = TtsEngineTier.fromId(engineTierId)
    piperEngine.setVoiceStyle(style)

    val outcome = selector.selectEngine(tier)
    _state.update {
      it.copy(
        speed = clampedSpeed,
        voiceStyle = style,
        selectedEngineTier = tier,
        activeEngineTier = outcome.effectiveTier,
        activeVoiceLabel = outcome.engine?.engineNameAr ?: style.shortLabelAr,
        piperFailed = piperEngine.lastErrorMessage != null,
        isEmergencyGoogle = outcome.isEmergencyGoogle,
        warningMessage = outcome.warningMessageAr,
        installedTtsPackages = selector.installedEnginePackages(),
      )
    }
  }

  fun setEngineTier(tier: TtsEngineTier) {
    val outcome = selector.selectEngine(tier)
    _state.update {
      it.copy(
        selectedEngineTier = tier,
        activeEngineTier = outcome.effectiveTier,
        activeVoiceLabel = outcome.engine?.engineNameAr ?: it.voiceStyle.shortLabelAr,
        warningMessage = outcome.warningMessageAr,
        errorMessage = null,
        piperFailed = piperEngine.lastErrorMessage != null,
        isEmergencyGoogle = outcome.isEmergencyGoogle,
        noArabicEngineFound = outcome.noArabicEngineFound,
      )
    }
  }

  fun retryPiperInitialization() {
    _state.update {
      it.copy(
        errorMessage = null,
        warningMessage = "جاري إعادة محاولة تحميل نموذج Piper العربي...",
        piperFailed = false,
      )
    }
    piperEngine.retryInitialization { success, err ->
      if (success) {
        _state.update {
          it.copy(
            piperFailed = false,
            errorMessage = null,
            warningMessage = null,
            selectedEngineTier = if (it.selectedEngineTier == TtsEngineTier.SYSTEM) TtsEngineTier.PIPER else it.selectedEngineTier,
          )
        }
        refreshDiagnosticsState()
      } else {
        _state.update {
          it.copy(
            piperFailed = true,
            warningMessage = null,
            errorMessage = err ?: "تعذر تحميل نموذج Piper العربي (كريم). يمكنك التبديل إلى محرك النظام.",
          )
        }
      }
    }
  }

  fun switchToSystemEngine(replayLastIfErrored: Boolean = false) {
    val hadError = _state.value.errorMessage != null || _state.value.piperFailed
    systemEngine.refreshAndInit()
    val targetTier = when {
      systemEngine.isReady() -> TtsEngineTier.SYSTEM
      googleEngine.isReady() -> TtsEngineTier.GOOGLE
      else -> TtsEngineTier.SYSTEM
    }
    setEngineTier(targetTier)
    refreshDiagnosticsState()
    if (!systemEngine.isReady() && !googleEngine.isReady()) {
      openSystemTtsSettings()
      return
    }
    val textToReplay = lastText
    val idToReplay = lastId
    if (replayLastIfErrored && hadError && textToReplay != null && idToReplay != null) {
      speakOrToggle(idToReplay, textToReplay, _state.value.speed, lastTitle)
    }
  }

  fun speakTestShortDua(speed: Float = _state.value.speed) {
    val shortDiacritizedDua =
      "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ، وَاجْعَلْنِي مِنَ الصَّالِحِينَ."
    speakOrToggle(
      id = "tts_settings_short_test",
      text = shortDiacritizedDua,
      speed = speed,
      title = "اختبار الصوت العربي (دعاء قصير مشكول)",
    )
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

    val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
    val preparedSpeech = ArabicSpeechTextHelper.prepareForArabicTts(text)

    _state.update {
      it.copy(
        isLoadingAudio = true,
        isSpeaking = false,
        activeId = id,
        activeTitle = title,
        isMiniBarVisible = true,
        speed = clampedSpeed,
        errorMessage = null,
      )
    }

    activeSpeakJob = scope.launch {
      var outcome = selector.selectEngine(_state.value.selectedEngineTier)

      if (outcome.shouldAttemptPiperInitFirst) {
        piperEngine.ensureInitialized()
        outcome = selector.selectEngine(_state.value.selectedEngineTier)
      }

      if (_state.value.activeId != id) return@launch

      val engine = outcome.engine
      if (engine == null) {
        MediaPlaybackService.stopTts(appContext)
        _state.update {
          it.copy(
            isLoadingAudio = false,
            isSpeaking = false,
            activeId = null,
            piperFailed = piperEngine.lastErrorMessage != null,
            isEmergencyGoogle = false,
            noArabicEngineFound = outcome.noArabicEngineFound,
            warningMessage = outcome.warningMessageAr,
            errorMessage = outcome.errorMessageAr ?: "لم يتم العثور على محرك نطق عربي متاح.",
          )
        }
        if (outcome.noArabicEngineFound) {
          openSystemTtsSettings()
        }
        return@launch
      }

      activeEngine = engine
      MediaPlaybackService.startForTts(appContext, title)

      _state.update {
        it.copy(
          activeEngineTier = outcome.effectiveTier,
          activeVoiceLabel = engine.engineNameAr,
          piperFailed = piperEngine.lastErrorMessage != null,
          isEmergencyGoogle = outcome.isEmergencyGoogle,
          noArabicEngineFound = false,
          warningMessage = outcome.warningMessageAr,
          errorMessage = null,
        )
      }

      engine.setCallbacks(
        onStart = {
          if (_state.value.activeId == id) {
            _state.update {
              it.copy(
                isLoadingAudio = false,
                isSpeaking = true,
                activeVoiceLabel = engine.engineNameAr,
                isMiniBarVisible = true,
                errorMessage = null,
              )
            }
          }
        },
        onDone = {
          if (_state.value.activeId == id) {
            MediaPlaybackService.stopTts(appContext)
            _state.update {
              it.copy(
                isSpeaking = false,
                isLoadingAudio = false,
                activeId = null,
              )
            }
          }
        },
        onError = { msg ->
          if (_state.value.activeId == id) {
            Log.e(TAG, "TTS playback error on ${engine.tier}: $msg")
            val isPiperFailure = engine.tier == TtsEngineTier.PIPER

            // If Piper runtime synthesis or AudioTrack fails while on AUTO and a non-Google
            // system Arabic engine (SherpaTTS / NekoTTS) is ready, fall back seamlessly.
            if (isPiperFailure && _state.value.selectedEngineTier == TtsEngineTier.AUTO && systemEngine.isReady()) {
              val fallback = systemEngine
              activeEngine = fallback
              fallback.setCallbacks(
                onStart = {
                  _state.update {
                    it.copy(
                      isLoadingAudio = false,
                      isSpeaking = true,
                      piperFailed = true,
                      activeEngineTier = fallback.tier,
                      activeVoiceLabel = fallback.engineNameAr,
                      isEmergencyGoogle = false,
                      warningMessage = "تعذر تشغيل صوت Piper؛ تم التحويل إلى ${fallback.engineNameAr}.",
                    )
                  }
                },
                onDone = {
                  MediaPlaybackService.stopTts(appContext)
                  _state.update { it.copy(isSpeaking = false, isLoadingAudio = false, activeId = null) }
                },
                onError = { err2 ->
                  Log.e(TAG, "Fallback system TTS error: $err2")
                  MediaPlaybackService.stopTts(appContext)
                  _state.update {
                    it.copy(
                      isSpeaking = false,
                      isLoadingAudio = false,
                      activeId = null,
                      piperFailed = true,
                      errorMessage = err2,
                    )
                  }
                },
              )
              fallback.speak(preparedSpeech, clampedSpeed)
              return@setCallbacks
            }

            MediaPlaybackService.stopTts(appContext)
            _state.update {
              it.copy(
                isSpeaking = false,
                isLoadingAudio = false,
                activeId = null,
                piperFailed = it.piperFailed || isPiperFailure,
                errorMessage = msg,
              )
            }
          }
        },
      )

      engine.speak(preparedSpeech, clampedSpeed)
    }
  }

  fun setSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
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
    activeSpeakJob?.cancel()
    activeSpeakJob = null
    runCatching { piperEngine.stop() }
    runCatching { systemEngine.stop() }
    runCatching { googleEngine.stop() }
    activeEngine = null
  }

  fun stop() {
    stopCurrentPlaybackOnly()
    MediaPlaybackService.stopTts(appContext)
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

  internal fun dismissInternalFromService() {
    stopCurrentPlaybackOnly()
    _state.update {
      it.copy(
        isSpeaking = false,
        isLoadingAudio = false,
        activeId = null,
        isMiniBarVisible = false,
        activeTitle = "",
      )
    }
  }

  fun openSystemTtsSettings() {
    selector.openSystemTtsSettings()
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null, warningMessage = null) }
  }

  fun release() {
    stopCurrentPlaybackOnly()
    piperEngine.release()
    systemEngine.release()
    googleEngine.release()
  }

  companion object {
    private const val TAG = "ArabicTtsManager"
  }
}
