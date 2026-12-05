package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicColors
import com.example.ui.theme.ScheherazadeFontFamily
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArabesqueCardFrame(
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  borderColor: Color = LocalIslamicColors.current.goldAccent,
  animatedGlow: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val skyColor = MaterialTheme.colorScheme.primary
  val extra = LocalIslamicColors.current
  val shimmerAlpha = if (animatedGlow) {
    val transition = rememberInfiniteTransition(label = "arabesqueShimmer")
    val value by transition.animateFloat(
      initialValue = 0.50f,
      targetValue = 0.92f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "shimmerAlpha",
    )
    value
  } else 0.72f

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .background(containerColor),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val inset = 5.dp.toPx()
      val innerInset = 11.dp.toPx()
      val cornerSize = 18.dp.toPx()

      // Subtle luminous radial wash in top corners
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(extra.skyGlow.copy(alpha = 0.14f), Color.Transparent),
          center = Offset(size.width * 0.85f, size.height * 0.12f),
          radius = size.minDimension * 0.55f,
        ),
        radius = size.minDimension * 0.55f,
        center = Offset(size.width * 0.85f, size.height * 0.12f),
      )

      // Outer gold arabesque frame
      drawRoundRect(
        brush = Brush.linearGradient(
          listOf(
            borderColor.copy(alpha = shimmerAlpha),
            skyColor.copy(alpha = shimmerAlpha * 0.75f),
            borderColor.copy(alpha = shimmerAlpha),
          )
        ),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        style = Stroke(width = 1.9.dp.toPx()),
      )

      // Inner delicate sky-blue geometric frame
      drawRoundRect(
        color = skyColor.copy(alpha = 0.42f),
        topLeft = Offset(innerInset, innerInset),
        size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
      )

      // Top & bottom midpoint diamond ornaments
      val midX = size.width / 2f
      drawDiamondMotif(Offset(midX, inset), 5.5.dp.toPx(), borderColor)
      drawDiamondMotif(Offset(midX, size.height - inset), 5.5.dp.toPx(), borderColor)

      // Four-corner 8-pointed Rub el Hizb rosettes
      val corners = listOf(
        Offset(innerInset + 3.dp.toPx(), innerInset + 3.dp.toPx()),
        Offset(size.width - innerInset - 3.dp.toPx(), innerInset + 3.dp.toPx()),
        Offset(innerInset + 3.dp.toPx(), size.height - innerInset - 3.dp.toPx()),
        Offset(size.width - innerInset - 3.dp.toPx(), size.height - innerInset - 3.dp.toPx()),
      )
      corners.forEach { center ->
        drawRubElHizb(
          center = center,
          radius = cornerSize * 0.45f,
          outerColor = borderColor.copy(alpha = 0.85f),
          innerColor = skyColor.copy(alpha = 0.75f),
        )
      }
    }
    Box(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
      content = content,
    )
  }
}

fun DrawScope.drawRubElHizb(
  center: Offset,
  radius: Float,
  outerColor: Color,
  innerColor: Color,
) {
  rotate(0f, pivot = center) {
    drawRect(
      color = outerColor,
      topLeft = Offset(center.x - radius * 0.7f, center.y - radius * 0.7f),
      size = Size(radius * 1.4f, radius * 1.4f),
      style = Stroke(width = 1.2.dp.toPx()),
    )
  }
  rotate(45f, pivot = center) {
    drawRect(
      color = outerColor,
      topLeft = Offset(center.x - radius * 0.7f, center.y - radius * 0.7f),
      size = Size(radius * 1.4f, radius * 1.4f),
      style = Stroke(width = 1.2.dp.toPx()),
    )
  }
  drawCircle(color = innerColor, radius = radius * 0.25f, center = center)
}

private fun DrawScope.drawDiamondMotif(center: Offset, r: Float, color: Color) {
  val path = Path().apply {
    moveTo(center.x, center.y - r)
    lineTo(center.x + r, center.y)
    lineTo(center.x, center.y + r)
    lineTo(center.x - r, center.y)
    close()
  }
  drawPath(path = path, color = color)
}

