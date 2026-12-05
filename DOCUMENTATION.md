# سجل التوثيق الزمني للمشروع — DOCUMENTATION.md

> **ملاحظة التزام صارمة:** هذا الملف سجل زمني إضافي فقط (**Append-Only**). يُمنع حذف أي سطر مكتوب فيه، ويُضاف قسم جديد في نهايته بعد كل أمر أو تعديل يُنفذ في المشروع.

---

## Project Milestones

- **تاريخ بدء المشروع:** 2026-12-03
- **آخر تحديث:** 2026-12-04
- **نسبة الإنجاز التقريبية (Progress %):** **94%** (اكتملت المرحلة الأولى من ميزة فوائد السورة لـ 20 سورة مع بنية Room v4 والربط المباشر بـ أسباب النزول وQuranpedia، والمتبقي استكمال السور الـ 94 المتبقية واختبار الأداء على الأجهزة الفعلية).

### المراحل الكبرى المنجزة (Completed Milestones)
1. **المرحلة التأسيسية — النواة والمحتوى الإسلامي (2026-12-03):** بناء واجهات Jetpack Compose العربية، قاعدة بيانات Room، DataStore، أدعية المواقف (40+)، القرآن والتفاسير، الحديث، السيرة، المسبحة، والمواقيت والقبلة.
2. **مرحلة تجربة القراءة والصوت الخلفي (2026-12-03):** إضافة وضع صفحة المصحف الحقيقي، التظليل المتزامن للآية أثناء التلاوة، التشغيل الخلفي عبر Media3 `MediaPlaybackService`، الانتقال التلقائي للسورة التالية، وتقليص أشرطة التحكم وتنزيل السور محلياً دون إنترنت.
3. **مرحلة محرك النطق العربي الهجين (2026-12-03 – 2026-12-04):** دمج Piper Kareem ONNX via Sherpa-ONNX ضمن بنية من 3 طبقات، وحل أخطاء `AudioTrack` وJNI.
4. **مرحلة التوسعة المتقدمة الخماسية (2026-12-04):**
   - المرحلة 1: الأذكار اليومية والنافذة المنبثقة شبه الشفافة (`AdhkarPopupDialog`).
   - المرحلة 2: نظام الأذان الخلفي وتنبيهات ما قبل الصلاة عبر `AlarmManager`.
   - المرحلة 3: التعريب العلمي الكامل لأبواب الحديث الثمانية (`hadith_sections_ar.json`).
   - المرحلة 4: لوحة متابعة العبادات والتقدم والرسوم البيانية وسلسلة المواظبة.
   - المرحلة 5: إعادة هيكلة الإعدادات إلى قائمة و6 شاشات فرعية متخصصة.
5. **مرحلة البنية التوثيقية الحية (2026-12-04):** إنشاء `README.md` و`DOCUMENTATION.md` و`EXPLAIN.md` في جذر المشروع.
6. **مرحلة ميزة فوائد السورة وتدقيقها الشرعي (2026-12-04):** إضافة نافذة `SurahBenefitsSheet` القابلة للسحب في شاشة السورة، مع 20 سورة مكتملة محلياً (10 منها بقصص مفصلة من تفسير ابن كثير و12 بأحاديث صحيحة/حسنة) وربط أسباب النزول ومعلومات السور مع Room v4، وبقاء الـ 94 سورة المتبقية بحالة «قيد الإضافة».

---

## [2026-12-03 16:44] - إصلاح تعطل خدمة التشغيل في الخلفية (ForegroundService)
- **الطلب:** إصلاح خطأ `ForegroundServiceDidNotStartInTimeException` الذي كان يظهر عند تشغيل `MediaPlaybackService`.
- **ما تم تنفيذه:**
  - ضمان استدعاء `startForeground` ضمن المهلة الزمنية المحددة فور بدء الخدمة وتهيئة قناة الإشعار الخاصة بالوسائط.
- **الملفات المعدلة/المنشأة:**
  - `app/src/main/java/com/example/service/MediaPlaybackService.kt`
- **المشاكل التي واجهتنا:** استثناء `RemoteServiceException$ForegroundServiceDidNotStartInTimeException` على الخيط الرئيسي عند تشغيل التلاوة في الخلفية.
- **الحلول:** ربط إنشاء إشعار الخدمة فوراً بدورة حياة `onCreate` / `onStartCommand` قبل أي تأخير في جلب بيانات الصوت.
- **حالة المشروع بعد هذا الأمر:** يعمل.
- **الخطوة التالية المقترحة:** تطوير عرض المصحف وتحسين تزامن القراءة.

