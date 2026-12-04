package com.example.service.tts

import android.content.Context
import android.content.Intent
import android.provider.Settings

data class TtsSelectionOutcome(
  val engine: ManagedArabicTtsEngine?,
  val effectiveTier: TtsEngineTier,
  val isEmergencyGoogle: Boolean,
  val noArabicEngineFound: Boolean,
  val warningMessageAr: String?,
  val errorMessageAr: String?,
  val shouldAttemptPiperInitFirst: Boolean = false,
)

/**
 * Selects the best Arabic TTS engine following strict 3-tier priority:
 * 1. PiperTtsEngine (local offline ar_JO-kareem-medium in assets/piper-ar-kareem/)
 * 2. SystemArabicTtsEngine (SherpaTTS / NekoTTS / non-Google system Arabic engine)
 * 3. GoogleTtsEngine (emergency only, always accompanied by user warning)
 */
class TtsEngineSelector(
  private val context: Context,
  val piperEngine: PiperTtsEngine,
  val systemEngine: SystemArabicTtsEngine,
  val googleEngine: GoogleTtsEngine,
) {

  fun installedEnginePackages(): List<String> {
    return SystemArabicTtsEngine.queryAllTtsServicePackages(context)
  }

  fun selectEngine(preferredTier: TtsEngineTier): TtsSelectionOutcome {
    val hasPiperAssets = piperEngine.hasModelAssets()

    return when (preferredTier) {
      TtsEngineTier.PIPER -> {
        when {
          piperEngine.isReady() -> TtsSelectionOutcome(
            engine = piperEngine,
            effectiveTier = TtsEngineTier.PIPER,
            isEmergencyGoogle = false,
            noArabicEngineFound = false,
            warningMessageAr = null,
            errorMessageAr = null,
          )
          hasPiperAssets && piperEngine.lastErrorMessage == null -> TtsSelectionOutcome(
            engine = piperEngine,
            effectiveTier = TtsEngineTier.PIPER,
            isEmergencyGoogle = false,
            noArabicEngineFound = false,
            warningMessageAr = null,
            errorMessageAr = null,
            shouldAttemptPiperInitFirst = true,
          )
          else -> TtsSelectionOutcome(
            engine = null,
            effectiveTier = TtsEngineTier.PIPER,
            isEmergencyGoogle = false,
            noArabicEngineFound = !systemEngine.isReady() && !googleEngine.isReady(),
            warningMessageAr = null,
            errorMessageAr = piperEngine.lastErrorMessage
              ?: "تعذر تحميل نموذج Piper العربي (كريم). يمكنك إعادة المحاولة أو التبديل إلى محرك النظام.",
          )
        }
      }

      TtsEngineTier.SYSTEM -> {
        if (systemEngine.isReady()) {
          TtsSelectionOutcome(
            engine = systemEngine,
            effectiveTier = TtsEngineTier.SYSTEM,
            isEmergencyGoogle = false,
            noArabicEngineFound = false,
            warningMessageAr = null,
            errorMessageAr = null,
          )
        } else {
          TtsSelectionOutcome(
            engine = null,
            effectiveTier = TtsEngineTier.SYSTEM,
            isEmergencyGoogle = false,
            noArabicEngineFound = !piperEngine.isReady() && !googleEngine.isReady(),
            warningMessageAr = null,
            errorMessageAr = "لا يوجد محرك عربي مستقل (SherpaTTS أو NekoTTS) على الجهاز. يُرجى التبديل إلى Piper أو تثبيت محرك عربي من إعدادات النطق.",
          )
        }
      }

      TtsEngineTier.GOOGLE -> {
        if (googleEngine.isReady()) {
          TtsSelectionOutcome(
            engine = googleEngine,
            effectiveTier = TtsEngineTier.GOOGLE,
            isEmergencyGoogle = true,
            noArabicEngineFound = false,
            warningMessageAr = "تنبيه: تم اختيار محرك Google للطوارئ؛ قد يقرأ العربية بلكنة آلية. يُنصح باستخدام محرك Piper الكريمي.",
            errorMessageAr = null,
          )
        } else {
          TtsSelectionOutcome(
            engine = null,
            effectiveTier = TtsEngineTier.GOOGLE,
            isEmergencyGoogle = false,
            noArabicEngineFound = true,
            warningMessageAr = null,
            errorMessageAr = "محرك Google غير مهيأ للغة العربية في إعدادات الجهاز.",
          )
        }
      }

      TtsEngineTier.AUTO -> {
        when {
          piperEngine.isReady() -> TtsSelectionOutcome(
            engine = piperEngine,
            effectiveTier = TtsEngineTier.PIPER,
            isEmergencyGoogle = false,
            noArabicEngineFound = false,
            warningMessageAr = null,
            errorMessageAr = null,
          )
          hasPiperAssets && piperEngine.lastErrorMessage == null -> TtsSelectionOutcome(
            engine = piperEngine,
            effectiveTier = TtsEngineTier.PIPER,
            isEmergencyGoogle = false,
            noArabicEngineFound = false,
            warningMessageAr = null,
            errorMessageAr = null,
            shouldAttemptPiperInitFirst = true,
          )
          systemEngine.isReady() -> TtsSelectionOutcome(
            engine = systemEngine,
            effectiveTier = TtsEngineTier.SYSTEM,
            isEmergencyGoogle = false,
            noArabicEngineFound = false,
            warningMessageAr = if (piperEngine.lastErrorMessage != null) {
              "تعذر استخدام Piper حالياً؛ تم التبديل تلقائياً إلى ${systemEngine.engineNameAr}."
            } else {
              null
            },
            errorMessageAr = null,
          )
          googleEngine.isReady() -> TtsSelectionOutcome(
            engine = googleEngine,
            effectiveTier = TtsEngineTier.GOOGLE,
            isEmergencyGoogle = true,
            noArabicEngineFound = false,
            warningMessageAr = "تحذير: يعمل محرك Google كخيار طوارئ أخير لأن نموذج Piper ومحرك النظام العربي غير متاحين؛ قد تكون اللكنة غير فصيحة.",
            errorMessageAr = null,
          )
          else -> TtsSelectionOutcome(
            engine = null,
            effectiveTier = TtsEngineTier.AUTO,
            isEmergencyGoogle = false,
            noArabicEngineFound = true,
            warningMessageAr = null,
            errorMessageAr = "لم يتم العثور على أي محرك نطق عربي جاهز. سيتم فتح إعدادات النطق في الجهاز لتفعيل اللغة العربية.",
          )
        }
      }
    }
  }

  fun openSystemTtsSettings(): Boolean {
    val ttsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching { context.startActivity(ttsIntent) }.isSuccess
    if (launched) return true

    val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(fallbackIntent) }.isSuccess
  }
}
