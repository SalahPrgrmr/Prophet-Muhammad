# الوثيقة التقنية العميقة للتسليم — EXPLAIN.md

> **الغرض:** مرجع تقني شامل (Technical Handoff Document) للمطورين ومساعدي الذكاء الاصطناعي لفهم معمارية مشروع **«محمد ﷺ» (`com.aistudio.prophetmuhammad.rkhqzm`)** وتدفق البيانات وقرارات التصميم ونقاط التكامل دون الحاجة لقراءة كامل الشيفرة المصدرية.

---

## 1. نظرة عامة على المعمارية (Architecture Overview)

يعتمد التطبيق على نمط **MVVM (Model-View-ViewModel)** مع فصل واضح للطبقات مستوحى من **Clean Architecture** (Presentation → ViewModel → Repository → Data Sources)، مع حقن التبعيات البسيط عبر المنشئ (Constructor Injection) من خلال `ProphetMuhammadApp` و`AppViewModelFactory` بدلاً من أطر DI الثقيلة للحفاظ على بساطة المشروع وسرعة البناء.

- **Presentation Layer (`ui/`):** شاشات Jetpack Compose (`*Screen.kt`) ومكونات مساعدة (`ui/components/`) تستهلك `StateFlow` عبر `collectAsStateWithLifecycle()`. التنقل يُدار عبر **Navigation Compose Type-Safe** (`@Serializable` route objects في `AppRoutes.kt`).
- **ViewModel Layer (`viewmodel/`):** تدير حالة الواجهة (UI State)، وتطلق عمليات `viewModelScope`، وتجمع تدفقات `Flow` من المستودعات وتفضيلات DataStore.
- **Data & Service Layer (`data/`, `service/`):**
  - **Repositories:** مصدر الحقيقة الموحّد؛ تنسّق بين الشبكة (Retrofit/OkHttp)، والبيانات المدمجة (`data/seed/` و`assets/`)، والتخزين المحلي (Room + DataStore).
  - **Services & Receivers:** خدمات أندرويد للتشغيل الصوتي بالخلفية (`MediaPlaybackService`, `AdhanPlaybackService`)، ومجدولات `AlarmManager` (`PrayerAlarmScheduler`, `ReminderScheduler`)، ومدير النطق الهجين (`ArabicTtsManager`).

### مخطط تدفق البيانات (ASCII Data Flow Diagram)

```text
+-------------------------------------------------------------------------+
|                        Presentation Layer (Compose)                      |
|  MainActivity -> NavHost (Routes) -> Screens + AdhkarPopupDialog Overlay |
+------------------------------------+------------------------------------+
                                     | StateFlow / Events
                                     v
+-------------------------------------------------------------------------+
|                            ViewModel Layer                              |
|  HomeAndSearchVM | QuranVM | DuasVM | HadithVM | SeerahVM | IbadatVM    |
|  SettingsVM (AppViewModelFactory)                                       |
+------------------+----------------------------------+-------------------+
                   | Flow / suspend                   | Commands
                   v                                  v
+----------------------------------+   +----------------------------------+
|        Repository Layer          |   |      Services & Schedulers       |
|  QuranRepository                 |   |  QuranAudioPlayer (Media3)       |
|  SurahBenefitsRepository         |   |  MediaPlaybackService            |
|  HadithRepository                |   |  AdhanPlaybackService            |
|  IbadatProgressRepository        |   |  ArabicTtsManager (3-Tier TTS)   |
|                                  |   |  PrayerAlarmScheduler            |
|                                  |   |  ReminderScheduler               |
+--------+---------------+---------+   +----------------------------------+
         |               |
         v               v
+----------------+ +------------------------------------------------------+
|  Remote APIs   | |               Local Data Sources                     |
| AlQuran.Cloud  | | Room DB (v4, 10 tables) | DataStore (user_settings)  |
| MP3Quran v3    | | SeedData + Assets (hadith_sections_ar.json,          |
| Spa5k Tafsir   | | surah_benefits/*.json, piper-ar-kareem/*.onnx) + SAF |
| FawazHadithAPI | +------------------------------------------------------+
| AsbabNuzul JSON|
| Quranpedia API |
+----------------+
```