---

## [2026-12-03 18:30] - المصحف الحقيقي، المزامنة التلقائية للتلاوة، الوضع الرمادي، وتنزيل السور دون إنترنت
- **الطلب:** إضافة وضع قراءة ثالث كصفحة مصحف حقيقي مع علامة شفافة تتزامن تلقائياً مع القارئ، تصغير الشريط العلوي والمشغل وإضافة زر إغلاق، تفعيل الوضع الرمادي كوضع افتراضي مريح للعين، حفظ الإعدادات بشكل دائم، وإتاحة تنزيل السور للعمل دون إنترنت.
- **ما تم تنفيذه:**
  - إضافة وضع المصحف الحقيقي (صفحة بصفحة) بجانب قائمة الآيات وبطاقات المصحف، مع تمييز الآية المقروءة تلقائياً عبر توقيتات الآيات.
  - إضافة زر إغلاق للمشغل المصغّر وتقليل ارتفاع الأشرطة لتعظيم مساحة القراءة.
  - ضبط السمة الافتراضية على الوضع الرمادي الدافئ (`WARM_GRAY`) وحفظ التفضيلات في `SettingsDataStore`.
  - إضافة ميزة تنزيل السور محلياً عبر SAF مع تعبئة بيانات السور في Room (`DownloadedAudioEntity`).
  - توسيع `MediaPlaybackService` للتحكم الكامل من إشعار النظام أثناء الخلفية والانتقال التلقائي للسورة التالية.
- **الملفات المعدلة/المنشأة:**
  - `app/src/main/java/com/example/ui/screens/QuranReaderScreen.kt`
  - `app/src/main/java/com/example/ui/screens/QuranIndexScreen.kt`
  - `app/src/main/java/com/example/ui/theme/Theme.kt`
  - `app/src/main/java/com/example/data/local/SettingsDataStore.kt`
  - `app/src/main/java/com/example/data/repository/QuranRepository.kt`
  - `app/src/main/java/com/example/service/QuranAudioPlayer.kt`
  - `app/src/main/java/com/example/service/MediaPlaybackService.kt`
  - `app/src/main/java/com/example/MainActivity.kt`
- **المشاكل التي واجهتنا:** طلب تغيير مسار الحزمة البرمجية الفعلي إلى `com/prophet-mohammed` (الشرطة `-` غير صالحة في معرفات حزم Java/Kotlin، كما يجب إبقاء `namespace` مستقراً للحفاظ على استقرار موارد `R`).
- **الحلول:** الإبقاء على البنية البرمجية تحت `com.example` مع تحديد `applicationId = "com.aistudio.prophetmuhammad.rkhqzm"` واستخدام مجلد تنزيلات مخصص باسم `Prophet-Mohammed`.
- **حالة المشروع بعد هذا الأمر:** يعمل.
- **الخطوة التالية المقترحة:** تحسين جودة النطق العربي في قراءة الأدعية والسيرة.

---

## [2026-12-04 07:30] - إصلاح النطق العربي بمحرك هجين ثلاثي الطبقات (Piper Kareem ONNX + حل أخطاء AudioTrack وJNI)
- **الطلب:** استبدال صوت Google TTS الأجنبي بنطق عربي رجولي طبيعي عبر Piper Kareem دون إنترنت، ثم إصلاح خطأ `Invalid audio buffer size` وخطأ الانهيار الأصلي `JNI NewFloatArray / NoSuchMethodError` أثناء التوليد الصوتي.
- **ما تم تنفيذه:**
  - دمج مكتبة `libs/sherpa-onnx-1.13.8.aar` ونموذج `assets/piper-ar-kareem/` وبناء ثلاث طبقات: `PiperTtsEngine` -> `SystemArabicTtsEngine` -> `GoogleTtsEngine`.
  - تطبيق دالة `createAudioTrack(sampleRate)` بحساب `getMinBufferSize` الآمن مع مضاعفته وإعداد `ENCODING_PCM_16BIT` و`CHANNEL_OUT_MONO`.
  - استبدال `generateWithCallback` في `OfflineTtsEngine` بالاستدعاء المتزامن المباشر `generate(text, sid, speed)` لتفادي تعارض استدعاء lambda عبر JNI (`NoSuchMethodError`).
