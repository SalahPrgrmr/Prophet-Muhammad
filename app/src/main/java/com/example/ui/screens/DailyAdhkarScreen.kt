package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.AdhkarCategory
import com.example.data.seed.AdhkarSeedData
import com.example.data.seed.DhikrItem
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.viewmodel.IbadatViewModel

@Composable
fun DailyAdhkarScreen(
  ibadatViewModel: IbadatViewModel,
  onPreviewPopup: (DhikrItem) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val extra = LocalIslamicColors.current
  val stats by ibadatViewModel.dashboardStats.collectAsStateWithLifecycle()
  val settings by ibadatViewModel.settings.collectAsStateWithLifecycle()
  val ttsState by ibadatViewModel.ttsState.collectAsStateWithLifecycle()

  var selectedCategory by remember { mutableStateOf(AdhkarCategory.ALL) }
  var essentialOnly by remember(settings.adhkarEssentialOnly) {
    mutableStateOf(settings.adhkarEssentialOnly)
  }
  val tasbihCounts = remember { mutableStateMapOf<String, Int>() }
  val completedTodayIds = remember { mutableStateMapOf<String, Boolean>() }

  val filteredItems = remember(selectedCategory, essentialOnly) {
    AdhkarSeedData.filterAdhkar(selectedCategory, essentialOnly)
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Compact Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("adhkar_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
        }
        Column {
          Text(
            text = "الأذكار اليومية",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "أُنجز اليوم: ${stats.today.adhkarCompletedCount} ذكراً • ${filteredItems.size} ذكراً متاحاً",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      AssistChip(
        onClick = {
          onPreviewPopup(AdhkarSeedData.pickPopupDhikr(essentialOnly))
        },
        leadingIcon = { Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text("نافذة التذكير") },
        modifier = Modifier.testTag("adhkar_preview_popup_chip"),
      )
    }

    // Categories Filter
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(AdhkarCategory.entries) { cat ->
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text(cat.labelAr) },
          modifier = Modifier.testTag("adhkar_cat_${cat.name}"),
        )
      }
    }

    // Essential-only quick toggle
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "عرض الأذكار الأساسية فقط",
        style = MaterialTheme.typography.bodyMedium,
      )
      Switch(
        checked = essentialOnly,
        onCheckedChange = { essentialOnly = it },
        modifier = Modifier.testTag("adhkar_essential_switch"),
      )
    }

    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(filteredItems, key = { it.id }) { item ->
        val count = tasbihCounts[item.id] ?: 0
        val isCompleted = completedTodayIds[item.id] == true || count >= item.repeatCount
        val ttsId = "dhikr_${item.id}"
        val isSpeakingThis = ttsState.isSpeaking && ttsState.activeId == ttsId
        val isLoadingThis = ttsState.isLoadingAudio && ttsState.activeId == ttsId

        ArabesqueCardFrame(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${item.id}"),
          containerColor = MaterialTheme.colorScheme.surface,
          borderColor = if (isCompleted) MaterialTheme.colorScheme.primary else extra.goldAccent.copy(alpha = 0.55f),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                  text = item.category.labelAr,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isEssential) {
                  Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = "أساسي",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                  Spacer(Modifier.width(4.dp))
                }
                IconButton(
                  onClick = {
                    ibadatViewModel.ttsManager.speakOrToggle(
                      id = ttsId,
                      text = item.textAr,
                      title = item.titleAr,
                    )
                  },
                ) {
                  when {
                    isLoadingThis -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    isSpeakingThis -> Icon(Icons.Default.Stop, contentDescription = "إيقاف القراءة", tint = MaterialTheme.colorScheme.error)
                    else -> Icon(Icons.Default.VolumeUp, contentDescription = "استماع", tint = MaterialTheme.colorScheme.primary)
                  }
                }
              }
            }

            Text(
              text = item.titleAr,
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )

            Text(
              text = item.textAr,
              style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = settings.fontChoice.fontFamily,
                fontSize = settings.fontSizeSp.sp,
                lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
              ),
              textAlign = TextAlign.Start,
            )

            Text(
              text = "${item.virtueAr} (${item.referenceAr})",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LinearProgressIndicator(
              progress = { (count.toFloat() / item.repeatCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = {
                  val next = (count + 1).coerceAtMost(item.repeatCount)
                  tasbihCounts[item.id] = next
                  if (next >= item.repeatCount && completedTodayIds[item.id] != true) {
                    completedTodayIds[item.id] = true
                    ibadatViewModel.markDhikrRead(item)
                  }
                },
                modifier = Modifier.weight(1f),
              ) {
                Text("تكرار: $count / ${item.repeatCount}")
              }

              if (count > 0) {
                IconButton(onClick = { tasbihCounts[item.id] = 0 }) {
                  Icon(Icons.Default.Refresh, contentDescription = "إعادة العداد")
                }
              }

              Button(
                onClick = {
                  tasbihCounts[item.id] = item.repeatCount
                  if (completedTodayIds[item.id] != true) {
                    completedTodayIds[item.id] = true
                    ibadatViewModel.markDhikrRead(item)
                    Toast.makeText(context, "تقبل الله، تم تسجيل إنجاز الذكر", Toast.LENGTH_SHORT).show()
                  }
                },
                modifier = Modifier.weight(1f).testTag("dhikr_read_btn_${item.id}"),
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isCompleted) "تمت القراءة" else "قرأته")
              }
            }
          }
        }
      }
    }
  }
}