---

## 2. هيكل المجلدات (Project Structure)

> **ملاحظة مهمّة:** `applicationId` في `app/build.gradle.kts` هو `com.aistudio.prophetmuhammad.rkhqzm`، بينما `namespace` ومجلدات الكود بقيت `com.example` التزاماً باستقرار فئة `R` وتجنباً لعدم صلاحية الرمز `-` في مسميات حزم JVM/Kotlin.

```text
/ (Project Root)
├── README.md                          # التعريف العام والميزات وتعليمات التشغيل
├── DOCUMENTATION.md                   # السجل الزمني الإضافي فقط (Append-Only)
├── EXPLAIN.md                         # هذا الملف (المرجع التقني العميق)
├── metadata.json                      # هوية التطبيق لمنصة AI Studio
├── build.gradle.kts / settings.gradle.kts
├── gradle/libs.versions.toml          # فهرس المكتبات والإصدارات المعتمد
└── app/
    ├── build.gradle.kts               # إعدادات SDK (min 24 / target 36) والاعتماديات
    ├── libs/sherpa-onnx-1.13.8.aar    # محرك Sherpa-ONNX المحلي لنموذج Piper
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml    # التصاريح + الخدمات + Receivers + FileProvider
        │   ├── assets/
        │   │   ├── hadith_sections_ar.json       # خريطة تعريب أبواب الكتب الـ 8
        │   │   ├── data/surah_benefits/*.json    # بيانات فوائد وقصص 20 سورة (MVP)
        │   │   └── piper-ar-kareem/              # نموذج ONNX + tokens.txt + espeak-ng-data
        │   ├── res/raw/                     # adhan_makkah.wav, adhan_madinah.wav, adhan_quds.wav
        │   └── java/com/example/
        │       ├── ProphetMuhammadApp.kt    # تهيئة Application للحاويات (DB, DataStore, Repos, Services)
        │       ├── MainActivity.kt          # نقطة الدخول، NavHost، MiniPlayer، AdhkarPopupDialog، جدولة المنبهات
        │       ├── data/
        │       │   ├── local/               # Entities.kt, Daos.kt, AppDatabase.kt, SettingsDataStore.kt
        │       │   ├── model/               # نماذج النطاق (AyahItem, HadithItem, SurahBenefitModels, ...)
        │       │   ├── remote/              # NetworkModule.kt, QuranApiService.kt
        │       │   ├── repository/          # QuranRepository, SurahBenefitsRepository, HadithRepository, IbadatProgressRepository
        │       │   └── seed/                # DuasSeedData, AdhkarSeedData, HadithSeedData, QuranMetaSeedData, SeerahSeedData
        │       ├── service/
        │       │   ├── ArabicTtsManager.kt
        │       │   ├── tts/                 # PiperTtsEngine, OfflineTtsEngine, SystemArabicTtsEngine, GoogleTtsEngine, TtsEngineSelector, ArabicSpeechTextHelper
        │       │   ├── QuranAudioPlayer.kt
        │       │   ├── MediaPlaybackService.kt
        │       │   ├── AdhanPlaybackService.kt
        │       │   ├── PrayerAlarmScheduler.kt  # + PrayerAlarmReceiver + PrayerBootReceiver
        │       │   ├── ReminderScheduler.kt     # + ReminderReceiver
        │       │   └── IslamicCalendarAndPrayer.kt
        │       ├── ui/
        │       │   ├── navigation/AppRoutes.kt
        │       │   ├── theme/               # Theme.kt, Color.kt, Type.kt
        │       │   ├── components/          # AdhkarPopupDialog, SurahBenefitsSheet, IslamicOrnament, ShareCardGenerator
        │       │   └── screens/             # الشاشات الرئيسية + مجلد settings/ (SettingsMenu + 6 SubScreens)
        │       ├── util/                    # أدوات مساعدة
        │       └── viewmodel/               # ViewModels + AppViewModelFactory
        └── test/java/com/example/           # ExampleUnitTest, ExampleRobolectricTest, PhaseFeaturesTest
```

