package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val labelAr: String) {
  LIGHT("أزرق سماوي فاتح"),
  WARM_GRAY("رمادي دافئ"),
  DARK("مظلم ليلي"),
  SYSTEM("تلقائي حسب النظام"),
}

// Sky Blue Heritage Light Mode (#F7FBFF / #FFFFFF / #0284C7)
val LightBg = Color(0xFFF7FBFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAF4FC)
val LightTextPrimary = Color(0xFF0F1E2E)
val LightTextSecondary = Color(0xFF42586E)
val LightAccent = Color(0xFF0284C7)
val LightGold = Color(0xFFC59B27)
val LightOutline = Color(0xFFC5DCF0)

// Warm Gray & Sky Slate Mode (Comfortable Lighter Dark Theme)
val GrayBg = Color(0xFF1F252C)
val GraySurface = Color(0xFF283039)
val GraySurfaceVariant = Color(0xFF333D48)
val GrayTextPrimary = Color(0xFFEEF3F8)
val GrayTextSecondary = Color(0xFFB6C5D4)
val GrayAccent = Color(0xFF56CCF2)
val GrayGold = Color(0xFFE2B94B)
val GrayOutline = Color(0xFF3E4A58)

// Night Dark Mode with Luminous Sky Blue
val DarkBg = Color(0xFF0B1118)
val DarkSurface = Color(0xFF131D29)
val DarkSurfaceVariant = Color(0xFF1C2B3B)
val DarkTextPrimary = Color(0xFFF0F6FC)
val DarkTextSecondary = Color(0xFFAEC2D6)
val DarkAccent = Color(0xFF56CCF2)
val DarkGold = Color(0xFFE2B94B)
val DarkOutline = Color(0xFF2A3E52)

@Immutable
data class IslamicExtraColors(
  val goldAccent: Color,
  val cardBorder: Color,
  val ayahHighlight: Color,
  val warmSurface: Color,
  val skyGlow: Color,
  val isDark: Boolean,
)

val LocalIslamicColors = staticCompositionLocalOf {
  IslamicExtraColors(
    goldAccent = GrayGold,
    cardBorder = GrayOutline,
    ayahHighlight = GrayAccent.copy(alpha = 0.20f),
    warmSurface = GraySurfaceVariant,
    skyGlow = Color(0xFF56CCF2),
    isDark = true,
  )
}

val HeritageLightColorScheme =
  lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4EEFF),
    onPrimaryContainer = Color(0xFF063554),
    secondary = LightGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFAF0D1),
    onSecondaryContainer = Color(0xFF3D2E05),
    tertiary = Color(0xFF0E7490),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFDAE9F6),
  )

val WarmGrayColorScheme =
  darkColorScheme(
    primary = GrayAccent,
    onPrimary = Color(0xFF062536),
    primaryContainer = Color(0xFF174563),
    onPrimaryContainer = Color(0xFFC8EFFF),
    secondary = GrayGold,
    onSecondary = Color(0xFF2A2002),
    secondaryContainer = Color(0xFF473A14),
    onSecondaryContainer = Color(0xFFF9E8B2),
    tertiary = Color(0xFF7DD3FC),
    onTertiary = Color(0xFF072B3F),
    background = GrayBg,
    onBackground = GrayTextPrimary,
    surface = GraySurface,
    onSurface = GrayTextPrimary,
    surfaceVariant = GraySurfaceVariant,
    onSurfaceVariant = GrayTextSecondary,
    outline = GrayOutline,
    outlineVariant = Color(0xFF313B47),
  )

val NightDarkColorScheme =
  darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF042233),
    primaryContainer = Color(0xFF0E3D59),
    onPrimaryContainer = Color(0xFFC2EEFF),
    secondary = DarkGold,
    onSecondary = Color(0xFF2A2002),
    secondaryContainer = Color(0xFF43350C),
    onSecondaryContainer = Color(0xFFF8E5A8),
    tertiary = Color(0xFF7DD3FC),
    onTertiary = Color(0xFF062638),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF223344),
  )