- **الملفات المعدلة/المنشأة:**
  - `app/build.gradle.kts`
  - `app/src/main/java/com/example/service/ArabicTtsManager.kt`
  - `app/src/main/java/com/example/service/tts/OfflineTtsEngine.kt`
  - `app/src/main/java/com/example/service/tts/PiperTtsEngine.kt`
  - `app/src/main/java/com/example/service/tts/SystemArabicTtsEngine.kt`
  - `app/src/main/java/com/example/service/tts/GoogleTtsEngine.kt`
  - `app/src/main/java/com/example/service/tts/TtsEngineSelector.kt`
  - `app/src/main/java/com/example/service/tts/ArabicSpeechTextHelper.kt`
- **المشاكل التي واجهتنا:**
  1. رفض نظام الصوت لحجم الـ buffer عند معدل عينات 22050Hz.
  2. انهيار JNI (`SIGABRT`) بسبب اختفاء دالة `invoke([F)Ljava/lang/Integer;` عند تمرير lambda إلى `generateWithCallback`.
- **الحلول:** تأمين قيمة احتياطية آمنة ومضاعفة لـ `AudioTrack`، والاعتماد على `tts.generate` المتزامن ومعالجة عينات الصوت بأمان قبل الكتابة لـ `AudioTrack`.
- **حالة المشروع بعد هذا الأمر:** يعمل.
- **الخطوة التالية المقترحة:** إضافة الأذكار، الأذان، لوحة العبادات، تعريب أبواب الحديث، وإعادة هيكلة الإعدادات.

---

## [2026-12-04 09:16] - حزمة الميزات المتقدمة الخمس (الأذكار المنبثقة، الأذان، تعريب الحديث، لوحة العبادات، وإعادة هيكلة الإعدادات)
- **الطلب:** تنفيذ 5 مراحل متكاملة:
  1. قسم الأذكار اليومية ونافذة التذكير المنبثقة الشفافة بأزرار (قرأته / تجاهل / إغلاق).
  2. تنبيهات ما قبل الصلاة وخدمة تشغيل الأذان بالخلفية مع 3 أصوات مدمجة ودعم ملف صوتي مخصص.
  3. تعريب علمي كامل لعناوين الأبواب ودرجات الأحاديث في جميع الكتب الثمانية.
  4. لوحة متابعة العبادات والتقدم مع الصلوات الخمس والرسوم البيانية وسلسلة المواظبة والتتبع التلقائي.
  5. إعادة هيكلة الإعدادات إلى قائمة نظيفة و6 شاشات فرعية متخصصة.
- **ما تم تنفيذه:**
  - إضافة كيان `DailyProgress` في قاعدة بيانات Room (الإصدار 3 مع `MIGRATION_2_3`) و`DailyProgressDao` و`CacheAdminDao` و`IbadatProgressRepository` و`IbadatViewModel`.
  - إضافة `AdhkarSeedData` و`DailyAdhkarScreen` و`AdhkarPopupDialog` الشفاف التفاعلي وتمرير Intent الإشعار في `MainActivity`.
  - إضافة `AdhanPlaybackService` و`PrayerAlarmScheduler` (`PrayerAlarmReceiver`, `PrayerBootReceiver`) و3 ملفات صوت أذان مدمجة في `res/raw/`، مع التراجع التلقائي للصوت الافتراضي وإظهار تنبيه عند فشل الملف المخصص.
  - إضافة `assets/hadith_sections_ar.json` وتحديث `HadithRepository` لترشيح أي نصوص إنجليزية أو لاتينية.
  - بناء `IbadatDashboardScreen` برسوم `Canvas` الدائرية والأسبوعية، وتحديث `HomeScreen` و`PrayerQiblaScreen` و`HadithScreen` و`DuasAndSeerahViewModel`.
  - تفكيك `SettingsScreen` إلى `SettingsMenuScreen` و6 شاشات فرعية تحت `ui/screens/settings/` مع دعم التصدير والاستيراد الاحتياطي عبر JSON.
  - كتابة وتشغيل اختبارات الوحدة عبر Robolectric (`PhaseFeaturesTest` و`ExampleRobolectricTest`).