---

## 3. الكيانات الأساسية في قاعدة البيانات (Room Entities)

اسم قاعدة البيانات: **`prophet_muhammad_db`** — الإصدار الحالي: **`version = 4`** (مع `MIGRATION_1_2` و`MIGRATION_2_3` و`MIGRATION_3_4`).

1. **`cached_ayahs` (`CachedAyahEntity`)**
   - PK المركّب: `(surahNumber, ayahNumberInSurah)`
   - الأعمدة: `globalNumber`, `textUthmani`, `textSimple`, `page`, `juz`, `hizbQuarter`, `hasSajdah`.
2. **`cached_tafsirs` (`CachedTafsirEntity`)**
   - PK المركّب: `(editionId, surahNumber, ayahNumberInSurah)`
   - الأعمدة: `textAr`.
3. **`downloaded_audio` (`DownloadedAudioEntity`)**
   - PK المركّب: `(surahNumber, reciterId)`
   - الأعمدة: `reciterNameAr`, `surahNameAr`, `totalBytes`, `ayahCount`, `qualityKbps` (أُضيف في v2), `storagePath` (أُضيف في v2), `downloadedAt`.
4. **`cached_hadiths` (`CachedHadithEntity`)**
   - PK المركّب: `(bookId, hadithNumber)`
   - الأعمدة: `bookTitleAr`, `sectionNumber`, `sectionTitleAr`, `textAr`, `narratorAr`, `gradeAr`, `extractedDua`, `fetchedAt` (بفترة صلاحية 7 أيام TTL).
5. **`bookmarks` (`BookmarkEntity`)**
   - PK التلقائي: `id: Long`
   - الأعمدة: `itemType` (`DUA | AYAH | HADITH | SEERAH`), `itemKey`, `folderName`, `titleAr`, `snippetAr`, `referenceAr`, `createdAt`.
6. **`personal_notes` (`PersonalNoteEntity`)**
   - PK المركّب: `(itemType, itemKey)` (`AYAH | HADITH`)
   - الأعمدة: `titleAr`, `noteText`, `updatedAt`.
7. **`memorization_progress` (`MemorizationProgressEntity`)**
   - PK: `surahNumber`
   - الأعمدة: `lastAyahMemorized`, `totalRepetitions`, `updatedAt`.
8. **`daily_wird` (`DailyWirdEntity`)**
   - PK: `dateKey` (`YYYY-MM-DD`)
   - الأعمدة: `ayahDone`, `hadithDone`, `duaDone`, `morningAdhkarDone`, `eveningAdhkarDone`, `pageReadDone`.
9. **`daily_progress` (`DailyProgress`)** — *(أُضيفت في v3)*
   - PK: `dateKey` (`YYYY-MM-DD`)
   - الأعمدة: `fajrPrayed`, `dhuhrPrayed`, `asrPrayed`, `maghribPrayed`, `ishaPrayed`, `adhkarCompletedCount`, `duasReadCount`, `hadithsReadCount`, `updatedAt`.
10. **`cached_surah_benefits` (`CachedSurahBenefitEntity`)** — *(أُضيفت في v4)*
   - PK: `surahNumber` (`1..114`)
   - الأعمدة: `revelationPlaceAr`, `revelationDetailsAr`, `surahIntroAr`, `asbabAlNuzulJson`, `fetchedAt` (بصلاحية تخزين 14 يوماً TTL).

### الـ DAOs المعتمدة (`Daos.kt`)
- `QuranDao`، `HadithDao`، `SurahBenefitDao`، `UserRecordsDao` (يشمل التصدير/الاستيراد الاحتياطي)، `DailyProgressDao`، `CacheAdminDao` (لمسح الكاش المؤقت بما فيها `cached_surah_benefits` دون المساس بسجلات المستخدم).

