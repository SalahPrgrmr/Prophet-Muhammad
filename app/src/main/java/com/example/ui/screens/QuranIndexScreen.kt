package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.QuranMetaSeedData
import com.example.ui.theme.AmiriFontFamily
import com.example.viewmodel.QuranViewModel

@Composable
fun QuranIndexScreen(
  viewModel: QuranViewModel,
  onOpenSurah: (Int, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val downloads by viewModel.downloadedAudio.collectAsStateWithLifecycle()
  val memProgress by viewModel.memorizationProgress.collectAsStateWithLifecycle()
  var selectedTab by remember { mutableIntStateOf(0) }
  var filterQuery by remember { mutableStateOf("") }
  val context = LocalContext.current

  val tabs = listOf("السور (114)", "الأجزاء (30)", "الأحزاب (60)", "السجدات", "المواضيع", "التنزيلات")

  val lastSurahMeta = QuranMetaSeedData.surahs.getOrNull(settings.lastReadSurah - 1)

  Column(modifier = modifier.fillMaxSize()) {
    // Last Read Banner
    if (lastSurahMeta != null) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp)
          .testTag("quran_continue_last_read")
          .clickable { onOpenSurah(settings.lastReadSurah, settings.lastReadAyah) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "متابعة آخر قراءة",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = "سورة ${lastSurahMeta.nameAr} — الآية ${settings.lastReadAyah} (صفحة ${settings.lastReadPage})",
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          Button(onClick = { onOpenSurah(settings.lastReadSurah, settings.lastReadAyah) }) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("اقرأ")
          }
        }
      }
    }

    if (selectedTab == 0) {
      OutlinedTextField(
        value = filterQuery,
        onValueChange = { filterQuery = it },
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .testTag("quran_surah_filter"),
        placeholder = { Text("ابحث باسم السورة أو رقمها...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
      )
    }

    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
      tabs.forEachIndexed { idx, title ->
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = { Text(title) },
        )
      }
    }

    when (selectedTab) {
      0 -> {
        val filtered = QuranMetaSeedData.surahs.filter { s ->
          filterQuery.isBlank() ||
            s.nameAr.contains(filterQuery.trim()) ||
            s.number.toString() == filterQuery.trim()
        }
        val gap = if (settings.compactReadingMode) 5.dp else 8.dp
        val cardPad = if (settings.compactReadingMode) 10.dp else 14.dp
        LazyColumn(
          contentPadding = PaddingValues(if (settings.compactReadingMode) 12.dp else 16.dp),
          verticalArrangement = Arrangement.spacedBy(gap),
        ) {
          items(filtered, key = { it.number }) { surah ->
            val mem = memProgress.firstOrNull { it.surahNumber == surah.number }
            val isDownloaded = downloads.any { it.surahNumber == surah.number }
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("surah_item_${surah.number}")
                .clickable { onOpenSurah(surah.number, 1) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(cardPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text(
                      text = "${surah.number}",
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                  }
                  Spacer(Modifier.width(12.dp))
                  Column {
                    Text(
                      text = "سورة ${surah.nameAr}",
                      style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                    )
                    Text(
                      text = "${surah.revelationType} • ${surah.ayahCount} آية • ص ${surah.startPage}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (mem != null) {
                      Text(
                        text = "الحفظ: حتى الآية ${mem.lastAyahMemorized}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (isDownloaded) {
                    Icon(
                      Icons.Default.DownloadDone,
                      contentDescription = "متوفر دون اتصال",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(onClick = { viewModel.shareSurahSummary(context, surah.number) }) {
                    Icon(
                      Icons.Default.Share,
                      contentDescription = "مشاركة السورة",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Icon(
                    Icons.Default.PlayCircle,
                    contentDescription = "فتح السورة",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }

      1 -> {
        // 30 Juzs
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items((1..30).toList()) { juz ->
            val firstSurah = QuranMetaSeedData.surahs.firstOrNull { it.startJuz >= juz }
              ?: QuranMetaSeedData.surahs.last()
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenSurah(firstSurah.number, 1) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("الجزء $juz", style = MaterialTheme.typography.titleMedium)
                Text("يبدأ عند سورة ${firstSurah.nameAr}", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }

      2 -> {
        // 60 Hizbs
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items((1..60).toList()) { hizb ->
            val juz = ((hizb - 1) / 2) + 1
            val firstSurah = QuranMetaSeedData.surahs.firstOrNull { it.startJuz >= juz }
              ?: QuranMetaSeedData.surahs.last()
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenSurah(firstSurah.number, 1) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("الحزب $hizb (الجزء $juz)", style = MaterialTheme.typography.titleMedium)
                Text("سورة ${firstSurah.nameAr}", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }

      3 -> {
        // 15 Sajdah verses
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(QuranMetaSeedData.sajdahLocations) { (surahNum, ayahNum) ->
            val s = QuranMetaSeedData.surahs[surahNum - 1]
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenSurah(surahNum, ayahNum) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("سورة ${s.nameAr} — الآية $ayahNum", style = MaterialTheme.typography.titleMedium)
                Text("سجدة تلاوة", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }

      4 -> {
        // Thematic Index
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          QuranMetaSeedData.thematicIndex.forEach { (topic, refs) ->
            item {
              Text(topic, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.height(6.dp))
              refs.forEach { (sNum, aNum) ->
                val sName = QuranMetaSeedData.surahs[sNum - 1].nameAr
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { onOpenSurah(sNum, aNum) },
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Text(
                    text = "سورة $sName — الآية $aNum",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyLarge,
                  )
                }
              }
            }
          }
        }
      }

      5 -> {
        // Offline Audio Downloads Manager
        val totalSizeMb = downloads.sumOf { it.totalBytes } / (1024.0 * 1024.0)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "المساحة المستخدمة للتلاوات المحملة: ${String.format("%.2f", totalSizeMb)} ميجابايت",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp),
              )
            }
          }
          if (downloads.isEmpty()) {
            item {
              Text(
                text = "لا توجد سور محملة للاستماع دون اتصال بعد. افتح أي سورة واضغط على زر التحميل.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          } else {
            items(downloads, key = { "${it.surahNumber}_${it.reciterId}" }) { dl ->
              Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenSurah(dl.surahNumber, 1) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column {
                    Text("سورة ${dl.surahNameAr}", style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "${dl.reciterNameAr} • ${String.format("%.2f MB", dl.totalBytes / (1024.0 * 1024.0))}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(onClick = { viewModel.deleteDownloadedSurah(dl.surahNumber, dl.reciterId) }) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف التحميل", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
