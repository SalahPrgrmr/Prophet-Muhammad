package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DailyProgress
import com.example.data.repository.IbadatProgressRepository
import com.example.data.repository.ObligatoryPrayer
import com.example.service.IslamicCalendarAndPrayer
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.viewmodel.IbadatViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun IbadatDashboardScreen(
  ibadatViewModel: IbadatViewModel,
  onOpenAdhkar: () -> Unit,
  onOpenPrayerTimes: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val stats by ibadatViewModel.dashboardStats.collectAsStateWithLifecycle()
  val extra = LocalIslamicColors.current
  val today = stats.today

  val todayScoreFraction = computeDailyScoreFraction(today)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("ibadat_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
        }
        Column {
          Text(
            text = "متابعة العبادات والتقدم",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "${IslamicCalendarAndPrayer.getTodayHijriString()} • ${IslamicCalendarAndPrayer.getTodayGregorianString()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Streak + Today Donut Score Card
    item {
      ArabesqueCardFrame(
        modifier = Modifier.fillMaxWidth().testTag("ibadat_streak_card"),
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = extra.goldAccent,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = "سلسلة الأيام المتتالية",
                tint = extra.goldAccent,
                modifier = Modifier.size(24.dp),
              )
              Text(
                text = "سلسلة المواظبة: ${stats.streakDays} أيام",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = when {
                stats.streakDays >= 7 -> "ما شاء الله! استمرار رائع في المحافظة على العبادات."
                stats.streakDays >= 1 -> "بداية مباركة! أحب الأعمال إلى الله أدومها وإن قلّ."
                else -> "ابدأ اليوم بتسجيل صلواتك وأذكارك لتبدأ سلسلة المواظبة."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "صلوات اليوم: ${stats.todayPrayersCompleted} / 5 • الأذكار: ${today.adhkarCompletedCount}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          Spacer(Modifier.width(12.dp))

          // Custom Canvas Donut Chart
          val primaryColor = MaterialTheme.colorScheme.primary
          val trackColor = MaterialTheme.colorScheme.surfaceVariant
          val goldColor = extra.goldAccent
          Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val strokeWidth = 10.dp.toPx()
              val diameter = size.minDimension - strokeWidth
              val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
              drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
              drawArc(
                color = if (todayScoreFraction >= 0.99f) goldColor else primaryColor,
                startAngle = -90f,
                sweepAngle = 360f * todayScoreFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "${(todayScoreFraction * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "اليوم",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 5 Obligatory Prayers Manual Toggle Checklist
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("ibadat_prayers_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.Mosque, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("الصلوات الخمس اليومية", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text("${stats.todayPrayersCompleted} / 5", style = MaterialTheme.typography.labelLarge, color = extra.goldAccent)
          }

          LinearProgressIndicator(
            progress = { stats.todayPrayersCompleted / 5f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          )

          ObligatoryPrayer.entries.forEach { prayer ->
            val checked = when (prayer) {
              ObligatoryPrayer.FAJR -> today.fajrPrayed
              ObligatoryPrayer.DHUHR -> today.dhuhrPrayed
              ObligatoryPrayer.ASR -> today.asrPrayed
              ObligatoryPrayer.MAGHRIB -> today.maghribPrayed
              ObligatoryPrayer.ISHA -> today.ishaPrayed
            }
            Surface(
              color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { ibadatViewModel.togglePrayer(prayer) }
                .testTag("ibadat_prayer_${prayer.key}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Icon(
                    imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = prayer.labelAr,
                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "صلاة ${prayer.labelAr}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                  )
                }
                Text(
                  text = if (checked) "تمت بحمد الله" else "تسجيل الأداء",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Today's Activity Counters Grid
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatMiniTile(
          label = "الأذكار اليوم",
          value = "${today.adhkarCompletedCount}",
          modifier = Modifier.weight(1f),
        )
        StatMiniTile(
          label = "الأدعية المقروءة",
          value = "${today.duasReadCount}",
          modifier = Modifier.weight(1f),
        )
        StatMiniTile(
          label = "الأحاديث اليوم",
          value = "${today.hadithsReadCount}",
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Weekly 7-Day Progress Bar Chart (Compose Canvas)
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("ibadat_weekly_chart_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "التقرير الأسبوعي (آخر ٧ أيام)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "لقد صليت ${stats.weeklyPrayersCompleted} صلاة هذا الأسبوع من أصل ٣٥ صلاة مفروضة.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )

          val days = stats.last7Days
          if (days.isNotEmpty()) {
            val barPrimary = MaterialTheme.colorScheme.primary
            val barBg = MaterialTheme.colorScheme.surfaceVariant
            val gold = extra.goldAccent
            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(top = 8.dp),
            ) {
              val n = days.size
              val slotW = size.width / n
              val barW = (slotW * 0.48f).coerceAtMost(28.dp.toPx())
              days.forEachIndexed { i, day ->
                val score = computeDailyScoreFraction(day)
                val x = i * slotW + (slotW - barW) / 2f
                drawRoundRect(
                  color = barBg,
                  topLeft = Offset(x, 0f),
                  size = Size(barW, size.height),
                  cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                val fillH = (size.height * score).coerceAtLeast(if (score > 0f) 6.dp.toPx() else 0f)
                if (fillH > 0f) {
                  drawRoundRect(
                    color = if (score >= 0.99f) gold else barPrimary,
                    topLeft = Offset(x, size.height - fillH),
                    size = Size(barW, fillH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                  )
                }
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
              days.forEach { day ->
                Text(
                  text = shortDayNameAr(day.dateKey),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("الأذكار: ${stats.weeklyAdhkarTotal}", style = MaterialTheme.typography.bodySmall)
            Text("الأدعية: ${stats.weeklyDuasTotal}", style = MaterialTheme.typography.bodySmall)
            Text("الأحاديث: ${stats.weeklyHadithsTotal}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }

    // Monthly Summary Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "التقرير الشهري (آخر ٣٠ يوماً)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "• الصلوات المسجلة: ${stats.monthlyPrayersCompleted} من أصل ١٥٠ صلاة مفروضة",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "• إجمالي الأذكار المنجزة: ${stats.monthlyAdhkarTotal} ذكراً",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "• الأدعية والأحاديث المتلوة: ${stats.monthlyDuasTotal} دعاءً • ${stats.monthlyHadithsTotal} حديثاً",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    // Quick Navigation Actions
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onOpenAdhkar,
          modifier = Modifier.weight(1f).testTag("ibadat_open_adhkar_btn"),
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("الأذكار اليومية")
        }
        OutlinedButton(
          onClick = onOpenPrayerTimes,
          modifier = Modifier.weight(1f).testTag("ibadat_open_prayer_btn"),
        ) {
          Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("مواقيت الصلاة")
        }
      }
    }
  }
}

@Composable
private fun StatMiniTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private fun computeDailyScoreFraction(p: DailyProgress): Float {
  val prayersScore = (IbadatProgressRepository.countPrayers(p) / 5f) * 0.65f
  val adhkarScore = (p.adhkarCompletedCount.coerceAtMost(5) / 5f) * 0.20f
  val studyScore = ((p.duasReadCount + p.hadithsReadCount).coerceAtMost(3) / 3f) * 0.15f
  return (prayersScore + adhkarScore + studyScore).coerceIn(0f, 1f)
}

private fun shortDayNameAr(dateKey: String): String {
  return try {
    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = inFmt.parse(dateKey) ?: return dateKey.takeLast(2)
    SimpleDateFormat("EEE", Locale("ar")).format(d)
  } catch (_: Exception) {
    dateKey.takeLast(2)
  }
}
