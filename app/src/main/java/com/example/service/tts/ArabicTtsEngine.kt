package com.example.service.tts

/**
 * Unified interface for all Arabic TTS engines in the 3-tier hybrid architecture.
 */
interface ArabicTtsEngine {
  fun speak(text: String, rate: Float = 0.8f)
  fun stop()
  fun isReady(): Boolean
}

enum class TtsEngineTier(
  val id: String,
  val labelAr: String,
  val shortLabelAr: String,
) {
  AUTO(
    id = "auto",
    labelAr = "تلقائي (Piper الكريمي أولاً ثم محرك عربي)",
    shortLabelAr = "تلقائي (Piper)",
  ),
  PIPER(
    id = "piper",
    labelAr = "Piper — صوت كريم العربي (أوفلاين)",
    shortLabelAr = "Piper (كريم)",
  ),
  SYSTEM(
    id = "system",
    labelAr = "محرك النظام العربي (SherpaTTS / NekoTTS)",
    shortLabelAr = "محرك النظام",
  ),
  GOOGLE(
    id = "google",
    labelAr = "محرك Google (للطوارئ فقط)",
    shortLabelAr = "Google (طوارئ)",
  );

  companion object {
    fun fromId(id: String): TtsEngineTier {
      return entries.firstOrNull { it.id == id } ?: AUTO
    }
  }
}

enum class PiperVoiceStyle(
  val id: String,
  val labelAr: String,
  val shortLabelAr: String,
  val speedScaleFactor: Float,
) {
  KAREEM_CALM(
    id = "kareem_calm",
    labelAr = "كريم — صوت رجولي فصيح هادئ (افتراضي)",
    shortLabelAr = "كريم (رجولي هادئ)",
    speedScaleFactor = 1.0f,
  ),
  KAREEM_MEASURED(
    id = "kareem_measured",
    labelAr = "كريم — نبرة وقورة متأنية للأدعية والسيرة",
    shortLabelAr = "كريم (وقور متأنٍ)",
    speedScaleFactor = 0.92f,
  );

  companion object {
    fun fromId(id: String): PiperVoiceStyle {
      return entries.firstOrNull { it.id == id } ?: KAREEM_CALM
    }
  }
}

interface ManagedArabicTtsEngine : ArabicTtsEngine {
  val tier: TtsEngineTier
  val engineNameAr: String
  val lastErrorMessage: String?

  fun setCallbacks(
    onStart: () -> Unit,
    onDone: () -> Unit,
    onError: (String) -> Unit,
  )

  fun release()
}
