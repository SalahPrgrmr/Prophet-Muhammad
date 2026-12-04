package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BookmarkItemType
import com.example.data.seed.SeerahSeedData
import com.example.ui.components.ShareCardGenerator
import com.example.viewmodel.HomeAndSearchViewModel

@Composable
fun LegalAndGuideScreen(
  initialTab: Int = 0,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
  val tabs = listOf("الإرشادات", "الشروط والأحكام", "سياسة الخصوصية", "حقوق المستخدم")

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Column {
        Text("الإرشادات والخصوصية والحقوق", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text("دليل الاستخدام والشفافية الكاملة للمستخدم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
      tabs.forEachIndexed { idx, label ->
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = { Text(label) },
        )
      }
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (selectedTab) {
        0 -> {
          LegalSectionCard(
            title = "١. أدعية المواقف (٦٢ موقفاً شاملاً)",
            body = "استخدم شريط المشاعر أو اكتب حالتك (مثل: عند الضيق، طلب العلم، السفر، البلاء) للوصول للدعاء الصحيح من الكتاب والسنة، مع زر النطق الصوتي العربي الذي يعمل في الخلفية وربط كل موقف بأحداث السيرة النبوية والآيات.",
          )
          LegalSectionCard(
            title = "٢. المصحف والتفاسير الـ ٩ والقراء الـ ٢٤ والمشغل الدائم",
            body = "عند النقر على أي آية تفتح نافذة متعددة المناهج تضم ٩ تفاسير معتمدة مع إمكانية عرض كل التفاسير معاً أو المقارنة بين تفسيرين، إضافة إلى ٢٤ قارئاً وتكرار السورة والآيات والانتقال التلقائي للسورة التالية وعمل المشغل المصغر بالخلفية.",
          )
          LegalSectionCard(
            title = "٣. الحديث الشريف والبحث الشامل ومقارنة الرواة",
            body = "تصفح دواوين السنة الثمانية، أو استخدم البحث الشامل عبر الكتب الثمانية بدون تشكيل، أو انتقل لتبويب «الرواة والشروح والمقارنة» لاستعراض سلسلة النقل والمقارنة المباشرة بين الرواة والأئمة.",
          )
          LegalSectionCard(
            title = "٤. المشاركة الذكية والتذكيرات الإيمانية",
            body = "يمكنك مشاركة أي آية أو سورة أو حديث أو دعاء أو ورد يومي كبطاقة صورة عالية الدقة مرفقة بالتفسير المختصر والمصدر ورابط التطبيق، كما يمكنك تخصيص التذكيرات الإيمانية ووضع عدم الإزعاج من تبويب الإعدادات.",
          )
        }

        1 -> {
          LegalSectionCard(
            title = "الشروط والأحكام العامة",
            body = "١. الغرض التعليمي والدعوي: هذا التطبيق مرجع إسلامي مجاني بالكامل لتيسير قراءة القرآن والحديث والسيرة والأدعية الصحيحة.\n" +
              "٢. المصداقية العلمية: تم تحري نسبة الآيات والأحاديث والتفاسير لأصحابها ومصادرها الموثوقة، وعلى المستخدم الرجوع للعلماء المختصين في الفتاوى الشرعية الخاصة.\n" +
              "٣. الاستخدام السليم: يُحظر استغلال نصوص التطبيق أو مواده في أي سياق يسيء إلى المحتوى الديني أو القوانين المعمول بها.\n" +
              "٤. توفر الخدمات الشبكية: تعمل ميزات التلاوة وتنزيل السور والأبواب الحديثة عبر خوادم علمية عامة، بينما تظل بياناتك وتفضيلاتك محفوظة محلياً في أي وقت.",
          )
        }

        2 -> {
          LegalSectionCard(
            title = "سياسة الخصوصية وحماية البيانات",
            body = "• التخزين المحلي الكامل: تُحفظ جميع إشاراتك المرجعية وملاحظاتك الشخصية وتقدم الحفظ والورد اليومي ورصيد المسبحة وإعدادات الخط والمظهر محلياً على جهازك فقط عبر قاعدتي Room وDataStore.\n" +
              "• لا تسجيل دخول ولا تتبع: لا يطلب التطبيق إنشاء حساب، ولا يجمع أي بيانات شخصية، ولا يتضمن إعلانات أو حزم تتبع تسويقية.\n" +
              "• إذن الموقع الجغرافي والإشعارات (اختياريان): يُستخدم الموقع لحساب المواقيت والقبلة محلياً، وتُستخدم الإشعارات للتذكيرات الإيمانية والتحكم بتشغيل الصوت في الخلفية فقط.",
          )
        }

        3 -> {
          LegalSectionCard(
            title = "حقوق المستخدم والملكية الفكرية",
            body = "• حق التحكم الكامل: يحق لك حذف أي إشارة مرجعية أو ملاحظة أو سورة صوتية محملة أو إيقاف التذكيرات في أي لحظة عبر وضع عدم الإزعاج دون قيود.\n" +
              "• حق إتاحة المعرفة دون إعلانات: التطبيق خالٍ تماماً من النوافذ الإعلانية المزعجة لتهيئة جو إيماني هادئ للذكر والقراءة.\n" +
              "• حق التخصيص والوصول: يوفر التطبيق ١٠ خطوط عربية واضحة و١٠ درجات لحجم القراءة ومظهرين نهاريين ووضعاً ليلياً وفلتر إزالة الضوء الأزرق مراعاةً لكبار السن وضعاف البصر.\n" +
              "• شكر وتنويه بالمصادر: نصوص القرآن والتلاوات والتفاسير والأحاديث مستمدة من مشاريع علمية مفتوحة المصدر لخدمة كتاب الله وسنة نبيه ﷺ.",
          )
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun LegalSectionCard(title: String, body: String) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val lines = remember(body) {
    body.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
  }
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = primaryColor)
      lines.forEach { line ->
        val colonIndex = line.indexOf(':')
        val annotated = remember(line, primaryColor) {
          buildAnnotatedString {
            if (colonIndex in 1..48) {
              withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                append(line.substring(0, colonIndex + 1))
              }
              append(line.substring(colonIndex + 1))
            } else {
              append(line)
            }
          }
        }
        Text(
          text = annotated,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
          textAlign = TextAlign.Start,
        )
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
      content()
    }
  }
}

@Composable
fun BookmarksAndNotesScreen(
  viewModel: HomeAndSearchViewModel,
  onBack: () -> Unit,
  onOpenDua: (String) -> Unit,
  onOpenAyah: (Int, Int) -> Unit,
  onOpenSeerah: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val bookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
  val notes by viewModel.allNotes.collectAsStateWithLifecycle()
  var tab by remember { mutableIntStateOf(0) }

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Text("المفضلة والملاحظات الشخصية", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
    }

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("المفضلة (${bookmarks.size})") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الملاحظات (${notes.size})") })
    }

    if (tab == 0) {
      if (bookmarks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("لم تقم بحفظ أي إشارات مرجعية بعد.")
        }
      } else {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(bookmarks, key = { it.id }) { bm ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable {
                when (bm.itemType) {
                  BookmarkItemType.DUA.name -> onOpenDua(bm.itemKey)
                  BookmarkItemType.AYAH.name -> {
                    val parts = bm.itemKey.split(":")
                    onOpenAyah(parts.getOrNull(0)?.toIntOrNull() ?: 1, parts.getOrNull(1)?.toIntOrNull() ?: 1)
                  }
                  BookmarkItemType.SEERAH.name -> onOpenSeerah(bm.itemKey)
                }
              },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${bm.folderName} • ${bm.titleAr}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                  Text(bm.snippetAr, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                  Text(bm.referenceAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { viewModel.deleteBookmark(bm.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    } else {
      if (notes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("لا توجد ملاحظات شخصية بعد. انقر على أي آية أو حديث لإضافة ملاحظة.")
        }
      } else {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(notes, key = { "${it.itemType}_${it.itemKey}" }) { note ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(note.titleAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                  Text(note.noteText, style = MaterialTheme.typography.bodyMedium)
                }
                IconButton(onClick = { viewModel.deleteNote(note.itemType, note.itemKey) }) {
                  Icon(Icons.Default.Delete, contentDescription = "حذف الملاحظة", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CompanionModulesScreen(
  initialTab: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var tab by remember { mutableIntStateOf(initialTab) }
  val context = LocalContext.current

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
      }
      Text("ركن النشء ودليل المناسك", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
    }

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("ركن النشء (القصص)") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("دليل الحج والعمرة") })
    }

    if (tab == 0) {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(SeerahSeedData.kidsStories, key = { it.id }) { story ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(story.prophetOrTheme, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = {
                  ShareCardGenerator.shareRichCard(
                    context = context,
                    title = story.titleAr,
                    body = story.storyAr,
                    tafsirOrExplanation = "الدرس المستفاد: ${story.lessonAr}",
                    reference = "ركن النشء • ${story.prophetOrTheme}",
                  )
                }) {
                  Icon(Icons.Default.Share, contentDescription = "مشاركة القصة", tint = MaterialTheme.colorScheme.primary)
                }
              }
              Text(story.titleAr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(story.storyAr, style = MaterialTheme.typography.bodyMedium)
              Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp)) {
                Text("الدرس المستفاد: ${story.lessonAr}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
              }
              Text("دعاء القصة: ${story.duaText}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    } else {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(SeerahSeedData.manasikSteps, key = { it.order }) { step ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${step.order}. ${step.titleAr} (${step.typeAr})",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                  ShareCardGenerator.shareRichCard(
                    context = context,
                    title = "${step.titleAr} (${step.typeAr})",
                    body = step.duaText,
                    tafsirOrExplanation = step.descriptionAr,
                    reference = step.reference,
                  )
                }) {
                  Icon(Icons.Default.Share, contentDescription = "مشاركة المنسك", tint = MaterialTheme.colorScheme.primary)
                }
              }
              Text(step.descriptionAr, style = MaterialTheme.typography.bodyMedium)
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                Text(step.duaText, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(10.dp))
              }
              Text("المرجع: ${step.reference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}