- **الملفات المعدلة/المنشأة:**
  - `app/src/main/java/com/example/data/local/Entities.kt`, `Daos.kt`, `AppDatabase.kt`, `SettingsDataStore.kt`
  - `app/src/main/java/com/example/data/repository/IbadatProgressRepository.kt`, `HadithRepository.kt`
  - `app/src/main/java/com/example/data/seed/AdhkarSeedData.kt`, `app/src/main/assets/hadith_sections_ar.json`
  - `app/src/main/res/raw/adhan_makkah.wav`, `adhan_madinah.wav`, `adhan_quds.wav`
  - `app/src/main/java/com/example/service/AdhanPlaybackService.kt`, `PrayerAlarmScheduler.kt`
  - `app/src/main/java/com/example/viewmodel/IbadatViewModel.kt`, `DuasAndSeerahViewModel.kt`, `HadithViewModel.kt`, `HomeAndSearchViewModel.kt`
  - `app/src/main/java/com/example/ui/components/AdhkarPopupDialog.kt`
  - `app/src/main/java/com/example/ui/screens/DailyAdhkarScreen.kt`, `IbadatDashboardScreen.kt`, `HomeScreen.kt`, `PrayerQiblaScreen.kt`, `HadithScreen.kt`, `SettingsAndExtrasScreens.kt`
  - `app/src/main/java/com/example/ui/screens/settings/*` (7 ملفات)
  - `app/src/main/java/com/example/ui/navigation/AppRoutes.kt`, `app/src/main/java/com/example/MainActivity.kt`, `ProphetMuhammadApp.kt`, `app/src/main/AndroidManifest.xml`
  - `app/src/test/java/com/example/PhaseFeaturesTest.kt`, `ExampleRobolectricTest.kt`
- **المشاكل التي واجهتنا:**
  1. نقص استيراد أيقونتي `CheckCircle` و`RadioButtonUnchecked` في `PrayerQiblaScreen.kt` أثناء تجميع Kotlin.
  2. مرجع قديم لاسم التطبيق الافتراضي (`"My Application"`) في `ExampleRobolectricTest.kt` ومرجع `CUSTOM_FILE` بدلاً من `CUSTOM` في `PhaseFeaturesTest.kt`.
- **الحلول:** إضافة استيراد الأيقونات المفقودة، وتحديث الاختبارات لتطابق المسمى الفعلي `"محمد ﷺ"` والقيمة `AdhanMuezzinOption.CUSTOM`؛ وبعدها نجح `compile_applet` واجتاز `gradle :app:testDebugUnitTest` بنجاح (`BUILD SUCCESSFUL`).
- **حالة المشروع بعد هذا الأمر:** يعمل (تم التحقق من البناء واختبارات Robolectric المحلية).
- **الخطوة التالية المقترحة:** إنشاء وثائق المشروع الحية في الجذر (`README.md`, `DOCUMENTATION.md`, `EXPLAIN.md`).

---

## [2026-12-04 09:21] - إنشاء الذاكرة التوثيقية الحية للمشروع في الجذر
- **الطلب:** إنشاء 3 ملفات توثيقية في جذر المشروع (`README.md`، `DOCUMENTATION.md`، `EXPLAIN.md`) وتعبئتها بكافة تفاصيل المشروع حتى اللحظة، مع الالتزام بتحديثها تلقائياً بعد كل تعديل مستقبلي.
- **ما تم تنفيذه:**
  - فحص ملفات الإعدادات والموارد وقاعدة البيانات والخدمات والشاشات للتأكد من دقة كل معلومة تقنية قبل التوثيق.
  - إنشاء `README.md` شاملاً الأقسام الـ 12 باللغة العربية.
  - إنشاء `DOCUMENTATION.md` كسجل زمني إضافي فقط (Append-Only) يحتوي على Milestones وتفاصيل كافة المراحل حتى اللحظة.
  - إنشاء `EXPLAIN.md` كوثيقة تسليم تقنية عميقة (Handoff Document) للمطورين ونماذج الذكاء الاصطناعي.
- **الملفات المعدلة/المنشأة:**
  - `README.md` (إنشاء)
  - `DOCUMENTATION.md` (إنشاء)
  - `EXPLAIN.md` (إنشاء)
- **المشاكل التي واجهتنا:** لا توجد مشاكل.
- **الحلول:** التحقق المباشر من الكود المصدري قبل كتابة المواصفات لضمان التطابق التام بين الملفات الثلاثة والواقع الفعلي للكود.
- **حالة المشروع بعد هذا الأمر:** يعمل (ملفات توثيقية لا تؤثر على البناء).
- **الخطوة التالية المقترحة:** المراجعة الميدانية لتجربة المستخدم في المحاكي/الجهاز الفعلي وتنفيذ ميزات Roadmap القادمة.

---

