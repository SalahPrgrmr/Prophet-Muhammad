package com.example.service.tts

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Layer 1 (Primary): Offline Arabic male voice powered by Piper Kareem (vits-piper-ar_JO-kareem-medium)
 * via Sherpa-ONNX. Zero internet required, authentic Fusha pronunciation with full diacritics.
 */
class PiperTtsEngine(context: Context) : ManagedArabicTtsEngine {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private val offlineEngine = OfflineTtsEngine(context.applicationContext)

  override val tier: TtsEngineTier = TtsEngineTier.PIPER
  override val engineNameAr: String
    get() = offlineEngine.activeVoiceStyle.shortLabelAr

  override val lastErrorMessage: String?
    get() = offlineEngine.initErrorMessage

  val isInitializing: Boolean
    get() = offlineEngine.isInitializing

  private var onStartCb: () -> Unit = {}
  private var onDoneCb: () -> Unit = {}
  private var onErrorCb: (String) -> Unit = {}

  init {
    if (hasModelAssets()) {
      scope.launch {
        offlineEngine.initialize()
      }
    }
  }

  fun hasModelAssets(): Boolean = offlineEngine.hasModelAssets()

  fun setVoiceStyle(style: PiperVoiceStyle) {
    offlineEngine.activeVoiceStyle = style
  }

  suspend fun ensureInitialized(): Result<Unit> {
    return offlineEngine.initialize()
  }

  fun retryInitialization(onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
    scope.launch {
      val res = offlineEngine.initialize()
      onResult(res.isSuccess, res.exceptionOrNull()?.localizedMessage)
    }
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
    val clamped = rate.coerceIn(0.5f, 2.0f)
    offlineEngine.speakAsync(
      text = text,
      rate = clamped,
      onStarted = { scope.launch { onStartCb() } },
      onCompleted = { scope.launch { onDoneCb() } },
      onError = { err -> scope.launch { onErrorCb(err) } },
    )
  }

  override fun stop() {
    offlineEngine.stop()
  }

  override fun isReady(): Boolean = offlineEngine.isInitialized

  override fun release() {
    offlineEngine.release()
  }
}