private fun DrawScope.drawIslamicStar(
  center: Offset,
  radius: Float,
  color: Color,
) {
  val path = Path()
  val points = 8
  for (i in 0 until points * 2) {
    val angle = Math.PI * i / points
    val r = if (i % 2 == 0) radius else radius * 0.44f
    val x = center.x + (r * cos(angle)).toFloat()
    val y = center.y + (r * sin(angle)).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
  }
  path.close()
  drawPath(path = path, color = color)
}

@Composable
fun AnimatedSacredMandala(
  modifier: Modifier = Modifier,
  primaryColor: Color = MaterialTheme.colorScheme.primary,
  goldColor: Color = LocalIslamicColors.current.goldAccent,
  speedMillis: Int = 24000,
) {
  val transition = rememberInfiniteTransition(label = "mandala")
  val angle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = speedMillis, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "mandalaRotation",
  )

  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = size.minDimension * 0.46f
    val center = Offset(cx, cy)

    rotate(angle, pivot = center) {
      drawCircle(
        color = primaryColor.copy(alpha = 0.24f),
        radius = radius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx()),
      )
      for (i in 0 until 12) {
        val a = (i * 30.0) * Math.PI / 180.0
        val petalCenter = Offset(
          cx + (radius * 0.62f * cos(a)).toFloat(),
          cy + (radius * 0.62f * sin(a)).toFloat(),
        )
        drawCircle(
          color = primaryColor.copy(alpha = 0.20f),
          radius = radius * 0.34f,
          center = petalCenter,
          style = Stroke(width = 1.1.dp.toPx()),
        )
      }
      drawRubElHizb(center, radius * 0.72f, goldColor.copy(alpha = 0.65f), primaryColor.copy(alpha = 0.35f))
    }

    rotate(-angle * 0.7f, pivot = center) {
      drawIslamicStar(center, radius * 0.42f, goldColor.copy(alpha = 0.30f))
      drawCircle(
        color = goldColor.copy(alpha = 0.6f),
        radius = radius * 0.45f,
        center = center,
        style = Stroke(width = 1.2.dp.toPx()),
      )
    }
  }
}

@Composable
fun IslamicSectionDivider(
  modifier: Modifier = Modifier,
  color: Color = LocalIslamicColors.current.goldAccent,
) {
  val sky = MaterialTheme.colorScheme.primary
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(24.dp)
    ) {
      val midX = size.width / 2f
      val midY = size.height / 2f
      val lineGap = 24.dp.toPx()

      drawLine(
        brush = Brush.horizontalGradient(
          listOf(Color.Transparent, sky.copy(alpha = 0.55f), color.copy(alpha = 0.8f)),
          startX = 10.dp.toPx(),
          endX = midX - lineGap,
        ),
        start = Offset(10.dp.toPx(), midY),
        end = Offset(midX - lineGap, midY),
        strokeWidth = 1.4.dp.toPx(),
      )
      drawLine(
        brush = Brush.horizontalGradient(
          listOf(color.copy(alpha = 0.8f), sky.copy(alpha = 0.55f), Color.Transparent),
          startX = midX + lineGap,
          endX = size.width - 10.dp.toPx(),
        ),
        start = Offset(midX + lineGap, midY),
        end = Offset(size.width - 10.dp.toPx(), midY),
        strokeWidth = 1.4.dp.toPx(),
      )
      drawDiamondMotif(Offset(midX - lineGap + 4.dp.toPx(), midY), 3.dp.toPx(), sky.copy(alpha = 0.7f))
      drawDiamondMotif(Offset(midX + lineGap - 4.dp.toPx(), midY), 3.dp.toPx(), sky.copy(alpha = 0.7f))
      drawIslamicStar(
        center = Offset(midX, midY),
        radius = 8.dp.toPx(),
        color = color.copy(alpha = 0.92f),
      )
      drawCircle(
        color = sky.copy(alpha = 0.55f),
        radius = 11.dp.toPx(),
        center = Offset(midX, midY),
        style = Stroke(width = 1.2.dp.toPx()),
      )
    }
  }
}

