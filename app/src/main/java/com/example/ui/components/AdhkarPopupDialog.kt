package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.seed.DhikrItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors

/**
 * Centered translucent Popup Dialog for Daily Adhkar reminders.
 * Displays over a semi-transparent backdrop so the underlying app stays softly visible.
 */
@Composable
fun AdhkarPopupDialog(
  dhikr: DhikrItem,
  onMarkRead: () -> Unit,
  onIgnore: () -> Unit,
  onClose: () -> Unit,
  onListen: () -> Unit,
) {
  val extra = LocalIslamicColors.current

  Dialog(
    onDismissRequest = onClose,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = false,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.36f))
        .padding(horizontal = 20.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .widthIn(max = 500.dp)
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("adhkar_popup_dialog"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.91f),
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.5.dp, extra.goldAccent.copy(alpha = 0.72f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = extra.goldAccent,
                modifier = Modifier.size(20.dp),
              )
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = dhikr.category.labelAr,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onListen,
                modifier = Modifier.size(40.dp).testTag("adhkar_popup_listen_btn"),
              ) {
                Icon(Icons.Default.VolumeUp, contentDescription = "استماع للذكر", tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp).testTag("adhkar_popup_close_icon"),
              ) {
                Icon(Icons.Default.Close, contentDescription = "إغلاق")
              }
            }
          }

          Text(
            text = dhikr.titleAr,
            style = MaterialTheme.typography.titleLarge.copy(
              fontFamily = AmiriFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.primary,
          )

          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = dhikr.textAr,
              style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = AmiriFontFamily,
                fontSize = 20.sp,
                lineHeight = 34.sp,
              ),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(16.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "التكرار: ${dhikr.repeatCount}×",
              style = MaterialTheme.typography.labelLarge,
              color = extra.goldAccent,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = dhikr.referenceAr,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (dhikr.virtueAr.isNotBlank()) {
            Text(
              text = "الفضل: ${dhikr.virtueAr}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(Modifier.height(2.dp))

          // Action buttons: قرأته • تجاهل • إغلاق
          Button(
            onClick = onMarkRead,
            modifier = Modifier.fillMaxWidth().testTag("adhkar_popup_read_btn"),
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("قرأته (تسجيل الإنجاز)")
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onIgnore,
              modifier = Modifier.weight(1f).testTag("adhkar_popup_ignore_btn"),
            ) {
              Text("تجاهل")
            }
            TextButton(
              onClick = onClose,
              modifier = Modifier.weight(1f).testTag("adhkar_popup_close_btn"),
            ) {
              Text("إغلاق")
            }
          }
        }
      }
    }
  }
}