## [2026-12-04 09:42] - ميزة فوائد السورة (الفوائد الشرعية، قصص ابن كثير، وأسباب النزول)
- **الطلب:** إضافة أيقونة «فوائد» في الشريط العلوي لشاشة السورة بجوار زر تشغيل الصوت تفتح نافذة مستقلة (`ModalBottomSheet`) بـ 3 تبويبات: الفائدة (الأحاديث الصحيحة والحسنة فقط أو المقاصد)، القصص والعبر من تفسير ابن كثير دون اختصار، وأسباب النزول والمكان؛ وفق خطة المرحلة الأولى (20 سورة MVP) مع التزام الصدق الشرعي وعبارة «قيد الإضافة» لبقية السور، وتخزين بيانات الشبكة في Room.
- **ما تم تنفيذه:**
  - ترقية `AppDatabase` إلى الإصدار 4 (`MIGRATION_3_4`) بإضافة جدول `cached_surah_benefits` (`CachedSurahBenefitEntity`) و`SurahBenefitDao` وتنظيفه في `CacheAdminDao`.
  - إنشاء `SurahBenefitModels.kt` و`SurahBenefitsRepository.kt` لتحميل ملفات JSON المحلية (`assets/data/surah_benefits/surah_XXX.json`) وجلب وتخزين بيانات `mostafaahmed97/asbab-al-nuzul-dataset` و`api.quranpedia.net/v1/surah/information/{id}` في Room لمدة 14 يوماً.
  - إنشاء 20 ملف JSON موثقاً ومراجعاً للسور: (الفاتحة، البقرة، آل عمران، يوسف، الكهف، مريم، الأنبياء، القصص، ص، الدخان، الحجرات، ق، الملك، المزمل، الفجر، الضحى، الشرح، التين، العلق، القدر) — منها **10 سور** تحتوي على قصص مفصلة من تفسير ابن كثير و**12 سورة** تتضمن أحاديث صحيحة أو حسنة مخرجة، وتظهر الـ **94 سورة** المتبقية بحالة «قيد الإضافة» للفوائد والقصص دون اختلاق.
  - بناء `SurahBenefitsSheet.kt` بنافذة سفلية قابلة للسحب، 3 تبويبات (`PrimaryTabRow`)، شارة «تم الحفظ محلياً»، مؤشر تحميل وزر تحديث، وأزرار نسخ ومشاركة على كل بطاقة.
  - ربط الميزة في `QuranViewModel` و`AppViewModelFactory` و`HomeAndSearchViewModel`، وإضافة زر تشغيل الصوت السريع وبجانبه أيقونة «فوائد» مع شارة عدد القصص وتمييز اللون بين السور المكتملة والمعلقة في `QuranReaderScreen.kt`.
  - إضافة اختبارات Robolectric في `PhaseFeaturesTest.kt` للتحقق من تحليل جميع الملفات الـ 20 وتغطية `computeCoverageStats()` وعمليات Room v4.
- **الملفات المعدلة/المنشأة:**
  - `app/src/main/java/com/example/data/model/SurahBenefitModels.kt` (إنشاء)
  - `app/src/main/java/com/example/data/repository/SurahBenefitsRepository.kt` (إنشاء)
  - `app/src/main/java/com/example/ui/components/SurahBenefitsSheet.kt` (إنشاء)
  - `app/src/main/assets/data/surah_benefits/surah_001.json` .. `surah_097.json` (20 ملفاً — إنشاء)
  - `app/src/main/java/com/example/data/local/Entities.kt`, `Daos.kt`, `AppDatabase.kt` (تعديل — v4)
  - `app/src/main/java/com/example/ProphetMuhammadApp.kt` (تعديل)
  - `app/src/main/java/com/example/viewmodel/QuranViewModel.kt`, `DuasAndSeerahViewModel.kt`, `HomeAndSearchViewModel.kt` (تعديل)
  - `app/src/main/java/com/example/ui/screens/QuranReaderScreen.kt` (تعديل)
  - `app/src/test/java/com/example/PhaseFeaturesTest.kt` (تعديل)
- **المشاكل التي واجهتنا:**
  - حدوث `NullPointerException` في `ConcurrentHashMap.putVal` أثناء اختبار السور غير المضمنة في المرحلة الأولى لأن `ConcurrentHashMap` في جافا لا يقبل القيمة `null`.
