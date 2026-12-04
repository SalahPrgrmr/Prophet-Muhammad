package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.seed.QuranMetaSeedData
import com.example.viewmodel.QuranViewMode
import com.example.viewmodel.SettingsViewModel

@Composable
fun SettingsReadingSubScreen(
  viewModel: SettingsViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  var showTafsirDialog by remember { mutableStateOf(false) }

  val folderPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocumentTree(),
  ) { uri: Uri? ->
    if (uri != null) {
      try {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
      } catch (_: Exception) {
      }
      viewModel.setCustomDownloadTreeUri(uri.toString())
      Toast.makeText(context, "تم تعيين مجلد الحفظ داخل Prophet-Mohammed بنجاح", Toast.LENGTH_SHORT).show()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingsSubScreenHeader(
      title = "القراءة والمصحف",
      subtitle = "نمط عرض المصحف، التفسير الافتراضي، التشكيل، ومجلد التلاوات",
      onBack = onBack,
    )

    SettingsCardGroup(title = "تفضيلات المصحف والتفسير") {
      Text("نمط عرض المصحف الافتراضي:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        QuranViewMode.entries.forEach { mode ->
          FilterChip(
            selected = settings.defaultQuranViewMode == mode.name,
            onClick = { viewModel.setDefaultQuranViewMode(mode.name) },
            label = { Text(mode.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            modifier = Modifier.weight(1f).testTag("settings_quran_mode_${mode.name}"),
          )
        }
      }

      val defaultTafsir = QuranMetaSeedData.tafsirs.firstOrNull { it.id == settings.selectedTafsirId }
      OutlinedButton(
        onClick = { showTafsirDialog = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_tafsir_picker_btn"),
      ) {
        Text("التفسير الافتراضي: ${defaultTafsir?.nameAr ?: settings.selectedTafsirId}")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("عرض مضغوط للقوائم", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = settings.compactReadingMode, onCheckedChange = viewModel::setCompactMode)
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("إبقاء الشاشة مضاءة أثناء القراءة", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = settings.keepScreenOn,
          onCheckedChange = viewModel::setKeepScreenOn,
          modifier = Modifier.testTag("keep_screen_on_switch"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text("إظهار التشكيل في التفاسير والشروح", style = MaterialTheme.typography.bodyMedium)
          Text(
            text = "القرآن الكريم والأحاديث النبوية يحتفظان بالتشكيل افتراضياً دائماً.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.showDiacriticsInExplanations,
          onCheckedChange = viewModel::setShowDiacriticsInExplanations,
          modifier = Modifier.testTag("diacritics_explanations_switch"),
        )
      }
    }

    SettingsCardGroup(title = "مجلد حفظ السور الصوتية (Prophet-Mohammed)") {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = if (settings.customDownloadTreeUri.isNotBlank()) {
              "مجلد مخصص مختار (مع مجلدات Prophet-Mohammed/<القارئ>/<الجودة>kbps)"
            } else {
              "المجلد الافتراضي المنظّم: Music/Prophet-Mohammed/<القارئ>/<الجودة>kbps (لا يتطلب أذونات تخزين)"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { folderPickerLauncher.launch(null) },
          modifier = Modifier.weight(1f).testTag("settings_pick_download_folder_btn"),
        ) {
          Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("اختيار مجلد حفظ")
        }
        if (settings.customDownloadTreeUri.isNotBlank()) {
          OutlinedButton(
            onClick = { viewModel.setCustomDownloadTreeUri("") },
            modifier = Modifier.testTag("settings_reset_download_folder_btn"),
          ) {
            Text("الافتراضي")
          }
        }
      }
    }

    Spacer(Modifier.height(16.dp))
  }

  if (showTafsirDialog) {
    AlertDialog(
      onDismissRequest = { showTafsirDialog = false },
      title = { Text("اختر التفسير الافتراضي (${QuranMetaSeedData.tafsirs.size} تفاسير)") },
      text = {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(QuranMetaSeedData.tafsirs, key = { it.id }) { tafsir ->
            val isSelected = tafsir.id == settings.selectedTafsirId
            Surface(
              modifier = Modifier.fillMaxWidth().clickable {
                showTafsirDialog = false
                viewModel.setDefaultTafsir(tafsir.id)
              },
              color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = tafsir.nameAr,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${tafsir.schoolAr} • ${tafsir.authorAr}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showTafsirDialog = false }) { Text("إغلاق") } },
    )
  }
}
