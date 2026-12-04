package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.SeerahChapter
import com.example.data.seed.DuasSeedData
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.components.IslamicSectionDivider
import com.example.ui.components.ShareCardGenerator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.util.ArabicTextFormatter
import com.example.viewmodel.SeerahViewModel

@Composable
fun SeerahScreen(
  viewModel: SeerahViewModel,
  initialSlug: String?,
  onOpenDua: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedChapter by viewModel.selectedChapter.collectAsStateWithLifecycle()
  val bookmarkedSlugs by viewModel.bookmarkedSlugs.collectAsStateWithLifecycle()
  val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val context = LocalContext.current

  LaunchedEffect(initialSlug) {
    if (initialSlug != null) viewModel.openChapter(initialSlug)
  }

  val chapter = selectedChapter
  if (chapter != null) {
    BackHandler { viewModel.openChapter(null) }
    SeerahChapterDetailView(
      chapter = chapter,
      isBookmarked = bookmarkedSlugs.contains(chapter.slug),
      isSpeakingThis = ttsState.isSpeaking && ttsState.activeId == "seerah_${chapter.slug}",
      isLoadingAudio = ttsState.isLoadingAudio && ttsState.activeId == "seerah_${chapter.slug}",
      activeVoiceLabel = ttsState.activeVoiceLabel,
      ttsSpeed = ttsState.speed,
      ttsError = ttsState.errorMessage ?: ttsState.warningMessage,
      ttsPiperFailed = ttsState.piperFailed,
      showDiacriticsInExplanations = settings.showDiacriticsInExplanations,
      onBack = { viewModel.openChapter(null) },
      onToggleSpeak = {
        viewModel.ttsManager.speakOrToggle(
          id = "seerah_${chapter.slug}",
          text = "${chapter.titleAr}. ${chapter.fullContentAr}",
          title = chapter.titleAr,
        )
      },
      onSpeedChange = { viewModel.ttsManager.setSpeed(it) },
      onRetryPiper = { viewModel.ttsManager.retryPiperInitialization() },
      onSwitchToSystemEngine = { viewModel.ttsManager.switchToSystemEngine(replayLastIfErrored = true) },
      onClearTtsError = { viewModel.ttsManager.clearError() },
      onToggleBookmark = { viewModel.toggleBookmark(chapter) },
      onOpenDua = onOpenDua,
      modifier = modifier,
    )
    return
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(175.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_seerah_banner_1796312007311),
          contentDescription = "راية السيرة النبوية الشريفة",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
            .padding(20.dp),
          contentAlignment = Alignment.BottomStart,
        ) {
          Column {
            Text(
              text = "السيرة النبوية العطرة",
              style = MaterialTheme.typography.displayMedium.copy(fontFamily = AmiriFontFamily),
              color = androidx.compose.ui.graphics.Color.White,
            )
            Text(
              text = "خط زمني تفاعلي من المولد الشريف (570 م) إلى الرفيق الأعلى (632 م)",
              style = MaterialTheme.typography.bodySmall,
              color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
            )
          }
        }
      }
      Spacer(Modifier.height(12.dp))
    }

    items(viewModel.chapters, key = { it.slug }) { item ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .testTag("seerah_timeline_${item.slug}")
          .clickable { viewModel.openChapter(item.slug) },
        verticalAlignment = Alignment.Top,
      ) {
        // Timeline Node & Line
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.width(36.dp).padding(top = 8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${item.orderIndex}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          }
          if (item.orderIndex < viewModel.chapters.size) {
            Box(
              modifier = Modifier
                .width(2.dp)
                .height(84.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            )
          }
        }

        Spacer(Modifier.width(10.dp))

        Card(
          modifier = Modifier.weight(1f),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = item.yearLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = item.periodLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = {
                  ShareCardGenerator.shareRichCard(
                    context = context,
                    title = "${item.titleAr} (${item.yearLabel})",
                    body = item.summaryAr,
                    tafsirOrExplanation = item.fullContentAr.take(220),
                    reference = item.sourcesAr,
                  )
                }) {
                  Icon(Icons.Default.Share, contentDescription = "مشاركة محطة السيرة", tint = MaterialTheme.colorScheme.primary)
                }
              }
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = item.titleAr,
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = item.summaryAr,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SeerahChapterDetailView(
  chapter: SeerahChapter,
  isBookmarked: Boolean,
  isSpeakingThis: Boolean,
  isLoadingAudio: Boolean,
  activeVoiceLabel: String,
  ttsSpeed: Float,
  ttsError: String?,
  ttsPiperFailed: Boolean,
  showDiacriticsInExplanations: Boolean,
  onBack: () -> Unit,
  onToggleSpeak: () -> Unit,
  onSpeedChange: (Float) -> Unit,
  onRetryPiper: () -> Unit,
  onSwitchToSystemEngine: () -> Unit,
  onClearTtsError: () -> Unit,
  onToggleBookmark: () -> Unit,
  onOpenDua: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extra = LocalIslamicColors.current
  val contentSections = remember(chapter.fullContentAr, showDiacriticsInExplanations) {
    ArabicTextFormatter.formatSeerahSections(chapter.fullContentAr, showDiacriticsInExplanations)
  }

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
        IconButton(onClick = onBack, modifier = Modifier.testTag("seerah_detail_back")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
        }
        Text(chapter.yearLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
      }
      Row {
        IconButton(onClick = {
          ShareCardGenerator.shareRichCard(
            context = context,
            title = "${chapter.titleAr} (${chapter.yearLabel})",
            body = chapter.fullContentAr,
            tafsirOrExplanation = chapter.summaryAr,
            reference = chapter.sourcesAr,
          )
        }) {
          Icon(Icons.Default.Share, contentDescription = "مشاركة")
        }
        IconButton(onClick = onToggleBookmark) {
          Icon(
            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            contentDescription = "حفظ الفصل",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    ArabesqueCardFrame(
      modifier = Modifier.fillMaxWidth(),
      containerColor = MaterialTheme.colorScheme.surface,
      borderColor = extra.goldAccent,
    ) {
      Column {
        Text(
          text = chapter.titleAr,
          style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = chapter.periodLabel,
          style = MaterialTheme.typography.labelLarge,
          color = extra.goldAccent,
        )
        IslamicSectionDivider(color = extra.goldAccent)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          contentSections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              if (!section.heading.isNullOrBlank()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .width(3.dp)
                      .height(18.dp)
                      .clip(RoundedCornerShape(2.dp))
                      .background(MaterialTheme.colorScheme.primary),
                  )
                  Text(
                    text = ArabicTextFormatter.applyDiacriticsOption(section.heading, showDiacriticsInExplanations),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              section.paragraphs.forEach { para ->
                Text(
                  text = para,
                  style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 29.sp),
                  textAlign = TextAlign.Start,
                )
              }
            }
          }
        }
        Spacer(Modifier.height(12.dp))
        Text(
          text = "المصادر: ${chapter.sourcesAr}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(Modifier.height(12.dp))

    // TTS Narration Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Button(onClick = onToggleSpeak, modifier = Modifier.fillMaxWidth()) {
          if (isLoadingAudio) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(if (isSpeakingThis) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
          }
          Spacer(Modifier.width(6.dp))
          Text(
            when {
              isLoadingAudio -> "جاري تحضير الصوت..."
              isSpeakingThis -> "إيقاف القراءة الصوتية"
              else -> "استمع لقصة السيرة بصوت: $activeVoiceLabel"
            }
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("السرعة: ${String.format("%.1fx", ttsSpeed)}", style = MaterialTheme.typography.labelSmall)
          Slider(
            value = ttsSpeed.coerceIn(0.5f, 2.0f),
            onValueChange = onSpeedChange,
            valueRange = 0.5f..2.0f,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
          )
        }
        if (ttsError != null || ttsPiperFailed) {
          Spacer(Modifier.height(6.dp))
          Surface(
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = ttsError ?: "تعذر تشغيل صوت Piper على هذا الجهاز.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                  onClearTtsError()
                  onRetryPiper()
                }) { Text("إعادة المحاولة") }
                TextButton(onClick = {
                  onClearTtsError()
                  onSwitchToSystemEngine()
                }) { Text("التبديل إلى محرك النظام") }
              }
            }
          }
        }
      }
    }

    // Linked Duas from this Seerah stage
    val linkedDuas = DuasSeedData.allDuas.filter { chapter.linkedDuaIds.contains(it.id) || it.seerahSlug == chapter.slug }
    if (linkedDuas.isNotEmpty()) {
      Spacer(Modifier.height(14.dp))
      Text("الأدعية النبوية المرتبطة بهذه المرحلة:", style = MaterialTheme.typography.titleMedium)
      Spacer(Modifier.height(6.dp))
      linkedDuas.forEach { dua ->
        AssistChip(
          onClick = { onOpenDua(dua.id) },
          label = { Text(dua.titleAr) },
          modifier = Modifier.padding(vertical = 2.dp),
        )
      }
    }

    Spacer(Modifier.height(24.dp))
  }
}