- **الحلول:** إضافة مجموعة `missingAssetSurahs = ConcurrentHashMap.newKeySet<Int>()` لتتبع السور الغائبة محلياً بدلاً من تخزين `null` في الخريطة؛ وبعدها نجح البناء واجتاز جميع اختبارات `gradle :app:testDebugUnitTest` بنجاح (`BUILD SUCCESSFUL`).
- **حالة المشروع بعد هذا الأمر:** يعمل (تم التحقق من البناء واختبارات Robolectric المحلية).
- **الخطوة التالية المقترحة:** استكمال إعداد ومراجعة ملفات JSON للسور الـ 94 المتبقية من تفسير ابن كثير والصحاح على دفعات تدريجية.

---

## [2026-12-05 06:27] - تصغير ترويسة السورة وإزالة تكرار البسملة في شاشة القارئ
- **الطلب:** تصغير الترويسة الزخرفية للسورة لتقليل الحجم مع إبقاء كافة التفاصيل (الاسم، مكية/مدنية، عدد الآيات)، وإزالة البسملة اليدوية من الترويسة لمنع تكرارها مع الآية الأولى القادمة من API، مع احترام استثناء سورة التوبة (9) وسورة النمل (27 آية 30) وعدم حذف أي نص من API.
- **ما تم تنفيذه:**
  - إعادة تصميم `BasmalahHeader` في `IslamicOrnament.kt` كشريط مصحفي مضغوط (`surah_compact_header`) يجمع (نوع النزول | اسم السورة | عدد الآيات بالأرقام العربية) في سطر أفقي واحد داخل إطار ذهبي وزخرفي مزدوج، دون طباعة البسملة داخله.
  - تحديث استدعاءات `BasmalahHeader` الثلاثة في `QuranReaderScreen.kt` (وضع المصحف الحقيقي، صفحة المصحف، وقائمة الآيات).
  - الإبقاء على نص API في `QuranRepository` كما هو دون أي اقتطاع أو تعديل، مما يضمن ظهور البسملة مرة واحدة فقط من نص API، وعدم ظهورها في سورة التوبة، وبقاء الآية 30 من سورة النمل كاملة كما وردت.
  - إضافة اختبارَي واجهة Compose عبر Robolectric في `PhaseFeaturesTest.kt` للتحقق من الترويسة المضغوطة وعدم تكرار البسملة.
- **الملفات المعدلة:**
  - `app/src/main/java/com/example/ui/components/IslamicOrnament.kt` (تعديل)
  - `app/src/main/java/com/example/ui/screens/QuranReaderScreen.kt` (تعديل)
  - `app/src/test/java/com/example/PhaseFeaturesTest.kt` (تعديل)
- **المشاكل التي واجهتنا:** لا توجد مشاكل.
- **الحلول:** الاعتماد الكلي على نص API كمصدر وحيد للبسملة القرآنية وتخصيص الترويسة لمعلومات السورة فقط.
- **حالة المشروع بعد هذا الأمر:** يعمل (بانتظار مراجعة نموذج قصة الكهف والاعتماد للدفعة الأولى من السور).
- **الخطوة التالية المقترحة:** مواصلة العمل على خطة السور الـ 94 المتبقية بعد اعتماد المستخدم لنموذج قصة أصحاب الكهف.

---

## [2026-12-05 06:42] - قص البسملة من بداية الآية الأولى ووضعها في الترويسة وإزالة اسم السورة المكرر
- **الطلب:** قص البسملة الزائدة من بداية الآية الأولى القادمة من API ووضعها في الترويسة الزخرفية فقط، مع إزالة اسم السورة من الترويسة لوجوده مسبقاً في الشريط العلوي وأعلى صفحة المصحف.
- **ما تم تنفيذه:**
  - إضافة دالة `ArabicTextFormatter.stripLeadingBasmalahFromAyah1` لقص البسملة الافتتاحية فقط من الآية رقم 1 في السور `2..114` باستثناء سورة التوبة (9)، مع الحفاظ التام على آية الفاتحة الأولى، والآية 30 من سورة النمل، وبراءة سورة التوبة.
  - تطبيق القص في `QuranRepository` عند الحفظ من الشبكة وعند التحويل من Room (`toDomain()`) ليشمل السور المخزنة مسبقاً أيضاً.
  - تعديل `BasmalahHeader` في `IslamicOrnament.kt` و`QuranReaderScreen.kt` لإزالة اسم السورة والاكتفاء بسطر البيانات (`نوع النزول • عدد الآيات`) والبسملة المتمركزة للسور المناسبة (`surahNumber != 1 && surahNumber != 9`).
  - تحديث اختبارات `PhaseFeaturesTest.kt` للتحقق من سلوك الترويسة ومنطق قص البسملة عبر حالات الفاتحة والبقرة والتوبة والنمل.
