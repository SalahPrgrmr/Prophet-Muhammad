package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HadithItem
import com.example.data.model.HadithNarratorProfile
import com.example.data.seed.HadithSeedData
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.components.IslamicIconBadge
import com.example.ui.components.IslamicIconKind
import com.example.ui.components.ShareCardGenerator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.ui.theme.NotoNaskhFontFamily
import com.example.util.ArabicTextFormatter
import com.example.viewmodel.HadithViewModel

@Composable
fun HadithScreen(
  viewModel: HadithViewModel,
  onSearchDua: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val bookmarkedKeys by viewModel.bookmarkedKeys.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val extra = LocalIslamicColors.current

  var noteTargetHadith by remember { mutableStateOf<HadithItem?>(null) }
  var noteTextInput by remember { mutableStateOf("") }

  BackHandler(enabled = state.selectedBook != null || state.isGlobalSearchMode) {
    viewModel.backOneLevel()
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (state.selectedBook != null || state.isGlobalSearchMode) {
        IconButton(onClick = { viewModel.backOneLevel() }, modifier = Modifier.testTag("hadith_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
        }
      }
      Column {
        Text(
          text = when {
            state.isGlobalSearchMode -> "نتائج البحث في الكتب الثمانية"
            state.selectedBook != null -> state.selectedBook?.titleAr ?: "الحديث الشريف"
            else -> "الحديث الشريف والرواة"
          },
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = when {
            state.isGlobalSearchMode -> "بحث شامل في دواوين السنة الثمانية"
            state.selectedSection != null -> state.selectedSection?.titleAr ?: ""
            else -> "الكتب الثمانية + مقارنة الرواة وشروح الحديث"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Root Tabs when at top level
    if (state.selectedBook == null && !state.isGlobalSearchMode) {
      TabRow(selectedTabIndex = state.activeMainTab) {
        Tab(
          selected = state.activeMainTab == 0,
          onClick = { viewModel.setMainTab(0) },
          text = { Text("الكتب الثمانية") },
          modifier = Modifier.testTag("hadith_tab_books"),
        )
        Tab(
          selected = state.activeMainTab == 1,
          onClick = { viewModel.setMainTab(1) },
          text = { Text("الرواة والشروح والمقارنة") },
          modifier = Modifier.testTag("hadith_tab_narrators"),
        )
      }
    }

    // Search + Grade Filter (on books view or search mode)
    if (state.activeMainTab == 0 || state.selectedBook != null || state.isGlobalSearchMode) {
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = state.searchQuery,
        onValueChange = { viewModel.updateSearchQuery(it) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("hadith_search_input"),
        placeholder = { Text("ابحث في الكتب الـ 8 (النص، الراوي، الدعاء)...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
        trailingIcon = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.searchQuery.isNotEmpty() || state.isGlobalSearchMode) {
              IconButton(onClick = { viewModel.clearSearchResults() }) {
                Icon(Icons.Default.Clear, contentDescription = "مسح البحث")
              }
            }
            if (state.searchQuery.trim().length >= 2) {
              TextButton(
                onClick = { viewModel.searchAcrossAllBooks(state.searchQuery) },
                modifier = Modifier.testTag("hadith_global_search_btn"),
              ) {
                Text("بحث الكتب الـ 8")
              }
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
      )
    }

    if (state.hadiths.isNotEmpty() && (state.selectedSection != null || state.isGlobalSearchMode)) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(listOf("الكل", "صحيح", "حسن")) { grade ->
          FilterChip(
            selected = state.gradeFilter == grade,
            onClick = { viewModel.updateGradeFilter(grade) },
            label = { Text(grade) },
          )
        }
      }
    }

    when {
      state.isLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(8.dp))
            Text(
              text = if (state.isGlobalSearchMode) "جاري البحث الشامل في الكتب الثمانية..." else "جاري جلب الأحاديث الشريفة...",
            )
          }
        }
      }

      state.errorMessage != null && state.hadiths.isEmpty() -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(state.errorMessage ?: "")
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
              state.selectedSection?.let { viewModel.openSection(it) }
                ?: state.selectedBook?.let { viewModel.openBook(it) }
            }) {
              Text("إعادة المحاولة")
            }
          }
        }
      }

      // Level 3: Hadiths list (or global search results across 8 books)
      state.hadiths.isNotEmpty() || state.selectedSection != null || state.isGlobalSearchMode -> {
        val visibleHadiths = state.hadiths.filter { h ->
          val gradeMatch = state.gradeFilter == "الكل" || h.gradeAr.contains(state.gradeFilter)
          if (state.isGlobalSearchMode) {
            gradeMatch
          } else {
            val cleanQ = state.searchQuery.trim()
            val qMatch = cleanQ.isBlank() ||
              h.textAr.contains(cleanQ, true) ||
              h.narratorAr.contains(cleanQ, true)
            qMatch && gradeMatch
          }
        }

        if (visibleHadiths.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "لم يتم العثور على نتائج مطابقة في هذه القائمة.",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(Modifier.height(8.dp))
              OutlinedButton(onClick = { viewModel.clearSearchResults() }) {
                Text("العودة إلى الكتب")
              }
            }
          }
        } else {
          val listGap = if (settings.compactReadingMode) 8.dp else 12.dp
          val cardPad = if (settings.compactReadingMode) 12.dp else 16.dp
          LazyColumn(
            contentPadding = PaddingValues(if (settings.compactReadingMode) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(listGap),
          ) {
            items(visibleHadiths, key = { "${it.bookId}_${it.hadithNumber}" }) { hadith ->
              val key = "${hadith.bookId}:${hadith.hadithNumber}"
              val ttsId = "hadith_${hadith.bookId}_${hadith.hadithNumber}"
              val isSpeakingThis = ttsState.isSpeaking && ttsState.activeId == ttsId
              val isLoadingThis = ttsState.isLoadingAudio && ttsState.activeId == ttsId
              val isBookmarked = bookmarkedKeys.contains(key)
              // Hadith wording keeps diacritics intact by default
              val structured = remember(hadith.textAr) {
                ArabicTextFormatter.formatHadith(hadith.textAr)
              }

              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    viewModel.markHadithRead(hadith)
                    Toast.makeText(context, "تم تسجيل قراءة الحديث", Toast.LENGTH_SHORT).show()
                  },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
              ) {
                Column(modifier = Modifier.padding(cardPad)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Surface(
                      color = MaterialTheme.colorScheme.primaryContainer,
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = "${hadith.bookTitleAr} • رقم ${hadith.hadithNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = hadith.gradeAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  }

                  Spacer(Modifier.height(10.dp))

                  if (!structured.isnadOrIntro.isNullOrBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                          text = "السند ومقدمة الرواية:",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                          fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                          text = structured.isnadOrIntro,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    Spacer(Modifier.height(10.dp))
                  }

                  // Structured Prophetic Matn Paragraphs (always diacritized by default)
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    )
                    Text(
                      text = "متن الحديث الشريف:",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Spacer(Modifier.height(6.dp))
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    structured.matnParagraphs.forEach { para ->
                      Text(
                        text = para,
                        style = MaterialTheme.typography.bodyLarge.copy(
                          fontFamily = settings.fontChoice.fontFamily,
                          fontWeight = FontWeight.Medium,
                          lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                        ),
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }

                  Spacer(Modifier.height(10.dp))
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                  Spacer(Modifier.height(8.dp))

                  Text(
                    text = ArabicTextFormatter.applyDiacriticsOption(
                      "الراوي: ${hadith.narratorAr} • ${hadith.sectionTitleAr}",
                      settings.showDiacriticsInExplanations,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )

                  if (!hadith.extractedDua.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    AssistChip(
                      onClick = { onSearchDua("اللهم") },
                      label = { Text("دعاء نبوي مستخرج — استعرض في الأدعية", style = MaterialTheme.typography.labelSmall) },
                    )
                  }

                  Spacer(Modifier.height(10.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    FilledTonalButton(
                      onClick = { viewModel.speakHadith(hadith) },
                      modifier = Modifier.testTag("hadith_listen_${hadith.bookId}_${hadith.hadithNumber}"),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                      if (isLoadingThis) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(
                          imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.Default.VolumeUp,
                          contentDescription = "استمع للحديث بصوت رجولي",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = when {
                          isLoadingThis -> "تجهيز الصوت..."
                          isSpeakingThis -> "إيقاف"
                          else -> "استمع"
                        },
                        style = MaterialTheme.typography.labelMedium,
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(onClick = {
                        viewModel.markHadithRead(hadith)
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Hadith", hadith.textAr))
                        Toast.makeText(context, "تم نسخ الحديث", Toast.LENGTH_SHORT).show()
                      }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الحديث", modifier = Modifier.size(20.dp))
                      }
                      IconButton(onClick = {
                        viewModel.markHadithRead(hadith)
                        ShareCardGenerator.shareRichCard(
                          context = context,
                          title = "${hadith.bookTitleAr} (#${hadith.hadithNumber})",
                          body = hadith.textAr,
                          tafsirOrExplanation = "الراوي: ${hadith.narratorAr} — الباب: ${hadith.sectionTitleAr}",
                          reference = "${hadith.bookTitleAr} — ${hadith.gradeAr}",
                        )
                      }) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة الحديث", modifier = Modifier.size(20.dp))
                      }
                      IconButton(onClick = {
                        viewModel.markHadithRead(hadith)
                        noteTargetHadith = hadith
                        noteTextInput = ""
                      }) {
                        Icon(Icons.Default.EditNote, contentDescription = "إضافة ملاحظة", modifier = Modifier.size(20.dp))
                      }
                      IconButton(onClick = {
                        viewModel.markHadithRead(hadith)
                        viewModel.toggleBookmark(hadith)
                      }) {
                        Icon(
                          if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                          contentDescription = "حفظ في المفضلة",
                          tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Level 2: Book Sections / Abwab
      state.selectedBook != null -> {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(state.sections, key = { it.number }) { sec ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable { viewModel.openSection(sec) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(sec.titleAr, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("عرض", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }

      // Level 1B: Narrators Directory + Transmission Rules + Side-by-Side Comparison
      state.activeMainTab == 1 -> {
        val leftNarrator = state.narrators.firstOrNull { it.id == state.selectedCompareLeftId } ?: state.narrators.first()
        val rightNarrator = state.narrators.firstOrNull { it.id == state.selectedCompareRightId } ?: state.narrators[1]
        var narratorFilter by remember { mutableStateOf("") }

        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Transmission Science Card
          item {
            val rulesParagraphs = remember(settings.showDiacriticsInExplanations) {
              ArabicTextFormatter.formatStructuredParagraphs(
                HadithSeedData.hadithTransmissionRulesAr,
                settings.showDiacriticsInExplanations,
              )
            }
            ArabesqueCardFrame(
              modifier = Modifier.fillMaxWidth(),
              containerColor = MaterialTheme.colorScheme.surface,
              borderColor = extra.goldAccent,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = "منهج نقل الحديث الصحيح وأمهات الشروح",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                rulesParagraphs.forEach { para ->
                  Text(
                    text = para,
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }
          }

          // Interactive Side-by-Side Narrator Comparison
          item {
            NarratorComparisonCard(
              narrators = state.narrators,
              leftNarrator = leftNarrator,
              rightNarrator = rightNarrator,
              showDiacriticsInExplanations = settings.showDiacriticsInExplanations,
              onSelectLeft = viewModel::selectCompareLeft,
              onSelectRight = viewModel::selectCompareRight,
            )
          }

          // Filter input for Narrator Directory
          item {
            OutlinedTextField(
              value = narratorFilter,
              onValueChange = { narratorFilter = it },
              modifier = Modifier.fillMaxWidth(),
              placeholder = { Text("تصفية قائمة الرواة والأئمة...") },
              leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = "تصفية الرواة") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )
          }

          val filteredNarrators = state.narrators.filter { n ->
            narratorFilter.isBlank() ||
              n.nameAr.contains(narratorFilter, true) ||
              n.titleAr.contains(narratorFilter, true) ||
              n.famousBooksOrStudentsAr.contains(narratorFilter, true)
          }

          items(filteredNarrators, key = { it.id }) { n ->
            val nTtsId = "narrator_${n.id}"
            val isSpeakingNarrator = ttsState.isSpeaking && ttsState.activeId == nTtsId
            val isLoadingNarrator = ttsState.isLoadingAudio && ttsState.activeId == nTtsId
            val commentaryParagraphs = remember(n.commentaryAndMethodAr, settings.showDiacriticsInExplanations) {
              ArabicTextFormatter.formatStructuredParagraphs(n.commentaryAndMethodAr, settings.showDiacriticsInExplanations)
            }
            val chainParagraphs = remember(n.transmissionChainAr, settings.showDiacriticsInExplanations) {
              ArabicTextFormatter.formatStructuredParagraphs(n.transmissionChainAr, settings.showDiacriticsInExplanations)
            }

            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(16.dp),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = n.nameAr,
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(n.titleAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                      text = "${n.narrationCount} حديث",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                Text(
                  text = ArabicTextFormatter.applyDiacriticsOption("الطبقة والعصر: ${n.eraAr}", settings.showDiacriticsInExplanations),
                  style = MaterialTheme.typography.labelSmall,
                  color = extra.goldAccent,
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("السلسلة والنقل:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                  chainParagraphs.forEach { p ->
                    Text(
                      text = p,
                      style = MaterialTheme.typography.bodySmall.copy(lineHeight = 22.sp),
                      textAlign = TextAlign.Start,
                    )
                  }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("الشرح ومنهج الضبط:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                  commentaryParagraphs.forEach { p ->
                    Text(
                      text = p,
                      style = MaterialTheme.typography.bodySmall.copy(lineHeight = 22.sp),
                      textAlign = TextAlign.Start,
                    )
                  }
                }

                Text(
                  text = ArabicTextFormatter.applyDiacriticsOption("أشهر المصادر والتلاميذ: ${n.famousBooksOrStudentsAr}", settings.showDiacriticsInExplanations),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                  Text(
                    // Sample Hadith preserves diacritics by default
                    text = "مثال مروي: «${n.sampleHadithAr}»",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = AmiriFontFamily),
                    modifier = Modifier.padding(10.dp),
                  )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  item {
                    FilledTonalButton(
                      onClick = { viewModel.speakNarratorSample(n) },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                      if (isLoadingNarrator) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(
                          if (isSpeakingNarrator) Icons.Default.Stop else Icons.Default.VolumeUp,
                          contentDescription = "استمع للحديث المروي",
                          modifier = Modifier.size(16.dp),
                        )
                      }
                      Spacer(Modifier.width(4.dp))
                      Text(if (isSpeakingNarrator) "إيقاف" else "استمع للمثال", style = MaterialTheme.typography.labelSmall)
                    }
                  }
                  item {
                    AssistChip(
                      onClick = { viewModel.selectCompareLeft(n.id) },
                      label = { Text("ضع في المقارنة ١") },
                    )
                  }
                  item {
                    AssistChip(
                      onClick = { viewModel.selectCompareRight(n.id) },
                      label = { Text("ضع في المقارنة ٢") },
                    )
                  }
                  item {
                    val searchToken = n.nameAr.split(" ").take(2).joinToString(" ")
                    AssistChip(
                      onClick = { viewModel.searchAcrossAllBooks(searchToken) },
                      label = { Text("بحث أحاديثه") },
                    )
                  }
                  item {
                    IconButton(onClick = {
                      ShareCardGenerator.shareRichCard(
                        context = context,
                        title = n.nameAr,
                        body = "«${n.sampleHadithAr}»",
                        tafsirOrExplanation = n.commentaryAndMethodAr,
                        reference = "${n.titleAr} • ${n.famousBooksOrStudentsAr}",
                      )
                    }) {
                      Icon(Icons.Default.Share, contentDescription = "مشاركة ترجمة الراوي", tint = MaterialTheme.colorScheme.primary)
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Level 1A: 8 Hadith Books
      else -> {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(state.books, key = { it.id }) { book ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("hadith_book_${book.id}")
                .clickable { viewModel.openBook(book) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IslamicIconBadge(
                  kind = IslamicIconKind.MUSHAF,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = book.titleAr,
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontFamily = AmiriFontFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = book.authorAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = book.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  val noteTarget = noteTargetHadith
  if (noteTarget != null) {
    AlertDialog(
      onDismissRequest = { noteTargetHadith = null },
      title = { Text("ملاحظة على الحديث #${noteTarget.hadithNumber}") },
      text = {
        OutlinedTextField(
          value = noteTextInput,
          onValueChange = { noteTextInput = it },
          label = { Text("اكتب فائدتك أو ملاحظتك...") },
          minLines = 3,
        )
      },
      confirmButton = {
        Button(onClick = {
          viewModel.saveNote(noteTarget, noteTextInput)
          noteTargetHadith = null
          Toast.makeText(context, "تم حفظ الملاحظة", Toast.LENGTH_SHORT).show()
        }) { Text("حفظ") }
      },
      dismissButton = {
        TextButton(onClick = { noteTargetHadith = null }) { Text("إلغاء") }
      },
    )
  }
}

@Composable
private fun NarratorComparisonCard(
  narrators: List<HadithNarratorProfile>,
  leftNarrator: HadithNarratorProfile,
  rightNarrator: HadithNarratorProfile,
  showDiacriticsInExplanations: Boolean,
  onSelectLeft: (String) -> Unit,
  onSelectRight: (String) -> Unit,
) {
  var showLeftMenu by remember { mutableStateOf(false) }
  var showRightMenu by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("narrator_comparison_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
          text = "مقارنة الرواة والأئمة ومنهج النقل",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.weight(1f)) {
          OutlinedButton(onClick = { showLeftMenu = true }, modifier = Modifier.fillMaxWidth()) {
            Text(leftNarrator.nameAr.split(" ").take(2).joinToString(" "), maxLines = 1)
          }
          DropdownMenu(expanded = showLeftMenu, onDismissRequest = { showLeftMenu = false }) {
            narrators.forEach { n ->
              DropdownMenuItem(
                text = { Text(n.nameAr) },
                onClick = {
                  showLeftMenu = false
                  onSelectLeft(n.id)
                },
              )
            }
          }
        }
        Box(modifier = Modifier.weight(1f)) {
          OutlinedButton(onClick = { showRightMenu = true }, modifier = Modifier.fillMaxWidth()) {
            Text(rightNarrator.nameAr.split(" ").take(2).joinToString(" "), maxLines = 1)
          }
          DropdownMenu(expanded = showRightMenu, onDismissRequest = { showRightMenu = false }) {
            narrators.forEach { n ->
              DropdownMenuItem(
                text = { Text(n.nameAr) },
                onClick = {
                  showRightMenu = false
                  onSelectRight(n.id)
                },
              )
            }
          }
        }
      }

      // Comparison rows side-by-side
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          modifier = Modifier.weight(1f),
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(12.dp),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(leftNarrator.nameAr, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("المرويات: ${leftNarrator.narrationCount}", style = MaterialTheme.typography.labelSmall)
            Text(
              ArabicTextFormatter.applyDiacriticsOption("الدرجة: ${leftNarrator.reliabilityGradeAr}", showDiacriticsInExplanations),
              style = MaterialTheme.typography.labelSmall,
            )
            Text(
              ArabicTextFormatter.applyDiacriticsOption("المنهج: ${leftNarrator.commentaryAndMethodAr}", showDiacriticsInExplanations),
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(12.dp),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(rightNarrator.nameAr, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("المرويات: ${rightNarrator.narrationCount}", style = MaterialTheme.typography.labelSmall)
            Text(
              ArabicTextFormatter.applyDiacriticsOption("الدرجة: ${rightNarrator.reliabilityGradeAr}", showDiacriticsInExplanations),
              style = MaterialTheme.typography.labelSmall,
            )
            Text(
              ArabicTextFormatter.applyDiacriticsOption("المنهج: ${rightNarrator.commentaryAndMethodAr}", showDiacriticsInExplanations),
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    }
  }
}
