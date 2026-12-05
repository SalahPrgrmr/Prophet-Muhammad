package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimatedSacredMandala
import com.example.ui.components.ArabesqueCardFrame
import com.example.ui.components.IslamicIconBadge
import com.example.ui.components.IslamicIconKind
import com.example.ui.components.ShareCardGenerator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

private data class DhikrPreset(
  val titleAr: String,
  val virtueAr: String,
)

private val DhikrPresets = listOf(
  DhikrPreset("سُبْحَانَ اللَّهِ", "تُكتب لك ألف حسنة أو تُحط عنك ألف خطيئة"),
  DhikrPreset("الْحَمْدُ لِلَّهِ", "الحمد لله تملأ الميزان"),
  DhikrPreset("اللَّهُ أَكْبَرُ", "أحب الكلام إلى الله: سبحان الله والحمد لله ولا إله إلا الله والله أكبر"),
  DhikrPreset("أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", "طوبى لمن وجد في صحيفته استغفاراً كثيراً"),
  DhikrPreset("اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "من صلى عليّ صلاة صلى الله عليه بها عشراً"),
  DhikrPreset("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "كلمتان خفيفتان على اللسان ثقيلتان في الميزان"),
  DhikrPreset("لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "كنز من كنوز الجنة"),
  DhikrPreset("لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "دعوة ذي النون؛ لم يدعُ بها مسلم في شيء إلا استجاب الله له"),
)

@Composable
fun MisbahaScreen(
  settingsViewModel: SettingsViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
  val extra = LocalIslamicColors.current
  val haptic = LocalHapticFeedback.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val selectedPreset = DhikrPresets.getOrElse(settings.misbahaPresetIndex) { DhikrPresets.first() }
  val target = settings.misbahaTarget.coerceAtLeast(1)
  val progress = (settings.misbahaSessionCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
    label = "misbahaArc",
  )

  val pulseScale = remember { Animatable(1f) }
  val rippleRadius = remember { Animatable(0f) }
  var showMilestoneBurst by remember { mutableStateOf(false) }

  LaunchedEffect(settings.misbahaSessionCount) {
    if (settings.misbahaSessionCount > 0 && settings.misbahaSessionCount % target == 0) {
      showMilestoneBurst = true
      kotlinx.coroutines.delay(1400L)
      showMilestoneBurst = false
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(bottom = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("misbaha_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
        }
        Column {
          Text(
            text = "المسبحة النورانية التفاعلية",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "إجمالي التسبيحات المحفوظة: ${settings.misbahaTotalCount}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Row {
        IconButton(
          onClick = {
            ShareCardGenerator.shareRichCard(
              context = context,
              title = "ذكر من المسبحة النورانية",
              body = selectedPreset.titleAr,
              tafsirOrExplanation = "${selectedPreset.virtueAr} (تسبيحات الجلسة: ${settings.misbahaSessionCount})",
              reference = "حصن المسلم والأذكار النبوية",
            )
          },
          modifier = Modifier.testTag("misbaha_share_button"),
        ) {
          Icon(Icons.Default.Share, contentDescription = "مشاركة الذكر", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(
          onClick = {
            settingsViewModel.resetMisbahaSession()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          },
          modifier = Modifier.testTag("misbaha_reset_button"),
        ) {
          Icon(Icons.Default.RestartAlt, contentDescription = "تصفير الجلسة")
        }
      }
    }

    // Dhikr Presets Carousel
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      itemsIndexed(DhikrPresets) { idx, preset ->
        FilterChip(
          selected = settings.misbahaPresetIndex == idx,
          onClick = { settingsViewModel.selectMisbahaPreset(idx) },
          label = { Text(preset.titleAr, maxLines = 1) },
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    // Active Dhikr Ornamented Card
    ArabesqueCardFrame(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      containerColor = MaterialTheme.colorScheme.surface,
      borderColor = extra.goldAccent,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = selectedPreset.titleAr,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = AmiriFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = selectedPreset.virtueAr,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(Modifier.height(16.dp))

    // Target Count Chips (33 / 99 / 100 / 1000)
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
      listOf(33, 99, 100, 1000).forEach { goal ->
        FilterChip(
          selected = settings.misbahaTarget == goal,
          onClick = { settingsViewModel.setMisbahaTarget(goal) },
          label = { Text("الهدف: $goal") },
        )
      }
    }

    Spacer(Modifier.height(18.dp))

    // Luminous Interactive Mandala Tasbih Button
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = extra.goldAccent
    val skyGlow = extra.skyGlow

    Box(
      modifier = Modifier
        .size(270.dp)
        .testTag("misbaha_tap_circle")
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {
          val nextSession = settings.misbahaSessionCount + 1
          val nextTotal = settings.misbahaTotalCount + 1
          settingsViewModel.recordMisbahaTap(nextSession, nextTotal)
          if (nextSession % target == 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          scope.launch {
            pulseScale.snapTo(0.92f)
            pulseScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
          }
          scope.launch {
            rippleRadius.snapTo(0.35f)
            rippleRadius.animateTo(1f, tween(durationMillis = 480))
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      AnimatedSacredMandala(
        modifier = Modifier.fillMaxSize(),
        primaryColor = primaryColor,
        goldColor = goldColor,
        speedMillis = 22000,
      )

      // Expanding light ripple & progress ring
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.41f

        if (rippleRadius.value in 0.36f..0.99f) {
          drawCircle(
            color = skyGlow.copy(alpha = (1f - rippleRadius.value) * 0.65f),
            radius = outerR * (0.65f + rippleRadius.value * 0.45f),
            center = center,
            style = Stroke(width = 3.dp.toPx()),
          )
        }

        // Background progress track
        drawCircle(
          color = primaryColor.copy(alpha = 0.14f),
          radius = outerR,
          center = center,
          style = Stroke(width = 10.dp.toPx()),
        )

        // Luminous progress arc
        drawArc(
          brush = Brush.sweepGradient(listOf(primaryColor, skyGlow, goldColor, primaryColor)),
          startAngle = -90f,
          sweepAngle = animatedProgress * 360f,
          useCenter = false,
          topLeft = Offset(center.x - outerR, center.y - outerR),
          size = androidx.compose.ui.geometry.Size(outerR * 2, outerR * 2),
          style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      // Inner luminous sky-blue medallion
      Box(
        modifier = Modifier
          .size(164.dp)
          .scale(pulseScale.value)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.primary,
              )
            )
          ),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "${settings.misbahaSessionCount}",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "من $target",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.88f),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "اضغط للتسبيح",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFCE7A2),
          )
        }
      }
    }

    if (showMilestoneBurst) {
      Spacer(Modifier.height(10.dp))
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(14.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IslamicIconBadge(
            kind = IslamicIconKind.STAR,
            tint = extra.goldAccent,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "ما شاء الله! أتممت $target تسبيحة، تقبل الله منك.",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }

    Spacer(Modifier.height(16.dp))
    Card(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "إحصائيات الذكر",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("الجولات المكتملة الآن:", style = MaterialTheme.typography.bodyMedium)
          Text("${settings.misbahaSessionCount / target}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("الرصيد التراكمي الكلي:", style = MaterialTheme.typography.bodyMedium)
          Text("${settings.misbahaTotalCount} ذكراً", fontWeight = FontWeight.Bold, color = extra.goldAccent)
        }
      }
    }
  }
}
