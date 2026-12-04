package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DuaCategory
import com.example.data.model.DuaSituation
import com.example.data.seed.DuasSeedData
import com.example.data.seed.QuranMetaSeedData
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.components.IslamicSectionDivider
import com.example.ui.components.ShareCardGenerator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.util.ArabicTextFormatter
import com.example.viewmodel.DuasViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuasScreen(
  viewModel: DuasViewModel,
  initialDuaId: String?,
  initialQuery: String?,
  onOpenAyah: (Int, Int) -> Unit,
  onOpenSeerah: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  var showAlphabeticalPicker by remember { mutableStateOf(false) }
  val context = LocalContext.current

  LaunchedEffect(initialDuaId) {
    if (initialDuaId != null) viewModel.selectDuaById(initialDuaId)
  }
  LaunchedEffect(initialQuery) {
    if (!initialQuery.isNullOrBlank()) viewModel.updateQuery(initialQuery)
  }

  val activeDua = state.selectedDua
  if (activeDua != null) {
    BackHandler { viewModel.selectDua(null) }
    DuaDetailView(
      dua = activeDua,
      isBookmarked = state.bookmarkedKeys.contains(activeDua.id),
      isSpeakingThis = ttsState.isSpeaking && ttsState.activeId == activeDua.id,
      isLoadingAudio = ttsState.isLoadingAudio && ttsState.activeId == activeDua.id,
      activeVoiceLabel = ttsState.activeVoiceLabel,
      ttsSpeed = ttsState.speed,
      ttsError = ttsState.errorMessage ?: ttsState.warningMessage,
      ttsPiperFailed = ttsState.piperFailed,
      showDiacriticsInExplanations = settings.showDiacriticsInExplanations,
      readingFontFamily = settings.fontChoice.fontFamily,
      onBack = { viewModel.selectDua(null) },
      onToggleSpeak = { viewModel.ttsManager.speakOrToggle(activeDua.id, activeDua.duaText, title = activeDua.titleAr) },
      onReplaySpeak = { viewModel.ttsManager.replay() },
      onSpeedChange = { viewModel.ttsManager.setSpeed(it) },
      onRetryPiper = { viewModel.ttsManager.retryPiperInitialization() },
      onSwitchToSystemEngine = { viewModel.ttsManager.switchToSystemEngine(replayLastIfErrored = true) },
      onOpenSystemTtsSettings = { viewModel.ttsManager.openSystemTtsSettings() },
      onClearTtsError = { viewModel.ttsManager.clearError() },
      onToggleBookmark = { folder -> viewModel.toggleBookmark(activeDua, folder) },
      onOpenAyah = onOpenAyah,
      onOpenSeerah = onOpenSeerah,
      modifier = modifier,
    )
    return
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Header + Dropdown
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = "المواقف والأدعية النبوية",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "${DuasSeedData.allDuas.size} موقفاً ودعاءً موثقاً بالتخريج",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Box {
        OutlinedButton(
          onClick = { showAlphabeticalPicker = true },
          modifier = Modifier.testTag("dua_dropdown_button"),
        ) {
          Text("الفهرس")
          Icon(Icons.Default.ArrowDropDown, contentDescription = "فهرس المواقف")
        }
        DropdownMenu(
          expanded = showAlphabeticalPicker,
          onDismissRequest = { showAlphabeticalPicker = false },
        ) {
          DuasSeedData.allDuas.sortedBy { it.titleAr }.forEach { dua ->
            DropdownMenuItem(
              text = { Text(dua.titleAr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              onClick = {
                showAlphabeticalPicker = false
                viewModel.selectDua(dua)
              },
            )
          }
        }
      }
    }

    // Search Input
    OutlinedTextField(
      value = state.query,
      onValueChange = viewModel::updateQuery,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .testTag("dua_search_input"),
      placeholder = { Text("ابحث بالشعور أو الموقف (مثلاً: خوف، حزن، سفر)...") },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
      trailingIcon = {
        if (state.query.isNotEmpty()) {
          IconButton(onClick = { viewModel.updateQuery("") }) {
            Icon(Icons.Default.Close, contentDescription = "مسح")
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
    )

    // Smart Suggestions
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(state.smartSuggestions) { suggestion ->
        AssistChip(
          onClick = { viewModel.updateQuery(suggestion) },
          label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) },
        )
      }
    }

    // Categories Filter
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(DuaCategory.entries) { category ->
        FilterChip(
          selected = state.selectedCategory == category,
          onClick = { viewModel.selectCategory(category) },
          label = { Text(category.labelAr) },
          modifier = Modifier.testTag("dua_category_${category.name}"),
        )
      }
    }

    // List of Situations
    if (state.filteredDuas.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "لم يتم العثور على دعاء مطابق لبحثك.",
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(Modifier.height(8.dp))
          TextButton(onClick = {
            viewModel.updateQuery("")
            viewModel.selectCategory(DuaCategory.ALL)
          }) {
            Text("عرض جميع المواقف")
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
        items(state.filteredDuas, key = { it.id }) { dua ->
          val bookmarked = state.bookmarkedKeys.contains(dua.id)
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("dua_card_${dua.id}")
              .clickable { viewModel.selectDua(dua) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                    text = dua.category.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = {
                    ShareCardGenerator.shareRichCard(
                      context = context,
                      title = dua.titleAr,
                      body = dua.duaText,
                      tafsirOrExplanation = dua.description,
                      reference = dua.duaReference,
                    )
                  }) {
                    Icon(
                      imageVector = Icons.Default.Share,
                      contentDescription = "مشاركة الدعاء",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(onClick = { viewModel.toggleBookmark(dua) }) {
                    Icon(
                      imageVector = if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                      contentDescription = "حفظ الدعاء",
                      tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              Text(
                text = dua.titleAr,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = dua.duaText,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(8.dp))
              FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dua.emotionTags.take(3).forEach { tag ->
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = "#$tag",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              Spacer(Modifier.height(6.dp))
              Text(
                text = dua.duaReference,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DuaDetailView(
  dua: DuaSituation,
  isBookmarked: Boolean,
  isSpeakingThis: Boolean,
  isLoadingAudio: Boolean,
  activeVoiceLabel: String,
  ttsSpeed: Float,
  ttsError: String?,
  ttsPiperFailed: Boolean,
  showDiacriticsInExplanations: Boolean,
  readingFontFamily: androidx.compose.ui.text.font.FontFamily,
  onBack: () -> Unit,
  onToggleSpeak: () -> Unit,
  onReplaySpeak: () -> Unit,
  onSpeedChange: (Float) -> Unit,
  onRetryPiper: () -> Unit,
  onSwitchToSystemEngine: () -> Unit,
  onOpenSystemTtsSettings: () -> Unit,
  onClearTtsError: () -> Unit,
  onToggleBookmark: (String) -> Unit,
  onOpenAyah: (Int, Int) -> Unit,
  onOpenSeerah: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extra = LocalIslamicColors.current
  var showDescription by remember { mutableStateOf(true) }
  var showFolderMenu by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("dua_detail_back")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
        }
        Text(
          text = dua.category.labelAr,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Box {
        IconButton(onClick = {
          if (isBookmarked) onToggleBookmark("عام") else showFolderMenu = true
        }) {
          Icon(
            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            contentDescription = "حفظ في المفضلة",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        DropdownMenu(expanded = showFolderMenu, onDismissRequest = { showFolderMenu = false }) {
          listOf("عام", "أدعية الامتحان والعمل", "أدعية الكرب", "أدعية الصباح والمساء").forEach { folder ->
            DropdownMenuItem(
              text = { Text("حفظ في: $folder") },
              onClick = {
                showFolderMenu = false
                onToggleBookmark(folder)
              },
            )
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    // Main Arabesque Card
    ArabesqueCardFrame(
      modifier = Modifier.fillMaxWidth(),
      containerColor = MaterialTheme.colorScheme.surface,
      borderColor = extra.goldAccent,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = dua.titleAr,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = AmiriFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
        )
        IslamicSectionDivider(color = extra.goldAccent)
        Text(
          text = dua.duaText,
          style = MaterialTheme.typography.bodyLarge.copy(fontFamily = readingFontFamily),
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "التخريج: ${dua.duaReference}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    // TTS Controls Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onToggleSpeak,
            modifier = Modifier.weight(1f).testTag("dua_tts_button"),
          ) {
            if (isLoadingAudio) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = "استمع للدعاء",
              )
            }
            Spacer(Modifier.width(6.dp))
            Text(
              when {
                isLoadingAudio -> "جاري تحضير الصوت..."
                isSpeakingThis -> "إيقاف القراءة"
                else -> "استمع بصوت: $activeVoiceLabel"
              }
            )
          }
          OutlinedButton(onClick = onReplaySpeak) {
            Icon(Icons.Default.Refresh, contentDescription = "إعادة")
          }
        }
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "السرعة: ${String.format("%.1fx", ttsSpeed)}",
            style = MaterialTheme.typography.labelSmall,
          )
          Slider(
            value = ttsSpeed.coerceIn(0.5f, 2.0f),
            onValueChange = onSpeedChange,
            valueRange = 0.5f..2.0f,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
          )
        }
        if (ttsError != null || ttsPiperFailed) {
          Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = ttsError ?: "تعذر تحميل نموذج Piper العربي.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              if (ttsPiperFailed) {
                TextButton(onClick = {
                  onClearTtsError()
                  onRetryPiper()
                }) { Text("إعادة المحاولة") }
                TextButton(onClick = {
                  onClearTtsError()
                  onSwitchToSystemEngine()
                }) { Text("التبديل إلى محرك النظام") }
              }
              TextButton(onClick = {
                onClearTtsError()
                onOpenSystemTtsSettings()
              }) {
                Text("إعدادات النطق")
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // Action Buttons: Copy, Share Text, Share Card Image
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = {
          copyToClipboard(context, dua.duaText)
          Toast.makeText(context, "تم نسخ الدعاء", Toast.LENGTH_SHORT).show()
        },
        modifier = Modifier.weight(1f).testTag("dua_copy_button"),
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("نسخ")
      }
      OutlinedButton(
        onClick = {
          ShareCardGenerator.shareAsText(
            context = context,
            title = dua.titleAr,
            body = dua.duaText,
            reference = dua.duaReference,
            tafsirOrExplanation = dua.description,
          )
        },
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Default.Share, contentDescription = "مشاركة نص", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("نص")
      }
      OutlinedButton(
        onClick = {
          ShareCardGenerator.shareRichCard(
            context = context,
            title = dua.titleAr,
            body = dua.duaText,
            tafsirOrExplanation = dua.description,
            reference = dua.duaReference,
          )
        },
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Default.Image, contentDescription = "بطاقة صورة", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("بطاقة")
      }
    }

    Spacer(Modifier.height(14.dp))

    // Collapsible Situation Description
    Card(
      modifier = Modifier.fillMaxWidth().clickable { showDescription = !showDescription },
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(14.dp),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("شرح الموقف ومناسبة الدعاء", style = MaterialTheme.typography.titleMedium)
          Icon(
            imageVector = if (showDescription) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = "توسيع أو طي الشرح",
          )
        }
        AnimatedVisibility(visible = showDescription) {
          val descParagraphs = remember(dua.description, showDiacriticsInExplanations) {
            ArabicTextFormatter.formatStructuredParagraphs(dua.description, showDiacriticsInExplanations)
          }
          Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            descParagraphs.forEach { para ->
              Text(
                text = para,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Related Quranic Ayahs (Clickable -> Open Mushaf)
    if (dua.relatedAyahs.isNotEmpty()) {
      Spacer(Modifier.height(12.dp))
      Text("الآيات القرآنية المرتبطة (انقر لفتح المصحف):", style = MaterialTheme.typography.titleMedium)
      Spacer(Modifier.height(6.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        dua.relatedAyahs.forEach { ref ->
          val parts = ref.split(":")
          val surah = parts.getOrNull(0)?.toIntOrNull() ?: 1
          val ayah = parts.getOrNull(1)?.toIntOrNull() ?: 1
          val surahName = QuranMetaSeedData.surahs.getOrNull(surah - 1)?.nameAr ?: "سورة $surah"
          AssistChip(
            onClick = { onOpenAyah(surah, ayah) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text("$surahName : آية $ayah") },
          )
        }
      }
    }

    // Linked Seerah Chapter
    if (dua.seerahSlug != null) {
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = { onOpenSeerah(dua.seerahSlug) },
        modifier = Modifier.fillMaxWidth().testTag("dua_open_seerah_button"),
      ) {
        Icon(Icons.Default.HistoryEdu, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("اقرأ سياق الموقف في السيرة النبوية")
      }
    }

    Spacer(Modifier.height(24.dp))
  }
}

private fun copyToClipboard(context: Context, text: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  clipboard.setPrimaryClip(ClipData.newPlainText("Dua", text))
}
