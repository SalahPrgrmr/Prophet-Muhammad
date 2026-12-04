package com.example.service.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * Layer 3b (Emergency fallback ONLY): Bound to com.google.android.tts only when
 * neither Piper Kareem nor SherpaTTS/NekoTTS/system Arabic engines are available.
 */
class GoogleTtsEngine(context: Context) : ManagedArabicTtsEngine {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private var tts: TextToSpeech? = null
  private var ready: Boolean = false
  private var onReadyListeners = mutableListOf<() -> Unit>()

  override val tier: TtsEngineTier = TtsEngineTier.GOOGLE
  override val engineNameAr: String = "Google TTS (طوارئ مؤقت)"

  override var lastErrorMessage: String? = null
    private set

  private var onStartCb: () -> Unit = {}
  private var onDoneCb: () -> Unit = {}
  private var onErrorCb: (String) -> Unit = {}

  init {
    initEmergencyEngine()
  }

  fun addOnReadyListener(listener: () -> Unit) {
    onReadyListeners.add(listener)
  }

  private fun initEmergencyEngine() {
    val installed = SystemArabicTtsEngine.queryAllTtsServicePackages(appContext)
    if (!installed.contains(SystemArabicTtsEngine.PKG_GOOGLE_TTS)) {
      ready = false
      lastErrorMessage = "محرك Google TTS غير متوفر على الجهاز."
      return
    }

    var created: TextToSpeech? = null
    created = TextToSpeech(
      appContext,
      { status ->
        val engine = created
        if (status != TextToSpeech.SUCCESS || engine == null) {
          ready = false
          lastErrorMessage = "تعذر الاتصال بمحرك النطق الاحتياطي."
          scope.launch { onReadyListeners.forEach { it() } }
          return@TextToSpeech
        }

        val langRes = runCatching { engine.setLanguage(Locale("ar")) }
          .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val supported = langRes != TextToSpeech.LANG_MISSING_DATA &&
          langRes != TextToSpeech.LANG_NOT_SUPPORTED

        if (supported) {
          SystemArabicTtsEngine.selectBestArabicMaleVoice(engine)
          engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
              scope.launch { onStartCb() }
            }

            override fun onDone(utteranceId: String?) {
              scope.launch { onDoneCb() }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
              scope.launch { onErrorCb("فشل تشغيل النطق الاحتياطي من النظام.") }
            }
          })
          tts = engine
          ready = true
          lastErrorMessage = null
        } else {
          ready = false
          lastErrorMessage = "الحزمة العربية غير محمّلة في إعدادات TTS بالجهاز."
        }
        scope.launch { onReadyListeners.forEach { it() } }
      },
      SystemArabicTtsEngine.PKG_GOOGLE_TTS,
    )
  }

  override fun setCallbacks(
    onStart: () -> Unit,
    onDone: () -> Unit,
    onError: (String) -> Unit,
  ) {
    onStartCb = onStart
    onDoneCb = onDone
    onErrorCb = onError
  }

  override fun speak(text: String, rate: Float) {
    val engine = tts
    if (!ready || engine == null) {
      onErrorCb(lastErrorMessage ?: "محرك اللغة العربية غير متاح.")
      return
    }
    val prepared = ArabicSpeechTextHelper.prepareForArabicTts(text)
    if (prepared.isBlank()) {
      onDoneCb()
      return
    }
    engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
    engine.setPitch(0.84f)
    engine.speak(prepared, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
  }

  override fun stop() {
    runCatching { tts?.stop() }
  }

  override fun isReady(): Boolean = ready

  override fun release() {
    ready = false
    runCatching {
      tts?.stop()
      tts?.shutdown()
    }
    tts = null
  }
}
