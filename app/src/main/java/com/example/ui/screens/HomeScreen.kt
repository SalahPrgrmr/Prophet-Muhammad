package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.DailyWirdEntity
import com.example.data.seed.SeerahSeedData
import com.example.service.IslamicCalendarAndPrayer
import com.example.service.PrayerCalcMethod
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.components.IslamicIconBadge
import com.example.ui.components.IslamicIconKind
import com.example.ui.components.IslamicSectionDivider
import com.example.ui.components.ShareCardGenerator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.ui.theme.ScheherazadeFontFamily
import com.example.viewmodel.HomeAndSearchViewModel

@Composable
fun HomeScreen(
  viewModel: HomeAndSearchViewModel,
  ibadatViewModel: com.example.viewmodel.IbadatViewModel,
  onOpenSearch: () -> Unit,
  onOpenDua: (String) -> Unit,
  onOpenDuasList: () -> Unit,
  onOpenAdhkar: () -> Unit,
  onOpenIbadatDashboard: () -> Unit,
  onOpenQuran: () -> Unit,
  onOpenHadith: () -> Unit,
  onOpenSeerah: () -> Unit,
  onOpenPrayerQibla: () -> Unit,
  onOpenBookmarks: () -> Unit,
  onOpenCompanion: (Int) -> Unit,
  onOpenMisbaha: () -> Unit,
  onOpenLegalGuide: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val dailyWird by viewModel.dailyWird.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val ibadatStats by ibadatViewModel.dashboardStats.collectAsStateWithLifecycle()
  val extra = LocalIslamicColors.current
  val context = LocalContext.current

  val hijriDate = IslamicCalendarAndPrayer.getTodayHijriString()
  val gregorianDate = IslamicCalendarAndPrayer.getTodayGregorianString()
  val city = SeerahSeedData.presetCities.getOrElse(settings.selectedCityIndex) { SeerahSeedData.presetCities.first() }
  val method = PrayerCalcMethod.entries.getOrElse(settings.prayerMethodIndex) { PrayerCalcMethod.UMM_AL_QURA }
  val prayerSchedule = IslamicCalendarAndPrayer.calculatePrayerTimes(
    latitude = city.latitude,
    longitude = city.longitude,
    timeZoneHours = city.timeZoneHours,
    method = method,
  )

  val wird = dailyWird ?: DailyWirdEntity(dateKey = IslamicCalendarAndPrayer.getTodayDateKey())
  val completedSteps = listOf(
    wird.ayahDone,
    wird.hadithDone,
    wird.duaDone,
    wird.morningAdhkarDone,
    wird.eveningAdhkarDone,
    wird.pageReadDone,
  ).count { it }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Hero Banner with Hijri Calendar & Quick Top Actions
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(195.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_home_hero_banner_1796312006536),
          contentDescription = "خلفية ترحيبية إسلامية",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                )
              )
            )
            .padding(18.dp),
        ) {
          Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "محمد ﷺ",
                  style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = Color(0xFFFCE7A2),
                )
                Text(
                  text = hijriDate,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
                Text(
                  text = gregorianDate,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
              IconButton(onClick = onOpenBookmarks, modifier = Modifier.testTag("home_bookmarks_button")) {
                Icon(Icons.Default.Bookmark, contentDescription = "المفضلة والملاحظات", tint = Color.White)
              }
            }

            // Unified Search Trigger Bar
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .testTag("home_unified_search_bar")
                .clickable(onClick = onOpenSearch),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Default.Search, contentDescription = "بحث موحد", tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(
                  text = "ابحث في الأدعية، القرآن، الحديث، السيرة...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Next Prayer Card
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("home_prayer_card")
          .clickable(onClick = onOpenPrayerQibla),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IslamicIconBadge(kind = IslamicIconKind.MOSQUE, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = "الصلاة القادمة: ${prayerSchedule.nextPrayer.nameAr} (${prayerSchedule.nextPrayer.formattedTime})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "${city.nameAr} • ${prayerSchedule.remainingText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
          }
          Icon(
            Icons.Default.Explore,
            contentDescription = "القبلة والمواقيت",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Quick Modules Shortcuts
    item {
      val shortcuts = listOf(
        Triple("الأذكار اليومية", IslamicIconKind.MISBAHA, onOpenAdhkar),
        Triple("تقرير العبادات", IslamicIconKind.MOSQUE, onOpenIbadatDashboard),
        Triple("أدعية المواقف", IslamicIconKind.MISBAHA, onOpenDuasList),
        Triple("القرآن الكريم", IslamicIconKind.MUSHAF, onOpenQuran),
        Triple("الحديث والرواة", IslamicIconKind.STAR, onOpenHadith),
        Triple("السيرة الشاملة", IslamicIconKind.CRESCENT, onOpenSeerah),
        Triple("المسبحة النورانية", IslamicIconKind.MISBAHA, onOpenMisbaha),
      )
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(shortcuts) { (label, iconKind, action) ->
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = action),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              IslamicIconBadge(kind = iconKind, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.height(6.dp))
              Text(label, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // Daily Adhkar & Ibadat Progress Dashboard Row
    item {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HomeFeatureTile(
            title = "الأذكار اليومية",
            subtitle = "أُنجز اليوم: ${ibadatStats.today.adhkarCompletedCount} ذكراً",
            icon = Icons.Default.Mosque,
            iconKind = IslamicIconKind.STAR,
            onClick = onOpenAdhkar,
            modifier = Modifier.weight(1f).testTag("home_adhkar_tile"),
          )
          HomeFeatureTile(
            title = "تقرير العبادات",
            subtitle = "الصلوات: ${ibadatStats.todayPrayersCompleted}/5 • سلسلة ${ibadatStats.streakDays}ي",
            icon = Icons.Default.Mosque,
            onClick = onOpenIbadatDashboard,
            modifier = Modifier.weight(1f).testTag("home_ibadat_tile"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HomeFeatureTile(
            title = "المسبحة النورانية",
            subtitle = "الرصيد: ${settings.misbahaTotalCount} تسبيحة",
            icon = Icons.Default.Mosque,
            iconKind = IslamicIconKind.MISBAHA,
            onClick = onOpenMisbaha,
            modifier = Modifier.weight(1f).testTag("home_misbaha_tile"),
          )
          HomeFeatureTile(
            title = "الإرشادات والحقوق",
            subtitle = "الدليل والشروط والخصوصية",
            icon = Icons.Default.PrivacyTip,
            onClick = { onOpenLegalGuide(0) },
            modifier = Modifier.weight(1f).testTag("home_legal_tile"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HomeFeatureTile(
            title = "ركن النشء والقصص",
            subtitle = "قصص نبوية وأدعية مبسطة",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            onClick = { onOpenCompanion(0) },
            modifier = Modifier.weight(1f).testTag("home_kids_tile"),
          )
          HomeFeatureTile(
            title = "دليل الحج والعمرة",
            subtitle = "خطوات المناسك والأدعية",
            icon = Icons.Default.Mosque,
            onClick = { onOpenCompanion(1) },
            modifier = Modifier.weight(1f).testTag("home_manasik_tile"),
          )
        }
      }
    }

    // Daily Wird Checklist
    item {
      Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("الورد اليومي للمسلم", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("$completedSteps / 6", style = MaterialTheme.typography.labelLarge, color = extra.goldAccent)
              IconButton(onClick = {
                ShareCardGenerator.shareRichCard(
                  context = context,
                  title = "الورد اليومي للمسلم ($completedSteps / 6)",
                  body = "تلاوة آية اليوم • حديث نبوي شريف • دعاء اليوم • أذكار الصباح والمساء • ورد القرآن",
                  tafsirOrExplanation = "داوم على وردك اليومي؛ فإن أحب الأعمال إلى الله أدومها وإن قلّ.",
                  reference = "تطبيق محمد ﷺ • $hijriDate",
                )
              }) {
                Icon(Icons.Default.Share, contentDescription = "مشاركة الورد اليومي", tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
          Spacer(Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { completedSteps / 6f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          )
          Spacer(Modifier.height(10.dp))
          val itemsList = listOf(
            Triple("ayah", "تلاوة آية اليوم والتأمل فيها", wird.ayahDone),
            Triple("hadith", "قراءة حديث اليوم النبوي", wird.hadithDone),
            Triple("dua", "ملازمة دعاء اليوم", wird.duaDone),
            Triple("morning", "أذكار الصباح", wird.morningAdhkarDone),
            Triple("evening", "أذكار المساء", wird.eveningAdhkarDone),
            Triple("page", "قراءة صفحة من القرآن الكريم", wird.pageReadDone),
          )
          itemsList.forEach { (key, label, done) ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { viewModel.toggleWirdStep(key) }
                .padding(vertical = 7.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = label,
                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(label, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }

    // Ayah of the Day
    item {
      ArabesqueCardFrame(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = extra.goldAccent,
      ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("آية اليوم", style = MaterialTheme.typography.labelLarge, color = extra.goldAccent)
            IconButton(onClick = {
              ShareCardGenerator.shareRichCard(
                context = context,
                title = "آية اليوم — ${viewModel.dailyAyahBanner.second}",
                body = "﴿${viewModel.dailyAyahBanner.first}﴾",
                tafsirOrExplanation = "آية قرآنية تبعث السكينة وتذكّر بقرب الله عز وجل وتوكّل المؤمن عليه في كل أمر.",
                reference = "القرآن الكريم • ${viewModel.dailyAyahBanner.second}",
              )
            }) {
              Icon(Icons.Default.Share, contentDescription = "مشاركة آية اليوم", tint = MaterialTheme.colorScheme.primary)
            }
          }
          IslamicSectionDivider(color = extra.goldAccent)
          Text(
            text = viewModel.dailyAyahBanner.first,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScheherazadeFontFamily),
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = viewModel.dailyAyahBanner.second,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Dua of the Day
    item {
      val dua = viewModel.dailyDua
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .clickable { onOpenDua(dua.id) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("دعاء اليوم", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = {
              ShareCardGenerator.shareRichCard(
                context = context,
                title = dua.titleAr,
                body = dua.duaText,
                tafsirOrExplanation = dua.description,
                reference = dua.duaReference,
              )
            }) {
              Icon(Icons.Default.Share, contentDescription = "مشاركة دعاء اليوم", tint = MaterialTheme.colorScheme.primary)
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(dua.titleAr, style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily))
          Spacer(Modifier.height(6.dp))
          Text(dua.duaText, style = MaterialTheme.typography.bodyLarge)
          Spacer(Modifier.height(6.dp))
          Text(dua.duaReference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }

    // Hadith of the Day
    item {
      val hadith = viewModel.dailyHadith
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .clickable(onClick = onOpenHadith),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("حديث اليوم", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = {
              ShareCardGenerator.shareRichCard(
                context = context,
                title = "حديث اليوم • ${hadith.bookTitleAr}",
                body = hadith.textAr,
                tafsirOrExplanation = "الراوي: ${hadith.narratorAr} — باب: ${hadith.sectionTitleAr}",
                reference = "${hadith.bookTitleAr} (${hadith.gradeAr})",
              )
            }) {
              Icon(Icons.Default.Share, contentDescription = "مشاركة حديث اليوم", tint = MaterialTheme.colorScheme.primary)
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(hadith.textAr, style = MaterialTheme.typography.bodyMedium)
          Spacer(Modifier.height(6.dp))
          Text(
            text = "${hadith.bookTitleAr} • ${hadith.gradeAr}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun HomeFeatureTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  iconKind: IslamicIconKind? = null,
) {
  Card(
    modifier = modifier.clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (iconKind != null) {
        IslamicIconBadge(
          kind = iconKind,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      } else {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}
