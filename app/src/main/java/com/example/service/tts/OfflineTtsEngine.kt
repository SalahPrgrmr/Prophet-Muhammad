package com.example.service.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.math.tanh

/**
 * Wrapper around Sherpa-ONNX OfflineTts loading the local Piper Kareem Arabic voice model
 * from assets/piper-ar-kareem/ without requiring any internet connection.
 */
class OfflineTtsEngine(private val context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val initMutex = Mutex()

  @Volatile
  private var offlineTts: OfflineTts? = null

  @Volatile
  var isInitialized: Boolean = false
    private set

  @Volatile
  var isInitializing: Boolean = false
    private set

  @Volatile
  var initErrorMessage: String? = null
    private set

  @Volatile
  var activeVoiceStyle: PiperVoiceStyle = PiperVoiceStyle.KAREEM_CALM

  private var activePlaybackJob: Job? = null
  private val cancelled = AtomicBoolean(false)
  private var activeTrack: AudioTrack? = null
  private val trackLock = Any()

  fun hasModelAssets(): Boolean {
    return runCatching {
      val list = appContext.assets.list(ASSET_MODEL_DIR)?.toSet().orEmpty()
      val hasOnnx = list.any { it.endsWith(".onnx", ignoreCase = true) }
      val hasTokens = list.contains("tokens.txt")
      val hasEspeak = (appContext.assets.list("$ASSET_MODEL_DIR/espeak-ng-data")?.isNotEmpty() == true)
      hasOnnx && hasTokens && hasEspeak
    }.getOrDefault(false)
  }

  suspend fun initialize(): Result<Unit> = withContext(Dispatchers.IO) {
    if (isInitialized && offlineTts != null) {
      return@withContext Result.success(Unit)
    }
    initMutex.withLock {
      if (isInitialized && offlineTts != null) {
        return@withLock Result.success(Unit)
      }
      isInitializing = true
      initErrorMessage = null
      try {
        val assetFiles = appContext.assets.list(ASSET_MODEL_DIR)?.toList().orEmpty()
        val onnxFile = assetFiles.firstOrNull { it == PREFERRED_ONNX_MEDIUM }
          ?: assetFiles.firstOrNull { it == PREFERRED_ONNX_LOW }
          ?: assetFiles.firstOrNull { it.endsWith(".onnx", ignoreCase = true) }
          ?: throw IllegalStateException("ملف نموذج Piper (.onnx) غير موجود في assets/$ASSET_MODEL_DIR")

        if (!assetFiles.contains("tokens.txt")) {
          throw IllegalStateException("ملف الرموز tokens.txt غير موجود في assets/$ASSET_MODEL_DIR")
        }

        val espeakTargetDir = File(appContext.filesDir, "piper_ar_kareem_v1/espeak-ng-data")
        val sentinel = File(appContext.filesDir, "piper_ar_kareem_v1/.espeak_copied_v1")
        if (!sentinel.exists() || !espeakTargetDir.exists() || (espeakTargetDir.list()?.isEmpty() != false)) {
          copyAssetDirectory("$ASSET_MODEL_DIR/espeak-ng-data", espeakTargetDir)
          sentinel.parentFile?.mkdirs()
          sentinel.writeText("ok")
        }

        val vitsConfig = OfflineTtsVitsModelConfig(
          model = "$ASSET_MODEL_DIR/$onnxFile",
          tokens = "$ASSET_MODEL_DIR/tokens.txt",
          lexicon = "",
          dataDir = espeakTargetDir.absolutePath,
          noiseScale = 0.667f,
          noiseScaleW = 0.8f,
          lengthScale = 1.0f,
        )
        val modelConfig = OfflineTtsModelConfig(
          vits = vitsConfig,
          numThreads = 2,
          debug = false,
          provider = "cpu",
        )
        val ttsConfig = OfflineTtsConfig(
          model = modelConfig,
          ruleFsts = "",
          ruleFars = "",
          maxNumSentences = 1,
          silenceScale = 0.24f,
        )

        val instance = OfflineTts(
          assetManager = appContext.assets,
          config = ttsConfig,
        )
        offlineTts = instance
        isInitialized = true
        isInitializing = false
        initErrorMessage = null
        Result.success(Unit)
      } catch (t: Throwable) {
        Log.e(TAG, "Failed to initialize Sherpa-ONNX Piper OfflineTts", t)
        isInitialized = false
        isInitializing = false
        val msg = "تعذر تهيئة محرك Piper العربي (كريم): ${t.localizedMessage ?: "خطأ في تحميل النموذج"}"
        initErrorMessage = msg
        Result.failure(IllegalStateException(msg, t))
      }
    }
  }

  private fun copyAssetDirectory(assetPath: String, destDir: File) {
    val children = appContext.assets.list(assetPath) ?: emptyArray()
    if (children.isEmpty()) {
      destDir.parentFile?.mkdirs()
      appContext.assets.open(assetPath).use { input ->
        FileOutputStream(destDir).use { output ->
          input.copyTo(output)
        }
      }
    } else {
      if (!destDir.exists()) destDir.mkdirs()
      for (child in children) {
        copyAssetDirectory("$assetPath/$child", File(destDir, child))
      }
    }
  }

  fun createAudioTrack(sampleRate: Int): AudioTrack {
    val safeSampleRate = if (sampleRate > 0) sampleRate else 22050
    val channelConfig = AudioFormat.CHANNEL_OUT_MONO
    val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    // 1. حساب الحد الأدنى لحجم المخزن المؤقت
    var minBufferSize = AudioTrack.getMinBufferSize(safeSampleRate, channelConfig, audioFormat)

    // 2. إذا فشل الحساب (قيمة سالبة أو صفر)، استخدم قيمة احتياطية آمنة
    if (minBufferSize <= 0) {
      minBufferSize = safeSampleRate * 2 // تقدير آمن لثانية واحدة من الصوت
    }

    // 3. ضاعف الحجم لضمان عدم انقطاع الصوت
    val bufferSizeInBytes = minBufferSize * 2

    return AudioTrack.Builder()
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
          .build(),
      )
      .setAudioFormat(
        AudioFormat.Builder()
          .setEncoding(audioFormat)
          .setSampleRate(safeSampleRate)
          .setChannelMask(channelConfig)
          .build(),
      )
      .setBufferSizeInBytes(bufferSizeInBytes)
      .setTransferMode(AudioTrack.MODE_STREAM)
      .build()
  }

  /**
   * Converts normalized float PCM samples from Piper [-1.0, 1.0] into 16-bit signed PCM shorts
   * suitable for ENCODING_PCM_16BIT AudioTrack.
   */
  private fun floatSamplesToPcm16(samples: FloatArray): ShortArray {
    return ShortArray(samples.size) { i ->
      val soft = tanh((samples[i] * 1.04f).toDouble()).toFloat().coerceIn(-1.0f, 1.0f)
      (soft * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
  }

  /**
   * Skips the standard 44-byte WAV header before sending raw PCM bytes to AudioTrack.write().
   */
  private fun writeWavBytesSkippingHeader(wavBytes: ByteArray, track: AudioTrack): Int {
    if (wavBytes.size <= WAV_HEADER_SIZE) return 0
    val dataOffset = WAV_HEADER_SIZE
    val pcmLength = wavBytes.size - dataOffset
    val writtenBytes = track.write(wavBytes, dataOffset, pcmLength, AudioTrack.WRITE_BLOCKING)
    return if (writtenBytes > 0) writtenBytes / BYTES_PER_PCM16_FRAME else 0
  }

  /**
   * Reads a generated WAV file while skipping the 44-byte WAV header before streaming to AudioTrack.
   */
  @Suppress("unused")
  private fun playWavFileSkippingHeader(wavFile: File, track: AudioTrack): Long {
    if (!wavFile.exists() || wavFile.length() <= WAV_HEADER_SIZE) return 0L
    var totalFrames = 0L
    FileInputStream(wavFile).use { input ->
      var skipped = 0L
      while (skipped < WAV_HEADER_SIZE) {
        val step = input.skip(WAV_HEADER_SIZE - skipped)
        if (step <= 0L) {
          if (input.read() == -1) break
          skipped += 1L
        } else {
          skipped += step
        }
      }
      val buffer = ByteArray(8192)
      while (!cancelled.get()) {
        val read = input.read(buffer)
        if (read <= 0) break
        val evenBytes = read and 1.inv()
        if (evenBytes > 0) {
          val written = track.write(buffer, 0, evenBytes, AudioTrack.WRITE_BLOCKING)
          if (written > 0) totalFrames += (written / BYTES_PER_PCM16_FRAME).toLong()
        }
      }
    }
    return totalFrames
  }

  fun speakAsync(
    text: String,
    rate: Float,
    onStarted: () -> Unit,
    onCompleted: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val previousJob = activePlaybackJob
    stop()
    cancelled.set(false)

    activePlaybackJob = scope.launch {
      runCatching { previousJob?.cancelAndJoin() }
      if (cancelled.get() || !isActive) return@launch

      if (!isInitialized || offlineTts == null) {
        val initRes = initialize()
        if (initRes.isFailure) {
          onError(initErrorMessage ?: "فشل تحميل نموذج Piper العربي (كريم).")
          return@launch
        }
      }

      val tts = offlineTts
      if (tts == null) {
        onError("محرك Piper غير جاهز حالياً.")
        return@launch
      }

      var sampleRate = runCatching { tts.sampleRate() }.getOrDefault(22050).let {
        if (it > 0) it else 22050
      }

      var track: AudioTrack? = null
      try {
        val prepared = ArabicSpeechTextHelper.prepareForArabicTts(text)
        val chunks = ArabicSpeechTextHelper.splitSentencesForStreaming(prepared)
        val effectiveSpeed = (rate * activeVoiceStyle.speedScaleFactor).coerceIn(0.5f, 2.0f)

        var startedNotified = false
        var totalFramesWritten = 0L

        for (chunk in chunks) {
          if (cancelled.get() || !isActive) break

          val generated = tts.generate(
            text = chunk,
            sid = 0,
            speed = effectiveSpeed,
          )
          if (cancelled.get() || !isActive) break

          val samples = generated.samples
          if (samples.isEmpty()) continue

          if (track == null) {
            val audioSr = generated.sampleRate
            if (audioSr > 0) sampleRate = audioSr
            val createdTrack = createAudioTrack(sampleRate)
            if (createdTrack.state != AudioTrack.STATE_INITIALIZED) {
              runCatching { createdTrack.release() }
              throw IllegalStateException("AudioTrack did not reach STATE_INITIALIZED (sampleRate=$sampleRate)")
            }
            track = createdTrack
            synchronized(trackLock) {
              activeTrack = createdTrack
            }
            createdTrack.play()
          }

          val activeAudioTrack = track ?: break
          if (!startedNotified) {
            startedNotified = true
            onStarted()
          }

          val pcm16 = floatSamplesToPcm16(samples)
          var offset = 0
          while (offset < pcm16.size && !cancelled.get() && isActive) {
            val count = min(PCM_WRITE_BLOCK_SHORTS, pcm16.size - offset)
            val written = activeAudioTrack.write(pcm16, offset, count, AudioTrack.WRITE_BLOCKING)
            if (written < 0) {
              throw IllegalStateException("AudioTrack.write failed with code=$written at sampleRate=$sampleRate")
            }
            totalFramesWritten += written.toLong()
            offset += written
          }

          // Brief natural pause between sentences (16-bit PCM silence)
          if (!cancelled.get() && isActive && chunks.size > 1) {
            val pauseSamples = ShortArray((sampleRate * 0.14f).toInt())
            val w = activeAudioTrack.write(pauseSamples, 0, pauseSamples.size, AudioTrack.WRITE_BLOCKING)
            if (w > 0) totalFramesWritten += w.toLong()
          }
        }

        val activeAudioTrack = track
        if (activeAudioTrack != null && !cancelled.get() && isActive) {
          // Tail silence so final syllable finishes cleanly before stopping track
          val tailPad = ShortArray((sampleRate * 0.18f).toInt())
          val tailWritten = activeAudioTrack.write(tailPad, 0, tailPad.size, AudioTrack.WRITE_BLOCKING)
          if (tailWritten > 0) totalFramesWritten += tailWritten.toLong()

          val waitStartMs = System.currentTimeMillis()
          val maxWaitMs = ((totalFramesWritten * 1000L) / sampleRate).coerceIn(250L, 120_000L) + 400L
          while (!cancelled.get() && isActive) {
            val headPos = runCatching { activeAudioTrack.playbackHeadPosition.toLong() and 0xFFFFFFFFL }
              .getOrDefault(totalFramesWritten)
            if (headPos >= totalFramesWritten || (System.currentTimeMillis() - waitStartMs) >= maxWaitMs) {
              break
            }
            delay(35L)
          }
          if (!cancelled.get() && isActive) {
            onCompleted()
          }
        } else if (!cancelled.get() && isActive && !startedNotified) {
          onCompleted()
        }
      } catch (t: Throwable) {
        Log.e(TAG, "Piper AudioTrack creation/playback failed (sampleRate=$sampleRate)", t)
        if (!cancelled.get()) {
          val reason = t.localizedMessage ?: "خطأ في مخرج الصوت"
          onError("تعذر تشغيل صوت Piper ($reason). يُرجى التبديل إلى محرك النظام.")
        }
      } finally {
        val toRelease = track
        synchronized(trackLock) {
          if (toRelease != null) {
            runCatching {
              toRelease.pause()
              toRelease.flush()
              toRelease.release()
            }
            if (activeTrack === toRelease) {
              activeTrack = null
            }
          }
        }
      }
    }
  }

  fun stop() {
    cancelled.set(true)
    activePlaybackJob?.cancel()
    activePlaybackJob = null
    synchronized(trackLock) {
      activeTrack?.let { tr ->
        runCatching {
          tr.pause()
          tr.flush()
          tr.release()
        }
      }
      activeTrack = null
    }
  }

  fun release() {
    stop()
    runCatching { offlineTts?.release() }
    offlineTts = null
    isInitialized = false
  }

  companion object {
    private const val TAG = "OfflineTtsEngine"
    const val ASSET_MODEL_DIR = "piper-ar-kareem"
    private const val PREFERRED_ONNX_MEDIUM = "ar_JO-kareem-medium.onnx"
    private const val PREFERRED_ONNX_LOW = "ar_JO-kareem-low.onnx"
    private const val WAV_HEADER_SIZE = 44
    private const val BYTES_PER_PCM16_FRAME = 2
    private const val PCM_WRITE_BLOCK_SHORTS = 4096
  }
}