---

## 4. المكتبات الرئيسية وسبب استخدامها (Key Libraries & Rationale)

- **`androidx.room` (`2.7.0` + KSP):** لتخزين السور والتفاسير والأحاديث وتقدم العبادات والبيانات المهيكلة مع دعم Reactive `Flow`.
- **`androidx.datastore:datastore-preferences` (`1.1.7`):** لتخزين ~45 إعداداً تفضيلياً (`UserSettings`) وحالتها الفورية `StateFlow` عبر `SettingsDataStore`.
- **`androidx.media3:media3-exoplayer` & `media3-session` (`1.5.1`):** لتشغيل تلاوات القرآن آية بآية أو سورة كاملة مع `MediaSessionService` والتحكم من إشعار النظام وشاشة القفل.
- **`sherpa-onnx-1.13.8.aar` + `AudioTrack`:** لتشغيل صوت Piper Kareem (`ar_JO-kareem-medium.onnx` + `espeak-ng-data`) محلياً بالكامل دون اتصال.
- **`Retrofit 2.12.0` + `Moshi 1.15.2` + `OkHttp 4.10.0`:** لجلب نصوص القرآن (AlQuran.Cloud) وتنزيل JSON/MP3 لبقية المصادر بكفاءة ومؤقتات واضحة.
- **`kotlinx.serialization.json` (`1.7.3`) + `navigation-compose` (`2.8.9`):** لتعريف مسارات تنقل آمنة الأنواع (`@Serializable`) وتصدير/استيراد النسخة الاحتياطية JSON.
- **`Robolectric 4.16.1` + `JUnit 4.13.2`:** لاختبار قواعد Room والمستودعات ومنطق التعريب وسلسلة المواظبة محلياً على JVM.

---

## 5. تدفق البيانات الحالي (Current Data Flow)

1. **البيانات المرتبطة بالشبكة (Quran & Hadith & Tafsir):**
   - تشترك الشاشات في `Flow` الصادر عن Room (`observeSurahAyahs`, `observeBookHadiths`)، فتظهر البيانات المدمجة أو المخزنة فوراً (Cache-First).
   - عند الطلب أو التحديث، يجلب `Repository` من الشبكة (Retrofit/OkHttp) ثم يطبع النتيجة داخل Room عبر `upsert`، فينعكس التحديث تلقائياً في Compose عبر `StateFlow`.
   - في `HadithRepository`، أي عنوان قسم أو درجة حديث تمر عبر `resolveSectionTitleAr` و`hadith_sections_ar.json` مع تصفية صارمة لأي حروف لاتينية.
2. **البيانات التفاعلية للعبادات (`IbadatProgressRepository`):**
   - قراءة دعاء في `DuasViewModel` أو حديث في `HadithViewModel` أو الضغط على «قرأته» في `DailyAdhkarScreen`/`AdhkarPopupDialog` أو تبديل صلاة في `IbadatDashboardScreen`/`PrayerQiblaScreen` → يحدّث صف `daily_progress` لليوم (`dateKey`) → `observeDashboardStats()` يعيد حساب إحصائيات اليوم وآخر 7 أيام وآخر 30 يوماً وسلسلة الأيام (`computeStreak`) فوراً.
3. **التفضيلات (`SettingsDataStore`):**
   - أي تغيير من الشاشات الفرعية في `SettingsViewModel` يُكتب فوراً في DataStore، ويُحدّث `settingsState` الذي يراقبه `MainActivity` لإعادة تطبيق السمة والخط والمنبهات (`PrayerAlarmScheduler.scheduleAll`, `ReminderScheduler.scheduleReminders`) ومزامنة سرعة ونبرة TTS.