@Composable
fun BasmalahHeader(
  revelationType: String,
  ayahCount: Int,
  showBasmalah: Boolean,
  compact: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val extra = LocalIslamicColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val goldColor = extra.goldAccent
  val verticalPad = if (compact) 6.dp else 8.dp

  Box(
    modifier = modifier
      .fillMaxWidth()
      .testTag("surah_compact_header")
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val outerInset = 2.dp.toPx()
      val innerInset = 5.dp.toPx()
      drawRoundRect(
        color = goldColor.copy(alpha = 0.85f),
        topLeft = Offset(outerInset, outerInset),
        size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx()),
      )
      drawRoundRect(
        color = primaryColor.copy(alpha = 0.40f),
        topLeft = Offset(innerInset, innerInset),
        size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
        style = Stroke(width = 0.8.dp.toPx()),
      )
      val midY = size.height / 2f
      val motifOffset = innerInset + 8.dp.toPx()
      drawRubElHizb(
        center = Offset(motifOffset, midY),
        radius = 4.6.dp.toPx(),
        outerColor = goldColor.copy(alpha = 0.85f),
        innerColor = primaryColor.copy(alpha = 0.75f),
      )
      drawRubElHizb(
        center = Offset(size.width - motifOffset, midY),
        radius = 4.6.dp.toPx(),
        outerColor = goldColor.copy(alpha = 0.85f),
        innerColor = primaryColor.copy(alpha = 0.75f),
      )
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = verticalPad),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "$revelationType • ${com.example.util.ArabicTextFormatter.toArabicDigits(ayahCount)} آية",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
      if (showBasmalah) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = ScheherazadeFontFamily,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun IslamicIconBadge(
  kind: IslamicIconKind,
  modifier: Modifier = Modifier,
  tint: Color = MaterialTheme.colorScheme.primary,
) {
  Canvas(modifier = modifier.size(30.dp)) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.8.dp.toPx())
    when (kind) {
      IslamicIconKind.MOSQUE -> {
        val dome = Path().apply {
          moveTo(w * 0.2f, h * 0.55f)
          cubicTo(w * 0.2f, h * 0.25f, w * 0.5f, h * 0.12f, w * 0.5f, h * 0.12f)
          cubicTo(w * 0.5f, h * 0.12f, w * 0.8f, h * 0.25f, w * 0.8f, h * 0.55f)
          close()
        }
        drawPath(dome, color = tint.copy(alpha = 0.22f))
        drawPath(dome, color = tint, style = stroke)
        drawRect(
          color = tint,
          topLeft = Offset(w * 0.16f, h * 0.55f),
          size = Size(w * 0.68f, h * 0.33f),
          style = stroke,
        )
        drawLine(
          color = tint,
          start = Offset(w * 0.5f, h * 0.04f),
          end = Offset(w * 0.5f, h * 0.12f),
          strokeWidth = 1.6.dp.toPx(),
        )
      }
      IslamicIconKind.MUSHAF -> {
        val leftPage = Path().apply {
          moveTo(w * 0.5f, h * 0.26f)
          lineTo(w * 0.14f, h * 0.2f)
          lineTo(w * 0.14f, h * 0.78f)
          lineTo(w * 0.5f, h * 0.84f)
          close()
        }
        val rightPage = Path().apply {
          moveTo(w * 0.5f, h * 0.26f)
          lineTo(w * 0.86f, h * 0.2f)
          lineTo(w * 0.86f, h * 0.78f)
          lineTo(w * 0.5f, h * 0.84f)
          close()
        }
        drawPath(leftPage, color = tint.copy(alpha = 0.16f))
        drawPath(rightPage, color = tint.copy(alpha = 0.16f))
        drawPath(leftPage, color = tint, style = stroke)
        drawPath(rightPage, color = tint, style = stroke)
      }
      IslamicIconKind.MISBAHA -> {
        val cx = w / 2f
        val cy = h * 0.52f
        val r = w * 0.30f
        for (i in 0 until 10) {
          val a = (2 * Math.PI * i / 10).toFloat()
          drawCircle(
            color = tint,
            radius = 2.1.dp.toPx(),
            center = Offset(cx + r * cos(a), cy + r * sin(a)),
          )
        }
        drawLine(
          color = tint,
          start = Offset(cx, cy - r),
          end = Offset(cx, h * 0.08f),
          strokeWidth = 2.dp.toPx(),
        )
      }
      IslamicIconKind.CRESCENT -> {
        drawCircle(color = tint, radius = w * 0.34f, center = Offset(w * 0.48f, h * 0.5f))
        drawCircle(
          color = Color.Transparent,
          radius = w * 0.28f,
          center = Offset(w * 0.60f, h * 0.44f),
        )
        drawIslamicStar(Offset(w * 0.72f, h * 0.32f), w * 0.12f, tint)
      }
      IslamicIconKind.STAR -> {
        drawRubElHizb(Offset(w / 2f, h / 2f), w * 0.36f, tint, tint.copy(alpha = 0.65f))
      }
    }
  }
}

