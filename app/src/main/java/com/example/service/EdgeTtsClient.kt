package com.example.service

import android.content.Context
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

enum class NeuralVoiceOption(
  val voiceId: String,
  val labelAr: String,
  val shortLabelAr: String,
  val basePitchPercent: Int,
) {
  HAMED(
    voiceId = "ar-SA-HamedNeural",
    labelAr = "حامد — صوت فصيح أجش وعميق",
    shortLabelAr = "حامد (أجش عميق)",
    basePitchPercent = -12,
  ),
  SHAKIR(
    voiceId = "ar-EG-ShakirNeural",
    labelAr = "شاكر — صوت رخيم دافئ ووقور",
    shortLabelAr = "شاكر (رخيم دافئ)",
    basePitchPercent = -10,
  ),
  HAMDAN(
    voiceId = "ar-AE-HamdanNeural",
    labelAr = "حمدان — صوت هادئ متزن",
    shortLabelAr = "حمدان (رصين هادئ)",
    basePitchPercent = -10,
  ),
  LAITH(
    voiceId = "ar-SY-LaithNeural",
    labelAr = "ليث — صوت جهوري واضح",
    shortLabelAr = "ليث (جهوري فصيح)",
    basePitchPercent = -11,
  );

  companion object {
    fun fromId(id: String): NeuralVoiceOption {
      return entries.firstOrNull { it.voiceId == id } ?: HAMED
    }
  }
}

/**
 * Free, zero-API-key Arabic neural voice client powered by Microsoft Edge ReadAloud Neural TTS
 * with Sec-MS-GEC SHA-256 handshake, local disk MP3 caching, and sentence-safe chunking.
 */
class EdgeTtsClient(private val context: Context) {

  private val client: OkHttpClient = NetworkModule.okHttpClient.newBuilder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(25, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .pingInterval(15, TimeUnit.SECONDS)
    .build()

  private val cacheDir: File by lazy {
    File(context.cacheDir, "neural_tts").apply { mkdirs() }
  }

  suspend fun synthesizeToCache(
    text: String,
    voiceOption: NeuralVoiceOption,
    deepPitchEnabled: Boolean,
    speed: Float,
  ): Result<File> = withContext(Dispatchers.IO) {
    val cleanText = text
      .replace("ﷺ", "صلى الله عليه وسلم")
      .replace("﴿", "")
      .replace("﴾", "")
      .replace(Regex("\\s+"), " ")
      .trim()

    if (cleanText.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Empty text"))
    }

    val pitchPercent = if (deepPitchEnabled) voiceOption.basePitchPercent else -3
    val pitchStr = if (pitchPercent >= 0) "+$pitchPercent%" else "$pitchPercent%"
    val rateDelta = ((speed.coerceIn(0.6f, 1.6f) - 1.0f) * 100f).roundToInt().coerceIn(-40, 60)
    val rateStr = if (rateDelta >= 0) "+$rateDelta%" else "$rateDelta%"

    val cacheKey = sha256Hex("${voiceOption.voiceId}|$pitchStr|$rateStr|$cleanText")
    val cachedFile = File(cacheDir, "$cacheKey.mp3")
    if (cachedFile.exists() && cachedFile.length() > 512L) {
      return@withContext Result.success(cachedFile)
    }

    val chunks = splitIntoChunks(cleanText, maxChars = 950)
    val combinedAudio = ByteArrayOutputStream()

    for (chunk in chunks) {
      val chunkBytes = withTimeoutOrNull(18_000L) {
        synthesizeSingleChunk(
          chunkText = chunk,
          voiceId = voiceOption.voiceId,
          pitchStr = pitchStr,
          rateStr = rateStr,
        )
      }
      if (chunkBytes == null || chunkBytes.isEmpty()) {
        return@withContext Result.failure(IllegalStateException("Neural TTS synthesis timed out or returned empty audio"))
      }
      combinedAudio.write(chunkBytes)
    }

    val bytes = combinedAudio.toByteArray()
    if (bytes.size < 256) {
      return@withContext Result.failure(IllegalStateException("Synthesized MP3 payload too small"))
    }

    runCatching {
      val tmpFile = File(cacheDir, "$cacheKey.tmp")
      tmpFile.writeBytes(bytes)
      if (!tmpFile.renameTo(cachedFile)) {
        cachedFile.writeBytes(bytes)
        tmpFile.delete()
      }
      trimCacheIfNeeded()
      cachedFile
    }.fold(
      onSuccess = { Result.success(it) },
      onFailure = { Result.failure(it) },
    )
  }

  private suspend fun synthesizeSingleChunk(
    chunkText: String,
    voiceId: String,
    pitchStr: String,
    rateStr: String,
  ): ByteArray? = suspendCancellableCoroutine { cont ->
    val connectionId = UUID.randomUUID().toString().replace("-", "")
    val secMsGec = generateSecMsGec()
    val url = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1" +
      "?TrustedClientToken=$TRUSTED_CLIENT_TOKEN" +
      "&ConnectionId=$connectionId" +
      "&Sec-MS-GEC=$secMsGec" +
      "&Sec-MS-GEC-Version=$SEC_MS_GEC_VERSION"

    val request = Request.Builder()
      .url(url)
      .header("Pragma", "no-cache")
      .header("Cache-Control", "no-cache")
      .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
      .header(
        "User-Agent",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0",
      )
      .build()

    val audioBuffer = ByteArrayOutputStream()
    var finished = false

    fun finishWith(bytes: ByteArray?) {
      if (!finished) {
        finished = true
        if (cont.isActive) cont.resume(bytes)
      }
    }

    val ws = client.newWebSocket(
      request,
      object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
          val timestamp = currentJsDateString()
          val configMsg =
            "X-Timestamp:$timestamp\r\n" +
              "Content-Type:application/json; charset=utf-8\r\n" +
              "Path:speech.config\r\n\r\n" +
              """{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}"""
          webSocket.send(configMsg)

          val reqId = UUID.randomUUID().toString().replace("-", "")
          val escapedText = escapeXml(chunkText)
          val lang = voiceId.split("-").take(2).joinToString("-").ifBlank { "ar-SA" }
          val ssmlPayload =
            "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='$lang'>" +
              "<voice name='$voiceId'>" +
              "<prosody pitch='$pitchStr' rate='$rateStr'>$escapedText</prosody>" +
              "</voice></speak>"

          val ssmlMsg =
            "X-RequestId:$reqId\r\n" +
              "Content-Type:application/ssml+xml\r\n" +
              "X-Timestamp:${timestamp}Z\r\n" +
              "Path:ssml\r\n\r\n" +
              ssmlPayload
          webSocket.send(ssmlMsg)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
          if (text.contains("Path:turn.end")) {
            webSocket.close(1000, "Completed")
            finishWith(audioBuffer.toByteArray())
          }
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
          val raw = bytes.toByteArray()
          val markerIdx = indexOfBytes(raw, AUDIO_HEADER_MARKER)
          if (markerIdx >= 0) {
            val payloadStart = markerIdx + AUDIO_HEADER_MARKER.size
            if (payloadStart < raw.size) {
              audioBuffer.write(raw, payloadStart, raw.size - payloadStart)
            }
          }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
          finishWith(null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
          val bytes = audioBuffer.toByteArray()
          finishWith(if (bytes.isNotEmpty()) bytes else null)
        }
      },
    )

    cont.invokeOnCancellation {
      runCatching { ws.cancel() }
    }
  }

