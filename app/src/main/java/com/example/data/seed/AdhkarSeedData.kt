package com.example.data.seed

enum class AdhkarCategory(val labelAr: String) {
  ALL("الكل"),
  MORNING("أذكار الصباح"),
  EVENING("أذكار المساء"),
  SLEEP("أذكار النوم"),
  WAKE_UP("أذكار الاستيقاظ"),
  AFTER_PRAYER("بعد الصلاة"),
  GENERAL_DHIKR("جوامع الذكر"),
}

data class DhikrItem(
  val id: String,
  val category: AdhkarCategory,
  val titleAr: String,
  val textAr: String,
  val repeatCount: Int,
  val virtueAr: String,
  val referenceAr: String,
  val isEssential: Boolean = true,
)

object AdhkarSeedData {

  val allAdhkar: List<DhikrItem> = listOf(
    // أذكار الصباح
    DhikrItem(
      id = "morning_kursi",
      category = AdhkarCategory.MORNING,
      titleAr = "آية الكرسي (صباحاً)",
      textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
      repeatCount = 1,
      virtueAr = "من قالها حين يصبح أُجير من الجن حتى يمسي.",
      referenceAr = "سورة البقرة: ٢٥٥ • صحيح الترغيب",
      isEssential = true,
    ),
    DhikrItem(
      id = "morning_sayyid_istighfar",
      category = AdhkarCategory.MORNING,
      titleAr = "سيد الاستغفار",
      textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
      repeatCount = 1,
      virtueAr = "من قالها موقناً بها حين يصبح فمات من يومه دخل الجنة.",
      referenceAr = "صحيح البخاري (٦٣٠٦)",
      isEssential = true,
    ),
    DhikrItem(
      id = "morning_asbahna",
      category = AdhkarCategory.MORNING,
      titleAr = "أصبحنا وأصبح الملك لله",
      textAr = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ.",
      repeatCount = 1,
      virtueAr = "افتتاح اليوم بالتوحيد وطلب الخير والحفظ.",
      referenceAr = "صحيح مسلم (٢٧٢٣)",
      isEssential = true,
    ),
    DhikrItem(
      id = "morning_bismillah_la_yadurru",
      category = AdhkarCategory.MORNING,
      titleAr = "بسم الله الذي لا يضر مع اسمه شيء",
      textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
      repeatCount = 3,
      virtueAr = "لم يضره من الله شيء حتى يمسي.",
      referenceAr = "سنن أبي داود والترمذي (صحيح)",
      isEssential = true,
    ),
    DhikrItem(
      id = "morning_raditu",
      category = AdhkarCategory.MORNING,
      titleAr = "رضيت بالله رباً",
      textAr = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.",
      repeatCount = 3,
      virtueAr = "كان حقاً على الله أن يرضيه يوم القيامة.",
      referenceAr = "سنن أبي داود والترمذي",
      isEssential = true,
    ),
    DhikrItem(
      id = "morning_hayy_qayyum",
      category = AdhkarCategory.MORNING,
      titleAr = "يا حي يا قيوم برحمتك أستغيث",
      textAr = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
      repeatCount = 1,
      virtueAr = "تفويض الأمر كله لله في الصباح والمساء.",
      referenceAr = "المستدرك على الصحيحين (صحيح)",
      isEssential = false,
    ),
    DhikrItem(
      id = "morning_afiyah",
      category = AdhkarCategory.MORNING,
      titleAr = "سؤال العفو والعافية",
      textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي.",
      repeatCount = 1,
      virtueAr = "لم يكن النبي ﷺ يدع هؤلاء الكلمات حين يمسي وحين يصبح.",
      referenceAr = "سنن أبي داود وابن ماجه (صحيح)",
      isEssential = false,
    ),

    // أذكار المساء
    DhikrItem(
      id = "evening_amsayna",
      category = AdhkarCategory.EVENING,
      titleAr = "أمسينا وأمسى الملك لله",
      textAr = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا.",
      repeatCount = 1,
      virtueAr = "حفظ الليلة بالذكر والشكر والتوحيد.",
      referenceAr = "صحيح مسلم (٢٧٢٣)",
      isEssential = true,
    ),
    DhikrItem(
      id = "evening_muawwidhat",
      category = AdhkarCategory.EVENING,
      titleAr = "المعوذات الثلاث (الإخلاص والفلق والناس)",
      textAr = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ — وَسُورَتَا الْفَلَقِ وَالنَّاسِ ثَلَاثَ مَرَّاتٍ.",
      repeatCount = 3,
      virtueAr = "تكفيك من كل شيء حين تمسي وحين تصبح.",
      referenceAr = "سنن أبي داود والترمذي (حسن صحيح)",
      isEssential = true,
    ),
    DhikrItem(
      id = "evening_kalimat_tammat",
      category = AdhkarCategory.EVENING,
      titleAr = "أعوذ بكلمات الله التامات",
      textAr = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
      repeatCount = 3,
      virtueAr = "من قالها حين يمسي ثلاثاً لم تضره حمة تلك الليلة.",
      referenceAr = "صحيح مسلم (٢٧٠٩)",
      isEssential = true,
    ),
    DhikrItem(
      id = "evening_hasbiyallah",
      category = AdhkarCategory.EVENING,
      titleAr = "حسبي الله لا إله إلا هو",
      textAr = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
      repeatCount = 7,
      virtueAr = "من قالها سبعاً كفاه الله ما أهمه من أمر الدنيا والآخرة.",
      referenceAr = "سنن أبي داود (حسن)",
      isEssential = false,
    ),
    DhikrItem(
      id = "evening_subhanallahi_wa_bihamdihi",
      category = AdhkarCategory.EVENING,
      titleAr = "سبحان الله وبحمده (عدد خلقه)",
      textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
      repeatCount = 3,
      virtueAr = "تسبيح مضاعف الأجر جامع لمعاني الثناء.",
      referenceAr = "صحيح مسلم (٢٧٢٦)",
      isEssential = false,
    ),

    // أذكار النوم
    DhikrItem(
      id = "sleep_bismika",
      category = AdhkarCategory.SLEEP,
      titleAr = "باسمك اللهم أموت وأحيا",
      textAr = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
      repeatCount = 1,
      virtueAr = "كان النبي ﷺ إذا أخذ مضجعه قال هذه الكلمات المباركة.",
      referenceAr = "صحيح البخاري (٦٣٢٤)",
      isEssential = true,
    ),
    DhikrItem(
      id = "sleep_aslamtu_wajhi",
      category = AdhkarCategory.SLEEP,
      titleAr = "أسلمت نفسي إليك",
      textAr = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ.",
      repeatCount = 1,
      virtueAr = "إن متّ من ليلتك متّ على الفطرة.",
      referenceAr = "صحيح البخاري (٦٣١١) ومسلم (٢٧١٠)",
      isEssential = true,
    ),
    DhikrItem(
      id = "sleep_tasbih_fatimah",
      category = AdhkarCategory.SLEEP,
      titleAr = "تسبيح النوم (تسبيح فاطمة)",
      textAr = "سُبْحَانَ اللَّهِ (ثلاثاً وثلاثين)، وَالْحَمْدُ لِلَّهِ (ثلاثاً وثلاثين)، وَاللَّهُ أَكْبَرُ (أربعاً وثلاثين).",
      repeatCount = 1,
      virtueAr = "خيرٌ لكما من خادم، ويقوّي البدن والروح.",
      referenceAr = "صحيح البخاري (٣١١٣) ومسلم (٢٧٢٧)",
      isEssential = true,
    ),
    DhikrItem(
      id = "sleep_qini_adhabaka",
      category = AdhkarCategory.SLEEP,
      titleAr = "رب قني عذابك يوم تبعث عبادك",
      textAr = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
      repeatCount = 3,
      virtueAr = "كان يضع يده اليمنى تحت خده الأيمن ويقولها عند المنام.",
      referenceAr = "سنن أبي داود والترمذي (صحيح)",
      isEssential = false,
    ),

    // أذكار الاستيقاظ
    DhikrItem(
      id = "wake_alhamdulillah",
      category = AdhkarCategory.WAKE_UP,
      titleAr = "الحمد لله الذي أحيانا بعد ما أماتنا",
      textAr = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
      repeatCount = 1,
      virtueAr = "أول ما يلهج به لسان المؤمن عند استيقاظه من منامه.",
      referenceAr = "صحيح البخاري (٦٣١٢)",
      isEssential = true,
    ),
    DhikrItem(
      id = "wake_afani_jasadi",
      category = AdhkarCategory.WAKE_UP,
      titleAr = "الحمد لله الذي عافاني في جسدي",
      textAr = "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ.",
      repeatCount = 1,
      virtueAr = "استشعار نعمة العافية والإذن بذكر الله في يوم جديد.",
      referenceAr = "سنن الترمذي (٣٤٠١)",
      isEssential = true,
    ),
    DhikrItem(
      id = "wake_taar_min_allayl",
      category = AdhkarCategory.WAKE_UP,
      titleAr = "من تعارّ من الليل",
      textAr = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، الْحَمْدُ لِلَّهِ، وَسُبْحَانَ اللَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، اللَّهُمَّ اغْفِرْ لِي.",
      repeatCount = 1,
      virtueAr = "من قالها إذا انتبه من الليل ثم دعا استجيب له.",
      referenceAr = "صحيح البخاري (١١٥٤)",
      isEssential = false,
    ),

    // أذكار بعد الصلاة
    DhikrItem(
      id = "after_prayer_istighfar",
      category = AdhkarCategory.AFTER_PRAYER,
      titleAr = "الاستغفار والسلام دبر الصلاة",
      textAr = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
      repeatCount = 1,
      virtueAr = "أول ذكر بعد التسليم من الصلاة المفروضة.",
      referenceAr = "صحيح مسلم (٥٩١)",
      isEssential = true,
    ),
    DhikrItem(
      id = "after_prayer_muadh",
      category = AdhkarCategory.AFTER_PRAYER,
      titleAr = "اللهم أعني على ذكرك وشكرك",
      textAr = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
      repeatCount = 1,
      virtueAr = "وصية النبي ﷺ الخاصة لمعاذ بن جبل دبر كل صلاة.",
      referenceAr = "سنن أبي داود (١٥٢٢) صحيح",
      isEssential = true,
    ),
    DhikrItem(
      id = "after_prayer_tasbih",
      category = AdhkarCategory.AFTER_PRAYER,
      titleAr = "المعقبات دبر كل صلاة",
      textAr = "سُبْحَانَ اللَّهِ (٣٣)، وَالْحَمْدُ لِلَّهِ (٣٣)، وَاللَّهُ أَكْبَرُ (٣٣)، وَتَمَامُ الْمِائَةِ: لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
      repeatCount = 1,
      virtueAr = "غفرت خطاياه وإن كانت مثل زبد البحر.",
      referenceAr = "صحيح مسلم (٥٩٧)",
      isEssential = true,
    ),

    // جوامع الذكر
    DhikrItem(
      id = "general_kalimatan",
      category = AdhkarCategory.GENERAL_DHIKR,
      titleAr = "كلمتان خفيفتان على اللسان",
      textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ.",
      repeatCount = 3,
      virtueAr = "خفيفتان على اللسان ثقيلتان في الميزان حبيبتان إلى الرحمن.",
      referenceAr = "صحيح البخاري (٦٤٠٦) ومسلم",
      isEssential = true,
    ),
    DhikrItem(
      id = "general_salawat",
      category = AdhkarCategory.GENERAL_DHIKR,
      titleAr = "الصلاة على النبي ﷺ",
      textAr = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ.",
      repeatCount = 10,
      virtueAr = "من صلى عليّ صلاة صلى الله عليه بها عشراً.",
      referenceAr = "صحيح مسلم (٤٠٨)",
      isEssential = true,
    ),
    DhikrItem(
      id = "general_hawqalah",
      category = AdhkarCategory.GENERAL_DHIKR,
      titleAr = "كنز من كنوز الجنة",
      textAr = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ.",
      repeatCount = 3,
      virtueAr = "ألا أدلك على كنز من كنوز الجنة؟ لا حول ولا قوة إلا بالله.",
      referenceAr = "صحيح البخاري (٦٣٨٤) ومسلم",
      isEssential = true,
    ),
    DhikrItem(
      id = "general_alhamdu_baqiyat",
      category = AdhkarCategory.GENERAL_DHIKR,
      titleAr = "الباقيات الصالحات",
      textAr = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ.",
      repeatCount = 3,
      virtueAr = "أحب الكلام إلى الله أربع: سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر.",
      referenceAr = "صحيح مسلم (٢١٣٧)",
      isEssential = false,
    ),
  )

  fun filterAdhkar(category: AdhkarCategory, essentialOnly: Boolean): List<DhikrItem> {
    return allAdhkar.filter { item ->
      val catMatch = category == AdhkarCategory.ALL || item.category == category
      val essMatch = !essentialOnly || item.isEssential
      catMatch && essMatch
    }
  }

  fun pickPopupDhikr(essentialOnly: Boolean, seed: Int = (System.currentTimeMillis() / 1000L).toInt()): DhikrItem {
    val pool = allAdhkar.filter { !essentialOnly || it.isEssential }.ifEmpty { allAdhkar }
    val idx = kotlin.math.abs(seed) % pool.size
    return pool[idx]
  }
}
