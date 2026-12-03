package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.HomeAndSearchViewModel

@Composable
fun UnifiedSearchScreen(
  viewModel: HomeAndSearchViewModel,
  onBack: () -> Unit,
  onOpenDua: (String) -> Unit,
  onOpenAyah: (Int, Int) -> Unit,
  onOpenHadith: () -> Unit,
  onOpenSeerah: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.searchState.collectAsStateWithLifecycle()
  var selectedTab by remember { mutableIntStateOf(0) }

  val voiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
      if (!spoken.isNullOrBlank()) {
        viewModel.updateSearchQuery(spoken)
      }
    }
  }

  val totalCount = state.duaResults.size + state.quranResults.size + state.hadithResults.size + state.seerahResults.size
  val tabTitles = listOf(
    "الكل ($totalCount)",
    "الأدعية (${state.duaResults.size})",
    "القرآن (${state.quranResults.size})",
    "الحديث (${state.hadithResults.size})",
    "السيرة (${state.seerahResults.size})",
  )

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      OutlinedTextField(
        value = state.query,
        onValueChange = viewModel::updateSearchQuery,
        modifier = Modifier.weight(1f).testTag("unified_search_input"),
        placeholder = { Text("ماذا أدعو عند... أو ابحث بكلمة") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          Row {
            if (state.query.isNotEmpty()) {
              IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                Icon(Icons.Default.Close, contentDescription = "مسح")
              }
            }
            IconButton(onClick = {
              val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث للبحث في التطبيق...")
              }
              runCatching { voiceLauncher.launch(intent) }
            }) {
              Icon(Icons.Default.Mic, contentDescription = "بحث صوتي")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
      )
    }

    if (state.isSearching) {
      LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }

    if (state.query.trim().length < 2) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text("اقتراحات ذكية:", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        val prompts = listOf(
          "ماذا أدعو عند الحزن؟",
          "الصبر",
          "الاستغفار",
          "الهجرة",
          "السفر",
          "الرزق",
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(prompts) { p ->
            AssistChip(onClick = { viewModel.updateSearchQuery(p) }, label = { Text(p) })
          }
        }
      }
    } else {
      ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
        tabTitles.forEachIndexed { idx, title ->
          Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
        }
      }

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (selectedTab == 0 || selectedTab == 1) {
          items(state.duaResults, key = { "dua_${it.id}" }) { dua ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenDua(dua.id) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text("دعاء • ${dua.category.labelAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(dua.titleAr, style = MaterialTheme.typography.titleMedium)
                Text(dua.duaText, style = MaterialTheme.typography.bodySmall, maxLines = 2)
              }
            }
          }
        }
        if (selectedTab == 0 || selectedTab == 2) {
          items(state.quranResults, key = { "quran_${it.surahNumber}_${it.ayahNumberInSurah}" }) { hit ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenAyah(hit.surahNumber, hit.ayahNumberInSurah) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text("قرآن • ${hit.surahNameAr} (${hit.ayahNumberInSurah})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(hit.textAr, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
        if (selectedTab == 0 || selectedTab == 3) {
          items(state.hadithResults, key = { "hadith_${it.bookId}_${it.hadithNumber}" }) { h ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenHadith),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text("حديث • ${h.bookTitleAr} #${h.hadithNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(h.textAr, style = MaterialTheme.typography.bodySmall, maxLines = 3)
              }
            }
          }
        }
        if (selectedTab == 0 || selectedTab == 4) {
          items(state.seerahResults, key = { "seerah_${it.slug}" }) { ch ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenSeerah(ch.slug) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text("سيرة • ${ch.yearLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(ch.titleAr, style = MaterialTheme.typography.titleMedium)
                Text(ch.summaryAr, style = MaterialTheme.typography.bodySmall, maxLines = 2)
              }
            }
          }
        }
      }
    }
  }
}
