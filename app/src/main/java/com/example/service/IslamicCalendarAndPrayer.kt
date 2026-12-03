package com.example.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class PrayerTimeEntry(
  val key: String,
  val nameAr: String,
  val minutesSinceMidnight: Int,
  val formattedTime: String,
)

data class DailyPrayerSchedule(
  val prayers: List<PrayerTimeEntry>,
  val nextPrayer: PrayerTimeEntry,
  val remainingText: String,
)

enum class PrayerCalcMethod(val labelAr: String, val fajrAngle: Double, val ishaAngle: Double, val ishaMinutesAfterMaghrib: Int?) {
  UMM_AL_QURA("أم القرى (مكة المكرمة)", 18.5, 0.0, 90),
  MWL("رابطة العالم الإسلامي", 18.0, 17.0, null),
  EGYPTIAN("الهيئة المصرية العامة للمساحة", 19.5, 17.5, null),
}

object IslamicCalendarAndPrayer {

  private val hijriMonths = listOf(
    "مُحَرَّم", "صَفَر", "رَبِيع الأَوَّل", "رَبِيع الثَّانِي",
    "جُمَادَى الأُولَى", "جُمَادَى الآخِرَة", "رَجَب", "شَعْبَان",
    "رَمَضَان", "شَوَّال", "ذُو القَعْدَة", "ذُو الحِجَّة",
  )

  fun getTodayHijriString(): String {
    return try {
      val hijri = IslamicCalendar()
      hijri.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
      val day = hijri.get(IcuCalendar.DAY_OF_MONTH)
      val monthIdx = hijri.get(IcuCalendar.MONTH).coerceIn(0, 11)
      val year = hijri.get(IcuCalendar.YEAR)
      "$day ${hijriMonths[monthIdx]} $year هـ"
    } catch (_: Exception) {
      "التقويم الهجري"
    }
  }

  fun getTodayGregorianString(): String {
    val sdf = SimpleDateFormat("EEEE، d MMMM yyyy م", Locale("ar"))
    return sdf.format(Date())
  }

