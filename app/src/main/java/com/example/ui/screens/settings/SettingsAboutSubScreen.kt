package com.example.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.viewmodel.SettingsViewModel

@Composable
fun SettingsAboutSubScreen(
  viewModel: SettingsViewModel,
  onOpenLegalGuide: (Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  var permRefreshTick by remember { mutableIntStateOf(0) }

  val allRuntimePermsLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    permRefreshTick++
    viewModel.markPermissionsPromptShown()
    val anyGranted = results.values.any { it }
    Toast.makeText(
      context,
      if (anyGranted) "تم تحديث حالة أذونات التطبيق" else "يمكنك تعديل الأذونات في أي وقت من إعدادات النظام",
      Toast.LENGTH_SHORT,
    ).show()
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingsSubScreenHeader(
      title = "عن التطبيق والأذونات",
      subtitle = "المصادر المعتمدة، الدليل والإرشادات، وحالة أذونات النظام",
      onBack = onBack,
    )

    SettingsCardGroup(title = "الأذونات الأساسية للتطبيق") {
      val notifGranted = remember(permRefreshTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
      }
      val locationGranted = remember(permRefreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
          ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = if (notifGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
          contentDescription = null,
          tint = if (notifGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "إشعارات التذكير والأذان والمشغل بالخلفية: ${if (notifGranted) "مفعّلة" else "تحتاج إذناً"}",
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = if (locationGranted) Icons.Default.LocationOn else Icons.Default.Warning,
          contentDescription = null,
          tint = if (locationGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "الموقع الجغرافي للصلاة والقبلة: ${if (locationGranted) "مفعّل" else "يستخدم المدينة المختارة"}",
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Button(
        onClick = {
          val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              add(Manifest.permission.POST_NOTIFICATIONS)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
          }.toTypedArray()
          allRuntimePermsLauncher.launch(perms)
        },
        modifier = Modifier.fillMaxWidth().testTag("settings_request_permissions_btn"),
      ) {
        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("منح الأذونات المطلوبة للتطبيق")
      }
    }

    SettingsCardGroup(title = "الإرشادات والخصوصية وحقوق المستخدم") {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onOpenLegalGuide(0) },
          modifier = Modifier.weight(1f).testTag("settings_open_guide_btn"),
        ) {
          Icon(Icons.Default.MenuBook, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الإرشادات")
        }
        OutlinedButton(
          onClick = { onOpenLegalGuide(1) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.Gavel, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الشروط")
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onOpenLegalGuide(2) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.PrivacyTip, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الخصوصية")
        }
        OutlinedButton(
          onClick = { onOpenLegalGuide(3) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.VerifiedUser, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("الحقوق")
        }
      }
    }

    SettingsCardGroup(title = "عن التطبيق والمصادر المعتمدة") {
      Text("تطبيق «محمد ﷺ» — الإصدار الموسّع 2.0", style = MaterialTheme.typography.titleMedium)
      Text(
        text = "المصادر المعتمدة: القرآن الكريم (AlQuran.Cloud)، الكتب الستة والأربعون النووية وموطأ مالك بترجماتها العربية العلمية الأصيلة، تفاسير أهل السنة بمختلف مناهجها (ابن كثير، الطبري، القرطبي، السعدي، البغوي، الوسيط، الجلالين، الميسر)، حصن المسلم والأذكار، والرحيق المختوم.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(Modifier.height(16.dp))
  }
}