- **الملفات المعدلة:**
  - `app/src/main/java/com/example/util/ArabicTextFormatter.kt` (تعديل)
  - `app/src/main/java/com/example/data/repository/QuranRepository.kt` (تعديل)
  - `app/src/main/java/com/example/ui/components/IslamicOrnament.kt` (تعديل)
  - `app/src/main/java/com/example/ui/screens/QuranReaderScreen.kt` (تعديل)
  - `app/src/test/java/com/example/PhaseFeaturesTest.kt` (تعديل)
- **المشاكل التي واجهتنا:** لا توجد مشاكل.
- **الحلول:** معالجة الرسم العثماني والبسيط (`ٱ`، التشكيل، والمسافات) داخل `stripLeadingBasmalahFromAyah1` بدقة عند بداية الآية 1 فقط.
- **حالة المشروع بعد هذا الأمر:** يعمل (تم التحقق من البناء واختبارات الوحدة).
- **الخطوة التالية المقترحة:** انتظار مراجعة المستخدم لنموذج قصة الكهف للمضي في دفعات السور المتبقية.

---

## [2026-12-05 06:58] - ملاءمة صفحة المصحف الحقيقي، تصحيح اتجاه التقليب والأسهم، تنقية الأيقونات، وجودة صوت القارئ
- **الطلب:** عرض صفحة المصحف الحقيقي بالكامل متلائمة بين الترويسة والمشغل السفلي مع قلب الصفحة التالية بالسحب من اليسار لليمين والسابقة بالعكس، تصحيح اتجاه الأسهم واستبدال أي أيقونات ذكاء اصطناعي أو غير دينية، وإضافة خيار جودة صوت القارئ حسب سرعة الإنترنت في الإعدادات ومشغل التلاوة.
- **ما تم تنفيذه:**
  - تحديث `RealMushafPageContent` في `QuranReaderScreen.kt` باستخدام `BoxWithConstraints` و`rememberTextMeasurer` لحساب مقاس الخط وتباعد الأسطر تلقائياً عبر بحث ثنائي حتى تتسع الصفحة كاملة بين الترويسة العلوية والمشغل/الشريط السفلي دون قص، مع `NestedScrollConnection` للانتقال السلس عند حدود السور.
  - تصحيح اتجاه الأسهم في الواجهة العربية RTL (`Icons.Filled.KeyboardArrowRight` لزر «السابقة» يميناً و`Icons.Filled.KeyboardArrowLeft` لزر «التالية» يساراً وصفوف `SettingsMenuScreen.kt`)، وإزالة التلميح النصي الزائد أسفل إطار المصحف.
  - تنقية الأيقونات عبر جميع الشاشات (`HomeScreen.kt`، `IbadatDashboardScreen.kt`، `DailyAdhkarScreen.kt`، `MisbahaScreen.kt`، `SettingsNotificationsSubScreen.kt`، `AdhkarPopupDialog.kt`، `SurahBenefitsSheet.kt`، `QuranReaderScreen.kt`) باستبدال `AutoAwesome` و`Psychology` و`LocalFireDepartment` و`ChildCare` بشارات وأيقونات إسلامية (`IslamicIconBadge` برسم المسبحة/نجمة ربع الحزب، `MenuBook`، `FactCheck`، `VolunteerActivism`، `NotificationsActive`).
  - تفعيل اختيار جودة صوت القارئ (`64 / 128 / 192 / 320 kbps`) للبث المباشر عبر الإنترنت والتنزيلات معاً عبر `QuranRepository.getAyahAudioUrlOrPath` و`shouldPreferFullSurahForQuality` و`QuranAudioPlayer` (مع التراجع التلقائي عند تعذر مصدر) وإضافة `QuranViewModel.setStreamingAudioQuality` وبطاقات اختيار الجودة في `SettingsAudioSubScreen.kt` وقائمة الجودة السريعة في مشغل القارئ.
  - إضافة اختبارات في `PhaseFeaturesTest.kt` للتحقق من روابط الجودات، ملاءمة صفحة المصحف، اتجاه السحب، وواجهة اختيار الجودة.
