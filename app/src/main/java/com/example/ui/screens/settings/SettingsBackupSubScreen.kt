package com.example.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsBackupSubScreen(
  viewModel: SettingsViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showClearCacheConfirm by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  val exportBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        try {
          val json = viewModel.exportBackupJson()
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          }
          statusMessage = "تم حفظ النسخة الاحتياطية بنجاح (المفضلة، الملاحظات، والعبادات)."
          Toast.makeText(context, "تم تصدير النسخة الاحتياطية بنجاح", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
          statusMessage = "تعذر تصدير النسخة الاحتياطية: ${e.message ?: "خطأ غير متوقع"}"
        }
      }
    }
  }

  val importBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        try {
          val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("ملف فارغ")
          val res = viewModel.importBackupJson(json)
          res.fold(
            onSuccess = { count ->
              statusMessage = "تمت استعادة النسخة الاحتياطية بنجاح ($count سجل محفوظ)."
              Toast.makeText(context, "تمت الاستعادة بنجاح", Toast.LENGTH_SHORT).show()
            },
            onFailure = { err ->
              statusMessage = "ملف النسخة الاحتياطية غير صالح: ${err.message}"
            },
          )
        } catch (e: Exception) {
          statusMessage = "تعذر قراءة الملف: ${e.message ?: "خطأ غير متوقع"}"
        }
      }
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
      title = "البيانات والنسخ الاحتياطي",
      subtitle = "النسخ الاحتياطي المحلي JSON، مسح الكاش الشبكي، واستعادة الإعدادات",
      onBack = onBack,
    )

    statusMessage?.let { msg ->
      androidx.compose.material3.Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = msg,
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    SettingsCardGroup(title = "النسخ الاحتياطي المحلي (JSON)") {
      Text(
        text = "احفظ نسخة محلية من مفضلاتك وملاحظاتك وسجل الصلوات والأذكار والأوراد لاستعادتها في أي وقت بدون حساب أو سحابة.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = { exportBackupLauncher.launch("prophet_muhammad_backup.json") },
        modifier = Modifier.fillMaxWidth().testTag("backup_export_btn"),
      ) {
        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("تصدير نسخة احتياطية (JSON)")
      }
      OutlinedButton(
        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        modifier = Modifier.fillMaxWidth().testTag("backup_import_btn"),
      ) {
        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("استعادة من نسخة احتياطية")
      }
    }

    SettingsCardGroup(title = "إدارة التخزين المؤقت") {
      Text(
        text = "يمسح نصوص القرآن والتفاسير والأحاديث المخزنة مؤقتاً من الشبكة لتحرير المساحة، دون المساس بالمفضلة أو الملاحظات أو سجل عباداتك.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = { showClearCacheConfirm = true },
        modifier = Modifier.fillMaxWidth().testTag("backup_clear_cache_btn"),
      ) {
        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("مسح التخزين المؤقت للبيانات الشبكية")
      }
    }

    SettingsCardGroup(title = "إعادة ضبط التفضيلات") {
      OutlinedButton(
        onClick = { showResetConfirm = true },
        modifier = Modifier.fillMaxWidth().testTag("settings_reset_defaults_btn"),
      ) {
        Icon(Icons.Default.RestartAlt, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("استعادة الإعدادات الافتراضية")
      }
    }

    Spacer(Modifier.height(16.dp))
  }

  if (showClearCacheConfirm) {
    AlertDialog(
      onDismissRequest = { showClearCacheConfirm = false },
      title = { Text("مسح التخزين المؤقت") },
      text = { Text("سيتم حذف الكاش الشبكي للآيات والتفاسير والأحاديث فقط، وستبقى مفضلاتك وملاحظاتك وسجل العبادات محفوظة.") },
      confirmButton = {
        Button(onClick = {
          showClearCacheConfirm = false
          scope.launch {
            viewModel.clearNetworkCache()
            statusMessage = "تم مسح التخزين المؤقت بنجاح دون المساس بسجلاتك."
            Toast.makeText(context, "تم مسح التخزين المؤقت", Toast.LENGTH_SHORT).show()
          }
        }) { Text("تأكيد") }
      },
      dismissButton = { TextButton(onClick = { showClearCacheConfirm = false }) { Text("إلغاء") } },
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("استعادة الإعدادات الافتراضية") },
      text = { Text("سيتم إرجاع الخط والحجم والمظهر وإعدادات المشغل والتذكيرات للوضع الافتراضي مع الحفاظ على مفضلاتك وسجل العبادات.") },
      confirmButton = {
        Button(onClick = {
          showResetConfirm = false
          viewModel.resetAllPreferences()
          statusMessage = "تمت استعادة الإعدادات الافتراضية بنجاح."
          Toast.makeText(context, "تمت استعادة الإعدادات الافتراضية", Toast.LENGTH_SHORT).show()
        }) { Text("تأكيد") }
      },
      dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") } },
    )
  }
}
