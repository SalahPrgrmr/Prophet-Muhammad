package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.SeerahSeedData
import com.example.service.IslamicCalendarAndPrayer
import com.example.service.PrayerCalcMethod
import com.example.ui.theme.LocalIslamicColors
import com.example.viewmodel.SettingsViewModel
import java.util.TimeZone
import kotlin.math.abs

@Composable
fun PrayerQiblaScreen(
  settingsViewModel: SettingsViewModel,
  onBack: () -> Unit,
  ibadatViewModel: com.example.viewmodel.IbadatViewModel? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
  val dashboardStats = ibadatViewModel?.dashboardStats?.collectAsStateWithLifecycle()?.value
  val extra = LocalIslamicColors.current

  val city = SeerahSeedData.presetCities.getOrElse(settings.selectedCityIndex) { SeerahSeedData.presetCities.first() }
  val method = PrayerCalcMethod.entries.getOrElse(settings.prayerMethodIndex) { PrayerCalcMethod.UMM_AL_QURA }

  var gpsLat by remember { mutableDoubleStateOf(city.latitude) }
  var gpsLng by remember { mutableDoubleStateOf(city.longitude) }
  var gpsTz by remember { mutableDoubleStateOf(city.timeZoneHours) }
  var gpsActive by remember { mutableStateOf(false) }
  var locationNotice by remember { mutableStateOf<String?>(null) }

  var showCityMenu by remember { mutableStateOf(false) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { grants ->
    val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      val loc = readLastKnownLocation(context)
      if (loc != null) {
        gpsLat = loc.first
        gpsLng = loc.second
        gpsTz = TimeZone.getDefault().rawOffset / 3600000.0
        gpsActive = true
        locationNotice = "تم تحديد إحداثياتك بنجاح"
      } else {
        locationNotice = "تعذر قراءة الموقع من النظام، يتم عرض مواقيت ${city.nameAr}."
      }
    } else {
      locationNotice = "تم رفض إذن الموقع، يمكنك اختيار مدينتك من القائمة."
    }
  }

  val activeLat = if (gpsActive) gpsLat else city.latitude
  val activeLng = if (gpsActive) gpsLng else city.longitude
  val activeTz = if (gpsActive) gpsTz else city.timeZoneHours

  val schedule = IslamicCalendarAndPrayer.calculatePrayerTimes(activeLat, activeLng, activeTz, method)
  val qiblaBearing = IslamicCalendarAndPrayer.calculateQiblaBearingDegrees(activeLat, activeLng)

  val azimuth by remember(context) {
    IslamicCalendarAndPrayer.observeCompassAzimuth(context)
  }.collectAsStateWithLifecycle(initialValue = null)

  val arrowRotation = if (azimuth != null) {
    qiblaBearing - (azimuth ?: 0f)
  } else {
    qiblaBearing
  }
  val isAligned = azimuth != null && abs(((arrowRotation + 540f) % 360f) - 180f) < 8f

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("prayer_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Column {
        Text("مواقيت الصلاة والقبلة", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(IslamicCalendarAndPrayer.getTodayHijriString(), style = MaterialTheme.typography.bodySmall)
      }
    }

    if (settings.adhanFallbackNotice.isNotBlank()) {
      Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = settings.adhanFallbackNotice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
          )
          androidx.compose.material3.TextButton(onClick = { settingsViewModel.clearAdhanFallbackNotice() }) {
            Text("حسناً")
          }
        }
      }
    }

    // Location & Method Controls
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(modifier = Modifier.weight(1f)) {
        OutlinedButton(
          onClick = { showCityMenu = true },
          modifier = Modifier.fillMaxWidth().testTag("prayer_city_picker"),
        ) {
          Text(if (gpsActive) "الموقع الحالي (GPS)" else "${city.nameAr}، ${city.countryAr}")
          Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = showCityMenu, onDismissRequest = { showCityMenu = false }) {
          SeerahSeedData.presetCities.forEachIndexed { idx, c ->
            DropdownMenuItem(
              text = { Text("${c.nameAr} — ${c.countryAr}") },
              onClick = {
                showCityMenu = false
                gpsActive = false
                locationNotice = null
                settingsViewModel.setPrayerLocationSettings(idx, false, settings.prayerMethodIndex)
              },
            )
          }
        }
      }

      OutlinedButton(
        onClick = {
          val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
          val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
          if (hasFine || hasCoarse) {
            val loc = readLastKnownLocation(context)
            if (loc != null) {
              gpsLat = loc.first
              gpsLng = loc.second
              gpsTz = TimeZone.getDefault().rawOffset / 3600000.0
              gpsActive = true
              locationNotice = "تم تحديث الموقع عبر GPS"
            } else {
              locationNotice = "لم يتم العثور على موقع مخزن، يرجى تفعيل الموقع أو اختيار مدينة."
            }
          } else {
            permissionLauncher.launch(
              arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
          }
        },
        modifier = Modifier.testTag("prayer_gps_button"),
      ) {
        Icon(Icons.Default.MyLocation, contentDescription = "تحديد موقعي")
      }
    }

    locationNotice?.let {
      Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }

    // Calculation Method Chips
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      PrayerCalcMethod.entries.forEachIndexed { idx, m ->
        FilterChip(
          selected = settings.prayerMethodIndex == idx,
          onClick = { settingsViewModel.setPrayerLocationSettings(settings.selectedCityIndex, gpsActive, idx) },
          label = { Text(m.labelAr.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) },
        )
      }
    }

    // Prayer Times Table + Quick Completion Checkmark
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "الصلاة القادمة: ${schedule.nextPrayer.nameAr} (${schedule.remainingText})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        schedule.prayers.forEach { entry ->
          val isNext = entry.key == schedule.nextPrayer.key
          val obligatory = com.example.data.repository.ObligatoryPrayer.entries.firstOrNull { it.key == entry.key }
          val isPrayed = when (obligatory) {
            com.example.data.repository.ObligatoryPrayer.FAJR -> dashboardStats?.today?.fajrPrayed == true
            com.example.data.repository.ObligatoryPrayer.DHUHR -> dashboardStats?.today?.dhuhrPrayed == true
            com.example.data.repository.ObligatoryPrayer.ASR -> dashboardStats?.today?.asrPrayed == true
            com.example.data.repository.ObligatoryPrayer.MAGHRIB -> dashboardStats?.today?.maghribPrayed == true
            com.example.data.repository.ObligatoryPrayer.ISHA -> dashboardStats?.today?.ishaPrayed == true
            null -> false
          }
          Surface(
            color = if (isNext) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (obligatory != null && ibadatViewModel != null) {
                  IconButton(
                    onClick = { ibadatViewModel.togglePrayer(obligatory) },
                    modifier = Modifier.size(30.dp),
                  ) {
                    Icon(
                      imageVector = if (isPrayed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                      contentDescription = "تسجيل صلاة ${entry.nameAr}",
                      tint = if (isPrayed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Text(
                  text = entry.nameAr,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                )
              }
              Text(
                text = entry.formattedTime,
                style = MaterialTheme.typography.titleMedium,
                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    // Qibla Compass Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("بوصلة القبلة الشريفة", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(
          text = "زاوية القبلة: ${qiblaBearing.toInt()}° من الشمال",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))

        val primaryColor = MaterialTheme.colorScheme.primary
        val goldColor = extra.goldAccent
        val outlineColor = MaterialTheme.colorScheme.outline

        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 10.dp.toPx()

            drawCircle(
              color = if (isAligned) primaryColor else outlineColor,
              radius = r,
              style = Stroke(width = if (isAligned) 4.dp.toPx() else 2.dp.toPx()),
            )
            drawCircle(
              color = primaryColor.copy(alpha = 0.08f),
              radius = r - 8.dp.toPx(),
            )

            rotate(degrees = arrowRotation, pivot = Offset(cx, cy)) {
              val needle = Path().apply {
                moveTo(cx, cy - r + 18.dp.toPx())
                lineTo(cx - 14.dp.toPx(), cy + 8.dp.toPx())
                lineTo(cx, cy - 2.dp.toPx())
                lineTo(cx + 14.dp.toPx(), cy + 8.dp.toPx())
                close()
              }
              drawPath(needle, color = if (isAligned) primaryColor else goldColor)
              drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Text(
          text = when {
            azimuth == null -> "مستشعر البوصلة غير متاح على هذا الجهاز — اتجه نحو ${qiblaBearing.toInt()}° من الشمال."
            isAligned -> "أنت الآن باتجاه القبلة مباشرة"
            else -> "أدر الهاتف أفقياً حتى يشير السهم للأعلى"
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
  val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
  val providers = listOf(
    LocationManager.GPS_PROVIDER,
    LocationManager.NETWORK_PROVIDER,
    LocationManager.PASSIVE_PROVIDER,
  )
  for (p in providers) {
    val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
    if (loc != null) return loc.latitude to loc.longitude
  }
  return null
}