  private fun splitIntoChunks(text: String, maxChars: Int): List<String> {
    if (text.length <= maxChars) return listOf(text)
    val sentences = text.split(Regex("(?<=[.؟!؛:])\\s+"))
    val chunks = mutableListOf<String>()
    val current = StringBuilder()

    for (sentence in sentences) {
      if (sentence.length > maxChars) {
        if (current.isNotEmpty()) {
          chunks.add(current.toString().trim())
          current.clear()
        }
        sentence.chunked(maxChars).forEach { chunks.add(it.trim()) }
        continue
      }
      if (current.isNotEmpty() && current.length + sentence.length + 1 > maxChars) {
        chunks.add(current.toString().trim())
        current.clear()
      }
      if (current.isNotEmpty()) current.append(' ')
      current.append(sentence)
    }
    if (current.isNotEmpty()) {
      chunks.add(current.toString().trim())
    }
    return chunks.ifEmpty { listOf(text.take(maxChars)) }
  }

  private fun trimCacheIfNeeded() {
    val files = cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") } ?: return
    if (files.size > 40) {
      files.sortedBy { it.lastModified() }.take(files.size - 30).forEach { it.delete() }
    }
  }

  private fun generateSecMsGec(): String {
    val currentUnixSec = System.currentTimeMillis() / 1000L
    val winEpochSec = currentUnixSec + WIN_EPOCH_DIFF
    val roundedSec = winEpochSec - (winEpochSec % 300L)
    val ticks = roundedSec * 10_000_000L
    val input = "$ticks$TRUSTED_CLIENT_TOKEN"
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
    return digest.joinToString("") { "%02X".format(it) }
  }

  private fun currentJsDateString(): String {
    val fmt = SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date())
  }

  private fun escapeXml(input: String): String {
    return input
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&apos;")
  }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
    if (needle.isEmpty() || haystack.size < needle.size) return -1
    outer@ for (i in 0..(haystack.size - needle.size)) {
      for (j in needle.indices) {
        if (haystack[i + j] != needle[j]) continue@outer
      }
      return i
    }
    return -1
  }

  companion object {
    private const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
    private const val CHROMIUM_FULL_VERSION = "143.0.3650.75"
    private const val SEC_MS_GEC_VERSION = "1-$CHROMIUM_FULL_VERSION"
    private const val WIN_EPOCH_DIFF = 11644473600L
    private val AUDIO_HEADER_MARKER = "Path:audio\r\n".toByteArray(Charsets.UTF_8)
  }
}