4. **فوائد السورة وقصصها وأسباب النزول (`SurahBenefitsRepository`):**
   - تُحمَّل الفوائد والقصص الموثقة من `assets/data/surah_benefits/surah_XXX.json` لـ 20 سورة (MVP)، مع تتبع السور المفقودة عبر `missingAssetSurahs` لإرجاع حالة «قيد الإضافة» للـ 94 سورة المتبقية.
   - عند فتح `SurahBenefitsSheet`، يجلب المستودع بالتوازي أسباب النزول من `mostafaahmed97/asbab-al-nuzul-dataset` ومعلومات السورة من `api.quranpedia.net/v1/surah/information/{id}`، ويحفظهما في `cached_surah_benefits` مع دمجٍ مانع للتكرار.

---

## 6. الميزات المنجزة حتى الآن (Implemented Features)

- **MainActivity & Navigation:** شاشة البداية الذهبية، شريط تنقل سفلي مضغوط بأيقونات + `NavigationRail` للشاشات العريضة، Mini-Player قابل للتمديد مع زر إغلاق، وطبقة علوية فورية لـ `AdhkarPopupDialog` تدعم الاستدعاء المباشر من إشعارات النظام (`onNewIntent` + `EXTRA_SHOW_ADHKAR_POPUP`).
- **القرآن الكريم وفوائد السورة:** عرض 3 أنماط (قائمة، بطاقات مصحف، مصحف صفحات حقيقي)، ترويسة مصحفية مضغوطة (`BasmalahHeader`) تعرض نوع النزول وعدد الآيات والبسملة للسور المناسبة دون تكرار اسم السورة، مع قص البسملة الافتتاحية من الآية 1 في السور `2..114` عدا التوبة عبر `ArabicTextFormatter.stripLeadingBasmalahFromAyah1` (مع إبقاء الفاتحة والنمل 30 كاملة)، وملاءمة تلقائية لصفحة المصحف الحقيقي داخل المساحة المتاحة عبر `BoxWithConstraints` + `rememberTextMeasurer`، وتقليب كتاب عربي في RTL (السحب لليمين للصفحة التالية ولليسار للسابقة مع انتقال حدودي بين السور)، وتزامن الآية المقروءة تلقائياً، ووضع الحفظ، والتفسير المزدوج، وتنزيل السور محلياً، واختيار جودة صوت القارئ (`64/128/192/320 kbps`) للبث المباشر والتنزيل عبر `QuranRepository` و`QuranAudioPlayer`، ونافذة `SurahBenefitsSheet`.
- **النطق العربي الهجين:** دعم Piper Kareem كطبقة أولى عبر `OfflineTtsEngine`، ثم محركات النظام العربية، ثم Google TTS كطبقة طوارئ.
- **الأذكار اليومية:** `AdhkarSeedData`، تصنيفات كاملة + فلتر «الأساسية فقط»، عدادات تكرار، تشغيل صوتي، ونافذة منبثقة شبه شفافة.
- **الأذان والمنبهات:** `PrayerAlarmScheduler` يضبط 5 منبهات ما قبل الصلاة + 5 منبهات أذان لليوم/الغد + منبّه الأذكار المتكرر؛ و`AdhanPlaybackService` يشغل الصوت المختار (3 أصوات `res/raw` أو SAF URI) مع العودة التلقائية للخيار المدمج وإظهار `adhanFallbackNotice` عند تعذر الملف المخصص.
- **لوحة العبادات:** مخطط `Canvas` دائري، شريط تطور أسبوعي لـ 7 أيام، تقارير أسبوعية/شهرية، وحساب Streak متسامح مع بداية اليوم.
- **الإعدادات المقسمة:** `SettingsMenuScreen` + 6 شاشات فرعية (`Appearance`, `Audio`, `Notifications`, `Reading`, `Backup`, `About`) + تصدير/استيراد JSON ومسح الكاش المؤقت.

---

## 7. المشاكل التقنية المعروفة والديون التقنية (Known Issues / Tech Debt)