  fun getTodayDateKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
  }

  // Kaaba coordinates: 21.4225° N, 39.8262° E
  fun calculateQiblaBearingDegrees(latitude: Double, longitude: Double): Float {
    val kaabaLat = Math.toRadians(21.4225)
    val kaabaLng = Math.toRadians(39.8262)
    val userLat = Math.toRadians(latitude)
    val userLng = Math.toRadians(longitude)

    val dLng = kaabaLng - userLng
    val y = sin(dLng)
    val x = cos(userLat) * tan(kaabaLat) - sin(userLat) * cos(dLng)
    val bearing = Math.toDegrees(atan2(y, x))
    return ((bearing + 360.0) % 360.0).toFloat()
  }

  fun observeCompassAzimuth(context: Context): Flow<Float?> = callbackFlow {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    if (sensorManager == null || (rotationSensor == null && (accelSensor == null || magSensor == null))) {
      trySend(null)
      close()
      return@callbackFlow
    }

    val gravity = FloatArray(3)
    val geomagnetic = FloatArray(3)
    var hasGravity = false
    var hasGeo = false
    val rotationMatrix = FloatArray(9)
    val orientation = FloatArray(3)
    var smoothed = 0f
    var initialized = false

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        var rawDeg: Float? = null
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
          SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
          SensorManager.getOrientation(rotationMatrix, orientation)
          rawDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
        } else {
          if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, 3)
            hasGravity = true
          } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
            hasGeo = true
          }
          if (hasGravity && hasGeo && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
            SensorManager.getOrientation(rotationMatrix, orientation)
            rawDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
          }
        }
        if (rawDeg != null) {
          if (!initialized) {
            smoothed = rawDeg
            initialized = true
          } else {
            val delta = ((rawDeg - smoothed + 540f) % 360f) - 180f
            smoothed = (smoothed + 0.18f * delta + 360f) % 360f
          }
          trySend(smoothed)
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    if (rotationSensor != null) {
      sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
    } else {
      sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
      sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
    }

    awaitClose {
      sensorManager.unregisterListener(listener)
    }
  }

  fun calculatePrayerTimes(
    latitude: Double,
    longitude: Double,
    timeZoneHours: Double,
    method: PrayerCalcMethod,
    calendar: Calendar = Calendar.getInstance(),
  ): DailyPrayerSchedule {
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH) + 1
    val day = calendar.get(Calendar.DAY_OF_MONTH)

    val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
    val d = jd - 2451545.0

    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
    val e = 23.439 - 0.00000036 * d
    val ra = Math.toDegrees(atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l)))) / 15.0
    val eqt = q / 15.0 - fixHour(ra)
    val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))

    val dhuhrHours = fixHour(12.0 + timeZoneHours - longitude / 15.0 - eqt)
    val sunriseHours = dhuhrHours - sunAngleTime(0.833, latitude, decl)
    val sunsetHours = dhuhrHours + sunAngleTime(0.833, latitude, decl)
    val fajrHours = dhuhrHours - sunAngleTime(method.fajrAngle, latitude, decl)
    val asrHours = dhuhrHours + asrTime(1.0, latitude, decl)
    val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
      sunsetHours + method.ishaMinutesAfterMaghrib / 60.0
    } else {
      dhuhrHours + sunAngleTime(method.ishaAngle, latitude, decl)
    }

    val entries = listOf(
      toEntry("fajr", "الفجر", fajrHours),
      toEntry("sunrise", "الشروق", sunriseHours),
      toEntry("dhuhr", "الظهر", dhuhrHours),
      toEntry("asr", "العصر", asrHours),
      toEntry("maghrib", "المغرب", sunsetHours),
      toEntry("isha", "العشاء", ishaHours),
    )

    val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val next = entries.firstOrNull { it.minutesSinceMidnight > nowMinutes } ?: entries.first()
    val diffMinutes = if (next.minutesSinceMidnight > nowMinutes) {
      next.minutesSinceMidnight - nowMinutes
    } else {
      (24 * 60 - nowMinutes) + next.minutesSinceMidnight
    }
    val hrs = diffMinutes / 60
    val mins = diffMinutes % 60
    val remainingText = if (hrs > 0) "متبقي $hrs ساعة و $mins دقيقة" else "متبقي $mins دقيقة"

    return DailyPrayerSchedule(entries, next, remainingText)
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunAngleTime(angleDeg: Double, latDeg: Double, declDeg: Double): Double {
    val lat = Math.toRadians(latDeg)
    val decl = Math.toRadians(declDeg)
    val num = -sin(Math.toRadians(angleDeg)) - sin(lat) * sin(decl)
    val den = cos(lat) * cos(decl)
    val cosVal = (num / den).coerceIn(-1.0, 1.0)
    return Math.toDegrees(acos(cosVal)) / 15.0
  }

  private fun asrTime(factor: Double, latDeg: Double, declDeg: Double): Double {
    val angle = -Math.toDegrees(atan2(1.0, factor + tan(Math.toRadians(kotlin.math.abs(latDeg - declDeg)))))
    return sunAngleTime(angle, latDeg, declDeg)
  }

  private fun fixAngle(a: Double): Double {
    var res = a % 360.0
    if (res < 0) res += 360.0
    return res
  }

  private fun fixHour(h: Double): Double {
    var res = h % 24.0
    if (res < 0) res += 24.0
    return res
  }

  private fun toEntry(key: String, nameAr: String, hours: Double): PrayerTimeEntry {
    val totalMin = ((hours * 60.0).toInt() % (24 * 60) + 24 * 60) % (24 * 60)
    val h24 = totalMin / 60
    val m = totalMin % 60
    val period = if (h24 < 12) "ص" else "م"
    val h12 = when {
      h24 == 0 -> 12
      h24 > 12 -> h24 - 12
      else -> h24
    }
    val formatted = String.format(Locale.US, "%d:%02d %s", h12, m, period)
    return PrayerTimeEntry(key, nameAr, totalMin, formatted)
  }
}
