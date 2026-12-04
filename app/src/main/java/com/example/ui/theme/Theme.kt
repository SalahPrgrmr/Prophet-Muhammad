package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import java.util.Calendar

@Composable
fun ProphetMuhammadTheme(
  themeMode: AppThemeMode = AppThemeMode.WARM_GRAY,
  fontChoice: ArabicFontChoice = ArabicFontChoice.AMIRI,
  fontSizeSp: Int = 18,
  lineHeightMultiplier: Float = 1.65f,
  blueLightFilterEnabled: Boolean = false,
  blueLightFilterIntensity: Float = 0.35f,
  blueLightAutoSchedule: Boolean = false,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val resolvedMode = when (themeMode) {
    AppThemeMode.SYSTEM -> if (systemDark) AppThemeMode.DARK else AppThemeMode.LIGHT
    else -> themeMode
  }

  val colorScheme = when (resolvedMode) {
    AppThemeMode.LIGHT -> HeritageLightColorScheme
    AppThemeMode.WARM_GRAY -> WarmGrayColorScheme
    AppThemeMode.DARK -> NightDarkColorScheme
    AppThemeMode.SYSTEM -> HeritageLightColorScheme
  }

  val extraColors = when (resolvedMode) {
    AppThemeMode.LIGHT -> IslamicExtraColors(
      goldAccent = LightGold,
      cardBorder = LightOutline,
      ayahHighlight = LightAccent.copy(alpha = 0.16f),
      warmSurface = LightSurfaceVariant,
      skyGlow = Color(0xFF38BDF8),
      isDark = false,
    )
    AppThemeMode.WARM_GRAY -> IslamicExtraColors(
      goldAccent = GrayGold,
      cardBorder = GrayOutline,
      ayahHighlight = GrayAccent.copy(alpha = 0.20f),
      warmSurface = GraySurfaceVariant,
      skyGlow = Color(0xFF56CCF2),
      isDark = true,
    )
    AppThemeMode.DARK -> IslamicExtraColors(
      goldAccent = DarkGold,
      cardBorder = DarkOutline,
      ayahHighlight = DarkAccent.copy(alpha = 0.18f),
      warmSurface = DarkSurfaceVariant,
      skyGlow = Color(0xFF38BDF8),
      isDark = true,
    )
    AppThemeMode.SYSTEM -> IslamicExtraColors(
      goldAccent = LightGold,
      cardBorder = LightOutline,
      ayahHighlight = LightAccent.copy(alpha = 0.16f),
      warmSurface = LightSurfaceVariant,
      skyGlow = Color(0xFF38BDF8),
      isDark = false,
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
          !extraColors.isDark
      }
    }
  }

  val typography = buildAppTypography(
    readingFontChoice = fontChoice,
    readingFontSizeSp = fontSizeSp,
    lineHeightMultiplier = lineHeightMultiplier,
  )

  val isNightScheduleActive = if (blueLightAutoSchedule) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    hour >= 18 || hour < 6
  } else {
    false
  }
  val effectiveFilterActive = blueLightFilterEnabled || isNightScheduleActive

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalIslamicColors provides extraColors,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (effectiveFilterActive && blueLightFilterIntensity > 0f) {
          val clampedAlpha = (blueLightFilterIntensity.coerceIn(0f, 1f)) * 0.42f
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color(0xFFFF8C00).copy(alpha = clampedAlpha))
          )
        }
      }
    }
  }
}