1. **مسمى الحزمة البرمجية الداخلي (`namespace`):** لا يزال الكود المصدري داخل `com.example` (مع `applicationId = "com.aistudio.prophetmuhammad.rkhqzm"`). طلب المستخدم سابقاً `com/prophet-mohammed` وهو غير صالح تقنياً لوجود `-`، ويمكن لاحقاً نقل الـ package إلى `com.prophetmohammed` إذا رغبت بتوحيد المسار مع تحديث كامل الاستيرادات و`AndroidManifest.xml`.
2. **ملفات الأذان المدمجة (`res/raw/adhan_*.wav`):** هي نغمات مقامات مولدة برمجياً (Chimes) للحفاظ على صغر حجم APK، ويمكن استبدالها مستقبلاً بمقاطع صوتية مضغوطة حقيقية لمؤذنين (AAC/OGG) أو تفعيل تنزيلها عند الطلب.
3. **إذن `SCHEDULE_EXACT_ALARM` على Android 14+:** يعالج الكود غياب الإذن بالانتقال التلقائي إلى `setAndAllowWhileIdle` دون تعطل، لكن يُنصح بإضافة زر سريع في `SettingsAboutSubScreen` أو `SettingsNotificationsSubScreen` يفتح شاشة إعدادات المنبهات الدقيقة في النظام.
4. **اختبارات الجهاز الفعلي والواجهة (Instrumented / Compose UI Tests):** تم التحقق من البناء واختبارات الوحدة عبر Robolectric (`gradle :app:testDebugUnitTest`)، بينما لم تُشغّل اختبارات UI على محاكي/جهاز فعلي في بيئة البناء الحالية (لا يتوفر ADB).
5. **أدوات Firebase/Cloud:** مكتبات Firebase معلّقة في `build.gradle.kts` ولم يُفعّل مزامنة سحابية بعد (التطبيق يعمل حالياً Offline-First بالكامل).
6. **تغطية فوائد وقصص السور:** المرحلة الأولى تغطي 20 سورة فقط محلياً (10 سور بقصص من ابن كثير و12 بأحاديث صحيحة/حسنة)؛ الـ 94 سورة المتبقية تعرض «قيد الإضافة» للفوائد والقصص حتى استكمال تحريرها وتدقيقها الشرعي، مع توفير أسباب النزول ومعلومات السورة لها عبر الشبكة + Room.

---

## 8. نقاط التكامل (Integration Points)

- **TTS & MediaPlaybackService:** `ArabicTtsManager` يحتوي على `onBeforeStartPlayback` لإيقاف تلاوة القرآن ومنع تداخل الصوتين؛ كما أن `MediaPlaybackService` يراقب حالتَي `quranAudioPlayer.state` و`ttsManager.state` معاً لتحديث إشعار الوسائط بالخلفية.
- **الأذان والمنبهات (`AlarmManager`):**
  - `PrayerAlarmReceiver` يستقبل `ACTION_PRE_PRAYER`، `ACTION_ADHAN` (يُطلق `AdhanPlaybackService.startAdhan` ويعيد جدولة الغد)، و`ACTION_ADHKAR_POPUP` (يرسل إشعاراً يفتح `MainActivity` مع `EXTRA_SHOW_ADHKAR_POPUP`).
  - `PrayerBootReceiver` يعيد جدولة `ReminderScheduler` و`PrayerAlarmScheduler` عند `BOOT_COMPLETED` أو تغير الوقت/المنطقة الزمنية.
- **APIs الخارجية:** جميعها بدون مفاتيح API (`NetworkModule.okHttpClient` / `quranApi`)، مع تخزين مؤقت في Room ومهلة اتصال 15 ثانية وقراءة 25 ثانية.
- **مستشعرات القبلة (`SensorManager`):** `IslamicCalendarAndPrayer.observeCompassAzimuth` يستخدم `TYPE_ROTATION_VECTOR` مع بديل `TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD` عبر `callbackFlow` يُغلق تلقائياً مع دورة حياة الواجهة.
- **تخزين الملفات الآمن (SAF):** اختيار مجلد تنزيل السور (`OpenDocumentTree`)، ملف الأذان المخصص (`OpenDocument`), وتصدير/استيراد النسخ الاحتياطي (`CreateDocument` / `OpenDocument`) كلها باستخدام `takePersistableUriPermission` دون طلب `READ_MEDIA_AUDIO` أو `READ_EXTERNAL_STORAGE`.

