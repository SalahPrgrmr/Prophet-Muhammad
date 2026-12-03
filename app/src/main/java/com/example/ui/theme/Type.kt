package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

private fun singleFontFamily(resId: Int) = FontFamily(
  Font(resId, FontWeight.Normal),
  Font(resId, FontWeight.Medium),
  Font(resId, FontWeight.SemiBold),
  Font(resId, FontWeight.Bold),
)

val AmiriFontFamily = singleFontFamily(R.font.amiri)
val NotoNaskhFontFamily = singleFontFamily(R.font.noto_naskh_arabic)
val ScheherazadeFontFamily = singleFontFamily(R.font.scheherazade_new)
val CairoFontFamily = singleFontFamily(R.font.cairo)
val TajawalFontFamily = singleFontFamily(R.font.tajawal)
val ReemKufiFontFamily = singleFontFamily(R.font.reem_kufi)
val ArefRuqaaFontFamily = singleFontFamily(R.font.aref_ruqaa)
val IbmPlexArabicFontFamily = singleFontFamily(R.font.ibm_plex_sans_arabic)
val LateefFontFamily = singleFontFamily(R.font.lateef)
val HarmattanFontFamily = singleFontFamily(R.font.harmattan)

enum class ArabicFontChoice(
  val labelAr: String,
  val styleDescAr: String,
  val fontFamily: FontFamily,
) {
  AMIRI("أميري", "خط النسخ الكلاسيكي الأصيل", AmiriFontFamily),
  NOTO_NASKH("نوتو نسخ", "واضح ومتوازن للقراءة الطويلة", NotoNaskhFontFamily),
  SCHEHERAZADE("شهرزاد الجديد", "خط مصاحف تقليدي مشكول", ScheherazadeFontFamily),
  CAIRO("القاهرة", "عصري هندسي متناسق", CairoFontFamily),
  TAJAWAL("تجوّل", "حديث مريح وخفيف على العين", TajawalFontFamily),
  REEM_KUFI("ريم كوفي", "خط كوفي زخرفي أنيق للعناوين", ReemKufiFontFamily),
  AREF_RUQAA("عارف رقعة", "خط الرقعة العربي الفخم", ArefRuqaaFontFamily),
  IBM_PLEX("آي بي إم عربي", "واضح للغاية ومناسب للشاشات", IbmPlexArabicFontFamily),
  LATEEF("لطيف", "نسخ سلس مناسب للنصوص الكبيرة", LateefFontFamily),
  HARMATTAN("هرمتان", "بسيط وواضح بدون تعقيد", HarmattanFontFamily),
}

val SupportedFontSizes = listOf(13, 14, 15, 16, 18, 20, 22, 24, 26, 28)

fun buildAppTypography(
  readingFontChoice: ArabicFontChoice,
  readingFontSizeSp: Int,
  lineHeightMultiplier: Float,
): Typography {
  val uiFont = when (readingFontChoice) {
    ArabicFontChoice.CAIRO, ArabicFontChoice.TAJAWAL, ArabicFontChoice.IBM_PLEX -> readingFontChoice.fontFamily
    else -> NotoNaskhFontFamily
  }
  val readingFont = readingFontChoice.fontFamily
  val baseSize = readingFontSizeSp.coerceIn(13, 28).toFloat()
  val bodyLineHeight = (baseSize * lineHeightMultiplier).sp

  return Typography(
    displayLarge = TextStyle(
      fontFamily = AmiriFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 36.sp,
      lineHeight = 48.sp,
    ),
    displayMedium = TextStyle(
      fontFamily = readingFont,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = readingFont,
      fontWeight = FontWeight.Bold,
      fontSize = 22.sp,
      lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp,
      lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = readingFont,
      fontWeight = FontWeight.Normal,
      fontSize = baseSize.sp,
      lineHeight = bodyLineHeight,
    ),
    bodyMedium = TextStyle(
      fontFamily = readingFont,
      fontWeight = FontWeight.Normal,
      fontSize = 15.sp,
      lineHeight = 24.sp,
    ),
    bodySmall = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Normal,
      fontSize = 13.sp,
      lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
  )
}

