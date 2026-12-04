package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SurahBenefitsUiData
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.util.ArabicTextFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahBenefitsSheet(
  data: SurahBenefitsUiData,
  readingFontFamily: FontFamily,
  fontSizeSp: Int,
  lineHeightMultiplier: Float,
  onRefreshRemote: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  val context = LocalContext.current
  val extra = LocalIslamicColors.current
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("surah_benefits_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.92f),
    ) {
      // Sheet Header
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "فوائد سورة ${data.surahNameAr}",
              style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "${data.revelationPlace} • ${ArabicTextFormatter.toArabicDigits(data.ayahCount)} آية",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              if (data.isCachedLocally) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.testTag("surah_benefits_cached_badge"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(13.dp),
                    )
                    Text(
                      text = "تم الحفظ محلياً",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onRefreshRemote,
              enabled = !data.isLoadingNetwork,
              modifier = Modifier.testTag("surah_benefits_refresh_btn"),
            ) {
              if (data.isLoadingNetwork) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Default.Refresh, contentDescription = "تحديث البيانات من المصادر")
              }
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("surah_benefits_close_btn"),
            ) {
              Icon(Icons.Default.Close, contentDescription = "إغلاق")
            }
          }
        }

        if (data.isLoadingNetwork) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          Text(
            text = "جاري جلب أسباب النزول ومعلومات السورة وحفظها محلياً...",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        } else if (!data.networkStatusMessage.isNullOrBlank()) {
          Text(
            text = data.networkStatusMessage,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 3 Tabs: الفائدة | القصص والعبر | أسباب النزول والمكان
      val storiesLabel = if (data.stories.isNotEmpty()) {
        "القصص والعبر (${ArabicTextFormatter.toArabicDigits(data.stories.size)})"
      } else {
        "القصص والعبر"
      }

      PrimaryTabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("الفائدة", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          icon = { Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("surah_benefits_tab_virtues"),
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text(storiesLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("surah_benefits_tab_stories"),
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text("أسباب النزول والمكان", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          icon = { Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("surah_benefits_tab_nuzul"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Tab Content
      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        when (selectedTab) {
          0 -> {
            if (data.hadithVirtuesNote.isNotBlank()) {
              item {
                HonestInfoBannerCard(
                  icon = Icons.Default.Info,
                  text = data.hadithVirtuesNote,
                  borderColor = extra.goldAccent.copy(alpha = 0.65f),
                )
              }
            }

            if (data.benefits.isEmpty()) {
              item {
                HonestInfoBannerCard(
                  icon = Icons.Default.AutoAwesome,
                  text = if (data.isComplete) {
                    "لم يثبت حديث صحيح مخصص في فضل هذه السورة، ويمكنك الاطلاع على مقاصدها العامة في قسم القصص والعبر."
                  } else {
                    "قيد الإضافة — لم تُضف بيانات الفوائد والفضائل المعتمدة لهذه السورة بعد لضمان التحقق من صحة الروايات."
                  },
                  borderColor = MaterialTheme.colorScheme.outlineVariant,
                )
              }
            } else {
              items(data.benefits) { benefit ->
                val shareBody = buildString {
                  append("سورة ${data.surahNameAr} — ${benefit.title}\n\n")
                  append("${benefit.description}\n\n")
                  append("المصدر: ${benefit.source}")
                }
                BenefitItemCard(
                  title = benefit.title,
                  description = benefit.description,
                  source = benefit.source,
                  fontFamily = readingFontFamily,
                  fontSizeSp = fontSizeSp,
                  lineHeightMultiplier = lineHeightMultiplier,
                  goldAccent = extra.goldAccent,
                  onCopy = { copyTextToClipboard(context, shareBody) },
                  onShare = { sharePlainText(context, shareBody, "فائدة من سورة ${data.surahNameAr}") },
                )
              }
            }
          }

          1 -> {
            if (!data.isComplete) {
              item {
                HonestInfoBannerCard(
                  icon = Icons.AutoMirrored.Filled.MenuBook,
                  text = "قيد الإضافة — قصص هذه السورة قيد الإعداد والتحرير الأمين من تفسير ابن كثير دون اختصار، ولن يُعرض محتوى غير موثق.",
                  borderColor = MaterialTheme.colorScheme.outlineVariant,
                )
              }
            } else if (data.stories.isEmpty()) {
              item {
                HonestInfoBannerCard(
                  icon = Icons.Default.HistoryEdu,
                  text = data.storiesNote.ifBlank { "لم ترد قصة مفصلة في تفسير ابن كثير لهذه السورة." },
                  borderColor = extra.goldAccent.copy(alpha = 0.55f),
                )
              }
            } else {
              item {
                val introSentence = when (data.stories.size) {
                  1 -> "تحتوي هذه السورة على قصة واحدة، وهي كالتالي:"
                  2 -> "تحتوي هذه السورة على قصتين، وهما مرتبتان كالتالي:"
                  else -> "تحتوي هذه السورة على ${ArabicTextFormatter.toArabicDigits(data.stories.size)} قصص، وهي مرتبة كالتالي:"
                }
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                  modifier = Modifier.fillMaxWidth().testTag("surah_stories_intro_banner"),
                ) {
                  Text(
                    text = introSentence,
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontFamily = AmiriFontFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(14.dp),
                  )
                }
              }

              items(data.stories, key = { "${it.order}_${it.title}" }) { story ->
                val shareBody = buildString {
                  append("سورة ${data.surahNameAr} — ${story.title}")
                  if (story.ayah_range.isNotBlank()) append(" (${story.ayah_range})")
                  append("\n\n${story.full_text}\n\n")
                  append("العبرة والفائدة المستخلصة:\n${story.lesson}\n\n")
                  append("المصدر: ${story.source}")
                }
                StoryItemCard(
                  order = story.order,
                  title = story.title,
                  ayahRange = story.ayah_range,
                  fullText = story.full_text,
                  lesson = story.lesson,
                  source = story.source,
                  fontFamily = readingFontFamily,
                  fontSizeSp = fontSizeSp,
                  lineHeightMultiplier = lineHeightMultiplier,
                  goldAccent = extra.goldAccent,
                  onCopy = { copyTextToClipboard(context, shareBody) },
                  onShare = { sharePlainText(context, shareBody, story.title) },
                )
              }
            }
          }

          2 -> {
            // Revelation Place + Surah Info Card
            item {
              val placeShareBody = buildString {
                append("سورة ${data.surahNameAr}\n")
                append("مكان النزول: ${data.revelationPlace} (${ArabicTextFormatter.toArabicDigits(data.ayahCount)} آية)\n")
                if (data.revelationDetails.isNotBlank()) append("${data.revelationDetails}\n")
                if (data.surahIntroAr.isNotBlank()) append("\nنبذة السورة:\n${data.surahIntroAr}\nالمصدر: موسوعة Quranpedia")
              }
              ArabesqueCardFrame(
                modifier = Modifier.fillMaxWidth().testTag("surah_revelation_place_card"),
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = extra.goldAccent.copy(alpha = 0.6f),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "مكان النزول ومعلومات السورة",
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                      color = MaterialTheme.colorScheme.primaryContainer,
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Text(
                        text = data.revelationPlace,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }

                  Text(
                    text = data.revelationDetails,
                    style = MaterialTheme.typography.bodyLarge.copy(
                      fontFamily = readingFontFamily,
                      fontSize = fontSizeSp.sp,
                      lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                    ),
                  )

                  if (data.surahIntroAr.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text(
                      text = "تعريف بالسورة (Quranpedia):",
                      style = MaterialTheme.typography.labelLarge,
                      color = extra.goldAccent,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = data.surahIntroAr,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = readingFontFamily,
                        lineHeight = 26.sp,
                      ),
                    )
                  }

                  CopyShareActionsRow(
                    onCopy = { copyTextToClipboard(context, placeShareBody) },
                    onShare = { sharePlainText(context, placeShareBody, "معلومات سورة ${data.surahNameAr}") },
                  )
                }
              }
            }

            if (data.asbabAlNuzul.isEmpty() && !data.isLoadingNetwork) {
              item {
                HonestInfoBannerCard(
                  icon = Icons.Default.Info,
                  text = "لم يثبت في المصادر سبب نزول خاص لهذه السورة أو نُزلت ابتداءً.",
                  borderColor = MaterialTheme.colorScheme.outlineVariant,
                )
              }
            } else {
              items(data.asbabAlNuzul) { item ->
                val ayahsBadge = if (item.ayahs.isEmpty()) {
                  "سبب نزول عام"
                } else if (item.ayahs.size == 1) {
                  "الآية ${ArabicTextFormatter.toArabicDigits(item.ayahs.first())}"
                } else {
                  "الآيات ${item.ayahs.joinToString("، ") { ArabicTextFormatter.toArabicDigits(it) }}"
                }
                val shareBody = buildString {
                  append("سبب نزول من سورة ${data.surahNameAr} ($ayahsBadge)\n\n")
                  append("${item.reason}\n\n")
                  append("المصدر: ${item.source}")
                }
                BenefitItemCard(
                  title = ayahsBadge,
                  description = item.reason,
                  source = item.source,
                  fontFamily = readingFontFamily,
                  fontSizeSp = fontSizeSp,
                  lineHeightMultiplier = lineHeightMultiplier,
                  goldAccent = extra.goldAccent,
                  onCopy = { copyTextToClipboard(context, shareBody) },
                  onShare = { sharePlainText(context, shareBody, "سبب نزول — ${data.surahNameAr}") },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HonestInfoBannerCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  text: String,
  borderColor: androidx.compose.ui.graphics.Color,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
          fontFamily = AmiriFontFamily,
          lineHeight = 25.sp,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Start,
      )
    }
  }
}

@Composable
private fun BenefitItemCard(
  title: String,
  description: String,
  source: String,
  fontFamily: FontFamily,
  fontSizeSp: Int,
  lineHeightMultiplier: Float,
  goldAccent: androidx.compose.ui.graphics.Color,
  onCopy: () -> Unit,
  onShare: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = AmiriFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyLarge.copy(
          fontFamily = fontFamily,
          fontSize = fontSizeSp.sp,
          lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
        ),
        textAlign = TextAlign.Start,
      )
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = "المصدر: $source",
          style = MaterialTheme.typography.labelMedium,
          color = goldAccent,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
      CopyShareActionsRow(onCopy = onCopy, onShare = onShare)
    }
  }
}

@Composable
private fun StoryItemCard(
  order: Int,
  title: String,
  ayahRange: String,
  fullText: String,
  lesson: String,
  source: String,
  fontFamily: FontFamily,
  fontSizeSp: Int,
  lineHeightMultiplier: Float,
  goldAccent: androidx.compose.ui.graphics.Color,
  onCopy: () -> Unit,
  onShare: () -> Unit,
) {
  ArabesqueCardFrame(
    modifier = Modifier.fillMaxWidth().testTag("surah_story_card_$order"),
    containerColor = MaterialTheme.colorScheme.surface,
    borderColor = goldAccent.copy(alpha = 0.6f),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = ArabicTextFormatter.toArabicDigits(order),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = AmiriFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.primary,
          )
        }
        if (ayahRange.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = ayahRange,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Text(
        text = fullText,
        style = MaterialTheme.typography.bodyLarge.copy(
          fontFamily = fontFamily,
          fontSize = fontSizeSp.sp,
          lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
        ),
        textAlign = TextAlign.Start,
      )

      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "العبرة والفائدة المستخلصة:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = lesson,
            style = MaterialTheme.typography.bodyMedium.copy(
              fontFamily = fontFamily,
              lineHeight = 25.sp,
            ),
          )
        }
      }

      Text(
        text = "المصدر: $source",
        style = MaterialTheme.typography.labelMedium,
        color = goldAccent,
      )

      CopyShareActionsRow(onCopy = onCopy, onShare = onShare)
    }
  }
}

@Composable
private fun CopyShareActionsRow(
  onCopy: () -> Unit,
  onShare: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
  ) {
    TextButton(onClick = onCopy) {
      Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text("نسخ")
    }
    OutlinedButton(onClick = onShare) {
      Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text("مشاركة")
    }
  }
}

private fun copyTextToClipboard(context: Context, text: String) {
  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
  cm.setPrimaryClip(ClipData.newPlainText("فوائد السورة", text))
  Toast.makeText(context, "تم نسخ النص إلى الحافظة", Toast.LENGTH_SHORT).show()
}

private fun sharePlainText(context: Context, text: String, subject: String) {
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, subject)
    putExtra(Intent.EXTRA_TEXT, "$text\n\n— من تطبيق محمد ﷺ")
  }
  context.startActivity(Intent.createChooser(intent, "مشاركة عبر"))
}