---

## 9. قرارات تقنية حاسمة (Key Technical Decisions)

1. **استخدام Piper Kareem عبر Sherpa-ONNX بدلاً من Google TTS كأساس:**
   - Google TTS يعطي نبرة أجنبية/آلية في التشكيل العربي؛ لذلك أُنشئت بنية من 3 طبقات يكون Piper Kareem فيها الخيار الافتراضي، والنظام بديلاً ثانياً، وGoogle TTS للطوارئ فقط.
2. **استخدام `tts.generate` المتزامن بدلاً من `generateWithCallback`:**
   - أدى `generateWithCallback` إلى انهيار JNI (`NoSuchMethodError` على lambda في Kotlin 2.4 مع Sherpa-ONNX 1.13.8)، فتم التحويل للتوليد المتزامن على `Dispatchers.IO` وتشغيل النتيجة عبر `AudioTrack` الآمن (`ENCODING_PCM_16BIT` ومضاعفة `minBufferSize`).
3. **استخدام Room للعبادات والمحتوى مقابل DataStore للإعدادات:**
   - البيانات الزمنية والعلائقية (آيات، أحاديث، سجلات يومية لـ 30+ يوماً، ملاحظات) تناسب استعلامات SQL وRoom Migrations، بينما الإعدادات المسطحة تناسب `Preferences DataStore`.
4. **استخدام `AlarmManager` بدلاً من `WorkManager` للأذان وتنبيهات الصلاة:**
   - `WorkManager` يخضع لتحسينات البطارية وتأخيرات Doze، بينما أوقات الصلوات حساسة للدقيقة وتحتاج `setExactAndAllowWhileIdle` / `setAndAllowWhileIdle`.
5. **حزمة تعريب محلية `hadith_sections_ar.json` + مرشّح اللاتينية:**
   - بعض بيانات `fawazahmed0/hadith-api` قد تُرجع مسميات إنجليزية أو ناقصة، فتم توفير خريطة علمية عربية محلية لكل الكتب الثمانية مع رفض أي نص يحتوي حروفاً لاتينية.
6. **الالتزام بـ SAF بدلاً من أذونات التخزين الواسعة:**
   - ضمان التوافق التام مع سياسات Google Play (`play-policy`) ومنع رفض التطبيق مستقبلاً بسبب أذونات الوسائط غير الضرورية.

---

## 10. الخطوات التالية للمبرمج الجديد (Next Steps for New Developer)

1. **التحقق من البناء والاختبارات قبل أي تعديل:**
   ```bash
   gradle assembleDebug
   gradle :app:testDebugUnitTest
   ```
2. **أولويات التطوير المقترحة:**
   - اختبار التدفقات الصوتية والمنبهات وتغيير ملف الأذان المخصص على جهاز Android فعلي (API 34–36).
   - استبدال ملفات الأذان المولّدة في `res/raw/` بمقاطع أذان حقيقية مضغوطة (مع الحفاظ على حجم APK).
   - إضافة شاشة/حوار توجيهي سريع لطلب `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` عند رغبة المستخدم في دقة الثواني للأذان على Android 14+.
   - إضافة اختبارات Compose UI (`createComposeRule`) لشاشات المصحف والأذكار ولوحة العبادات والإعدادات.
3. **قاعدة ذهبية لأي مساهم/ذكاء اصطناعي:** بعد إتمام أي تعديل، حدّث `README.md` و`EXPLAIN.md` وأضف قسماً جديداً في نهاية `DOCUMENTATION.md` دون حذف أي سجل سابق.
