package com.example.service.tts

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * Layer 3a (Fallback before Google): Queries system TTS services via ACTION_TTS_SERVICE
 * and connects strictly to non-Google engines in priority order:
 * 1. com.github.woheller69.ttsengine (SherpaTTS - MIT)
 * 2. com.siva_sub.nekotts (NekoTTS - MIT)
 * 3. Any other non-Google TTS engine supporting Arabic.
 */
class SystemArabicTtsEngine(context: Context) : ManagedArabicTtsEngine {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private var tts: TextToSpeech? = null
  private var ready: Boolean = false
  private var activePackage: String? = null
  private var candidatePackages: List<String> = emptyList()
  private var candidateIndex: Int = 0
  private var onReadyListeners = mutableListOf<() -> Unit>()

  override val tier: TtsEngineTier = TtsEngineTier.SYSTEM

  override val engineNameAr: String
    get() = when (activePackage) {
      PKG_SHERPA_TTS -> "SherpaTTS (محرك النظام)"
      PKG_NEKO_TTS -> "NekoTTS (محرك النظام)"
      null -> "محرك النظام العربي"
      else -> "محرك النظام العربي ($activePackage)"
    }

  override var lastErrorMessage: String? = null
    private set

  private var onStartCb: () -> Unit = {}
  private var onDoneCb: () -> Unit = {}
  private var onErrorCb: (String) -> Unit = {}

  init {
    refreshAndInit()
  }

  fun refreshAndInit() {
    candidatePackages = discoverNonGoogleTtsPackages(appContext)
    candidateIndex = 0
    ready = false
    lastErrorMessage = null
    tryNextCandidate()
  }

  fun addOnReadyListener(listener: () -> Unit) {
    onReadyListeners.add(listener)
  }

  private fun tryNextCandidate() {
    runCatching {
      tts?.stop()
      tts?.shutdown()
    }
    tts = null

    if (candidateIndex >= candidatePackages.size) {
      ready = false
      activePackage = null
      lastErrorMessage = "لم يُعثر على محرك نطق عربي مستقل (SherpaTTS أو NekoTTS) مثبّت في النظام."
      notifyReadyState()
      return
    }

    val pkg = candidatePackages[candidateIndex++]
    var createdEngine: TextToSpeech? = null
    createdEngine = TextToSpeech(
      appContext,
      { status ->
        val engine = createdEngine
        if (status != TextToSpeech.SUCCESS || engine == null) {
          tryNextCandidate()
          return@TextToSpeech
        }
        val langResult = runCatching { engine.setLanguage(Locale("ar")) }
          .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val supported = langResult != TextToSpeech.LANG_MISSING_DATA &&
          langResult != TextToSpeech.LANG_NOT_SUPPORTED

        if (!supported) {
          tryNextCandidate()
          return@TextToSpeech
        }

        selectBestArabicMaleVoice(engine)
        attachProgressListener(engine)
        tts = engine
        activePackage = pkg
        ready = true
        lastErrorMessage = null
        notifyReadyState()
      },
      pkg,
    )
  }

  private fun notifyReadyState() {
    scope.launch {
      onReadyListeners.forEach { it() }
    }
  }

  private fun attachProgressListener(engine: TextToSpeech) {
    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
      override fun onStart(utteranceId: String?) {
        scope.launch { onStartCb() }
      }

      override fun onDone(utteranceId: String?) {
        scope.launch { onDoneCb() }
      }

      @Deprecated("Deprecated in Java")
      override fun onError(utteranceId: String?) {
        scope.launch { onErrorCb("تعذر النطق عبر محرك النظام العربي.") }
      }
    })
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
      onErrorCb(lastErrorMessage ?: "محرك النظام العربي غير جاهز حالياً.")
      return
    }
    val prepared = ArabicSpeechTextHelper.prepareForArabicTts(text)
    if (prepared.isBlank()) {
      onDoneCb()
      return
    }
    engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
    engine.setPitch(0.88f)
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

  companion object {
    const val PKG_SHERPA_TTS = "com.github.woheller69.ttsengine"
    const val PKG_NEKO_TTS = "com.siva_sub.nekotts"
    const val PKG_GOOGLE_TTS = "com.google.android.tts"

    fun queryAllTtsServicePackages(context: Context): List<String> {
      val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
      val services: List<ResolveInfo> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          context.packageManager.queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION")
          context.packageManager.queryIntentServices(intent, 0)
        }
      }.getOrDefault(emptyList())
      return services.mapNotNull { it.serviceInfo?.packageName }.distinct()
    }

    fun discoverNonGoogleTtsPackages(context: Context): List<String> {
      val installed = queryAllTtsServicePackages(context)
        .filter { it != PKG_GOOGLE_TTS }
      val prioritized = mutableListOf<String>()
      if (installed.contains(PKG_SHERPA_TTS)) prioritized.add(PKG_SHERPA_TTS)
      if (installed.contains(PKG_NEKO_TTS)) prioritized.add(PKG_NEKO_TTS)
      installed.forEach { pkg ->
        if (!prioritized.contains(pkg)) prioritized.add(pkg)
      }
      return prioritized
    }

    fun selectBestArabicMaleVoice(engine: TextToSpeech) {
      runCatching {
        val maleVoice = engine.voices?.firstOrNull { v ->
          v.locale.language == "ar" && (
            v.name.contains("male", ignoreCase = true) ||
              v.name.contains("kareem", ignoreCase = true) ||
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
  }
}