- **الملفات المعدلة:**
  - `app/src/main/java/com/example/ui/screens/QuranReaderScreen.kt`, `HomeScreen.kt`, `IbadatDashboardScreen.kt`, `DailyAdhkarScreen.kt`, `MisbahaScreen.kt` (تعديل)
  - `app/src/main/java/com/example/ui/screens/settings/SettingsMenuScreen.kt`, `SettingsAudioSubScreen.kt`, `SettingsNotificationsSubScreen.kt` (تعديل)
  - `app/src/main/java/com/example/ui/components/AdhkarPopupDialog.kt`, `SurahBenefitsSheet.kt` (تعديل)
  - `app/src/main/java/com/example/data/repository/QuranRepository.kt`, `app/src/main/java/com/example/service/QuranAudioPlayer.kt`, `app/src/main/java/com/example/viewmodel/QuranViewModel.kt` (تعديل)
  - `app/src/test/java/com/example/PhaseFeaturesTest.kt` (تعديل)
- **المشاكل التي واجهتنا:**
  - `AutoMirrored` لأيقونات الأسهم يعكسها في RTL، مما جعل الأسهم تشير عكس «السابقة/التالية»؛ وكذلك عدم وجود `setStreamingAudioQuality` في `QuranViewModel` أثناء خطوة وسطية قبل إكمال طبقة الصوتيات.
- **الحلول:** استخدام `Icons.Filled.KeyboardArrowRight/Left` الصريحة في RTL وإكمال منطق البث متعدد الجودات في `QuranRepository` و`QuranAudioPlayer` و`QuranViewModel`.
- **حالة المشروع بعد هذا الأمر:** يعمل (تم التحقق من البناء ونجاح جميع اختبارات Robolectric والواجهة).
- **الخطوة التالية المقترحة:** مراجعة المستخدم للتجربة ومتابعة اعتماد دفعات فوائد السور الـ 94 المتبقية.

---

## [2026-12-05 07:20] - الحفاظ على موضع التلاوة الدقيق عند تغيير جودة صوت القارئ
- **الطلب:** منع رجوع التلاوة إلى بداية السورة عند تغيير جودة البث الصوتي أثناء القراءة أو التوقف المؤقت، بحيث يتوقف البث القديم فوراً ويستأنف القارئ من نفس الآية ونفس التكرار واللحظة بالضبط.
- **ما تم تنفيذه:**
  - إضافة بنية `PlaybackResumeAnchor` ودالة `captureResumeAnchor()` في `QuranAudioPlayer` لالتقاط السورة، رقم الآية، رقم تكرار الآية، والموضع بالمللي ثانية داخل الآية أو السورة الكاملة، وإيقاف البث القديم فوراً عند تبديل الجودة في `syncOptions`.
  - تحديث `playSurahFromAyahInternal` و`startFullSurahSyncedPlayback` لحل توقيت الآية والمللي ثانية وتمريرها لـ `ExoPlayer` (`setMediaItems` / `setMediaItem(item, seekMs)`) قبل بدء التشغيل، ومنع قراءات التخزين المؤقت `0ms` من إعادة تعيين `currentAyahInSurah` إلى الآية الأولى، وحفظ الموضع أثناء التبديل السريع أو التحول لمصدر بديل.
  - تحديث `QuranViewModel.setStreamingAudioQuality` لاستدعاء `audioPlayer.syncOptions` بشكل فوري متزامن قبل الحفظ في `DataStore` وإزالة إعادة التشغيل المزدوجة التي كانت تسبب سباقاً وإرجاع الموضع.
  - إضافة اختبار Robolectric في `PhaseFeaturesTest.kt` للتحقق من بقاء السورة والآية وتكرار الآية والموضع عند التبديل من `128 -> 64 -> 192 kbps`.
- **الملفات المعدلة:**
  - `app/src/main/java/com/example/service/QuranAudioPlayer.kt` (تعديل)
  - `app/src/main/java/com/example/viewmodel/QuranViewModel.kt` (تعديل)
  - `app/src/test/java/com/example/PhaseFeaturesTest.kt` (تعديل)
  - `DOCUMENTATION.md` (تعديل — إضافة سجل جديد)
- **المشاكل التي واجهتنا:** إعادة التشغيل المزدوجة عبر `DataStore`، وتمرير إزاحة `0L` ثابتة في وضع الآيات، والبدء من `0:00` أثناء جلب توقيتات السورة الكاملة.
- **الحلول:** توحيد إعادة التحميل داخل `syncOptions` مع تثبيت نقطة الاستئناف قبل التعديل وتمرير الإزاحة مباشرة إلى `ExoPlayer`.
- **حالة المشروع بعد هذا الأمر:** يعمل (تم التحقق من البناء واختبارات الوحدة).
- **الخطوة التالية المقترحة:** استكمال مراجعة نموذج قصة الكهف واعتماد دفعات السور الـ 94 المتبقية.