enum class IslamicIconKind {
  MOSQUE, MUSHAF, MISBAHA, CRESCENT, STAR
}

object ShareCardGenerator {
  const val APP_DOWNLOAD_LINK = "https://Prophet.Muhammad.app"
  const val APP_DISPLAY_DOMAIN = "Prophet.Muhammad.app"
  const val APP_TAGLINE_AR = "رفيقك الإيماني الشامل للقرآن وتفاسيره والحديث والسيرة وأدعية المواقف."

  fun shareAsText(
    context: Context,
    title: String,
    body: String,
    reference: String,
    tafsirOrExplanation: String? = null,
  ) {
    val text = buildRichCaption(title, body, tafsirOrExplanation, reference)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة المحتوى"))
  }

  fun shareAsDecoratedCard(
    context: Context,
    title: String,
    body: String,
    reference: String,
  ) {
    shareRichCard(context, title, body, null, reference)
  }

  fun shareRichCard(
    context: Context,
    title: String,
    body: String,
    tafsirOrExplanation: String?,
    reference: String,
  ) {
    val width = 1440
    val height = 1800
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    // Luminous sky-ivory heritage gradient backdrop
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = android.graphics.LinearGradient(
        0f, 0f, width.toFloat(), height.toFloat(),
        intArrayOf(
          android.graphics.Color.parseColor("#F4FAFF"),
          android.graphics.Color.parseColor("#FFFFFF"),
          android.graphics.Color.parseColor("#E9F5FE"),
        ),
        null,
        android.graphics.Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#C59B27")
      style = Paint.Style.STROKE
      strokeWidth = 9f
    }
    val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#0284C7")
      style = Paint.Style.STROKE
      strokeWidth = 4.5f
    }
    val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#C59B27")
      style = Paint.Style.FILL
    }
    val skyTintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#E0F2FE")
      style = Paint.Style.FILL
    }
    val footerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#0369A1")
      style = Paint.Style.FILL
    }

    // Outer & inner arabesque borders
    canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 46f, 46f, goldPaint)
    canvas.drawRoundRect(RectF(76f, 76f, width - 76f, height - 76f), 32f, 32f, skyPaint)

    // Decorative corner medallions
    val corners = listOf(
      115f to 115f,
      (width - 115f) to 115f,
      115f to (height - 255f),
      (width - 115f) to (height - 255f),
    )
    corners.forEach { (cx, cy) ->
      canvas.drawCircle(cx, cy, 14f, goldFill)
      canvas.drawCircle(cx, cy, 24f, skyPaint)
    }

    val amiriTypeface: Typeface = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.DEFAULT

    // Title Pill Banner
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#0284C7")
      textSize = 60f
      typeface = Typeface.create(amiriTypeface, Typeface.BOLD)
    }
    val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, width - 260)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setLineSpacing(10f, 1.15f)
      .build()
    canvas.save()
    canvas.translate(130f, 130f)
    titleLayout.draw(canvas)
    canvas.restore()

    // Gold separator line under title
    val titleBottomY = 148f + titleLayout.height
    canvas.drawLine(260f, titleBottomY, width - 260f, titleBottomY, goldPaint)

    // Main Ayah / Hadith / Dua body
    val cleanBody = if (body.length > 520) body.take(516) + "..." else body
    val bodyFontSize = when {
      cleanBody.length > 320 -> 46f
      cleanBody.length > 180 -> 54f
      else -> 64f
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#0F1E2E")
      textSize = bodyFontSize
      typeface = amiriTypeface
    }
    val bodyLayout = StaticLayout.Builder.obtain(cleanBody, 0, cleanBody.length, bodyPaint, width - 240)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setLineSpacing(22f, 1.28f)
      .build()

    val hasTafsir = !tafsirOrExplanation.isNullOrBlank()
    val tafsirClean = tafsirOrExplanation?.trim()?.take(240)?.let {
      if ((tafsirOrExplanation.trim().length) > 240) "$it..." else it
    }.orEmpty()
    val tafsirPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#1E3A5F")
      textSize = 36f
      typeface = amiriTypeface
    }
    val tafsirLayout = if (hasTafsir) {
      val labelAndBody = "الفائدة والتفسير: $tafsirClean"
      StaticLayout.Builder.obtain(labelAndBody, 0, labelAndBody.length, tafsirPaint, width - 300)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(12f, 1.2f)
        .build()
    } else null

    val footerTopY = height - 305f
    val availableBodyBottom = if (tafsirLayout != null) {
      footerTopY - tafsirLayout.height - 150f
    } else {
      footerTopY - 100f
    }
    val availableSpan = (availableBodyBottom - (titleBottomY + 40f)).coerceAtLeast(220f)
    val bodyTopY = (titleBottomY + 40f + ((availableSpan - bodyLayout.height) / 2f)).coerceAtLeast(titleBottomY + 36f)

    canvas.save()
    canvas.translate(120f, bodyTopY)
    bodyLayout.draw(canvas)
    canvas.restore()

    // Concise Tafsir / Explanation highlight box
    if (tafsirLayout != null) {
      val boxTop = (bodyTopY + bodyLayout.height + 34f).coerceAtMost(footerTopY - tafsirLayout.height - 108f)
      val boxBottom = boxTop + tafsirLayout.height + 46f
      canvas.drawRoundRect(RectF(120f, boxTop, width - 120f, boxBottom), 26f, 26f, skyTintFill)
      canvas.drawRoundRect(RectF(120f, boxTop, width - 120f, boxBottom), 26f, 26f, skyPaint)
      canvas.save()
      canvas.translate(150f, boxTop + 22f)
      tafsirLayout.draw(canvas)
      canvas.restore()
    }

    // Reference Line
    val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#42586E")
      textSize = 34f
      typeface = Typeface.create(amiriTypeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("المصدر: $reference", width / 2f, footerTopY - 26f, refPaint)

    // Bottom Brand Footer Card (App Name + 1-line summary + Prophet.Muhammad.app)
    canvas.drawRoundRect(RectF(76f, footerTopY, width - 76f, height - 76f), 28f, 28f, footerFill)

    val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#FCE7A2")
      textSize = 42f
      typeface = Typeface.create(amiriTypeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("تطبيق محمد ﷺ", width / 2f, footerTopY + 62f, brandPaint)

    val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      textSize = 28f
      typeface = amiriTypeface
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText(APP_TAGLINE_AR, width / 2f, footerTopY + 114f, summaryPaint)

    val linkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.parseColor("#BAE6FD")
      textSize = 30f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("رابط التحميل: $APP_DISPLAY_DOMAIN", width / 2f, footerTopY + 168f, linkPaint)

    val cacheDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val outFile = File(cacheDir, "card_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, buildRichCaption(title, body, tafsirOrExplanation, reference))
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "مشاركة البطاقة والنص"))
  }

  private fun buildRichCaption(
    title: String,
    body: String,
    tafsirOrExplanation: String?,
    reference: String,
  ): String = buildString {
    appendLine("✨ $title")
    appendLine()
    appendLine(body)
    if (!tafsirOrExplanation.isNullOrBlank()) {
      appendLine()
      appendLine("📖 التفسير والفائدة: ${tafsirOrExplanation.trim()}")
    }
    appendLine()
    appendLine("📚 المصدر: $reference")
    appendLine("━━━━━━━━━━━━━━")
    appendLine("🕌 تطبيق محمد ﷺ")
    appendLine(APP_TAGLINE_AR)
    append("🔗 رابط التحميل: $APP_DOWNLOAD_LINK")
  }
}
