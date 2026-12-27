package com.hamidiqbal.noorbee.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * Daily Duas, part 2: the four remaining Kalimas and daily duas from the Quran and the hadith
 * collections (the same duas gathered in Hisn al-Muslim). The Arabic is the wording of the source;
 * the Urdu meanings are written for this app.
 *
 * Transliteration style (all duas): long vowels doubled (aa, ee, oo), ' for the letter 'ayn,
 * hamzat al-wasl dropped as it is read (Rabbir-hamhumaa), and the stop form at the end.
 */

/** Duas are grouped in five levels (they used to be grouped by age 3 to 8). */
val duaLevels = listOf(1, 2, 3, 4, 5)

val duaLevelTitle = mapOf(
    1 to "Kalimas & first duas",
    2 to "Home & everyday",
    3 to "Wudu, mosque & salah",
    4 to "Outside & feelings",
    5 to "Bigger duas",
)

val duaLevelTitleUrdu = mapOf(
    1 to "کلمے اور پہلی دعائیں",
    2 to "گھر اور روزمرہ",
    3 to "وضو، مسجد اور نماز",
    4 to "باہر اور احساسات",
    5 to "بڑی دعائیں",
)

/** The level a child starts on, from their age. */
fun duaLevelForAge(age: Int): Int = when {
    age <= 4 -> 1
    age == 5 -> 2
    age == 6 -> 3
    age == 7 -> 4
    else -> 5
}

/** Which level each dua is in, in the order they are shown. */
val duaLevelOrder: Map<Int, List<String>> = mapOf(
    1 to listOf("first_kalima", "second_kalima", "third_kalima", "fourth_kalima", "fifth_kalima", "sixth_kalima",
        "before_eating", "after_eating", "before_sleeping", "waking_up"),
    2 to listOf("salam", "entering_home", "leaving_home", "toilet_enter", "toilet_leave", "putting_clothes",
        "mirror", "drinking_milk", "sneezing_manners", "jazakallah"),
    3 to listOf("before_wudu", "after_wudu", "after_azan", "entering_mosque", "leaving_mosque", "after_salah",
        "parents_dua", "seeking_knowledge", "master_dua", "protection_harm"),
    4 to listOf("morning", "evening", "travel", "rain", "anger", "visiting_sick", "good_news", "distress",
        "trust_and_courage", "patience_ease"),
    5 to listOf("forgiveness_parents", "steadfast_heart", "gratitude_thanks", "moses_speech", "beneficial_knowledge",
        "protection_lazy", "light_paths", "sayyid_istighfar"),
)

val extraDuaSources: Map<String, String> = mapOf(
    "third_kalima" to "Traditional Kalima; its words are in Sahih Muslim 2695 and Sahih al-Bukhari 6384",
    "fourth_kalima" to "Traditional Kalima; most of its words are in Jami' at-Tirmidhi 3428",
    "fifth_kalima" to "Traditional Kalima taught in South Asia (words of istighfar)",
    "sixth_kalima" to "Traditional Kalima; it begins with the dua in al-Adab al-Mufrad 716",
    "salam" to "Sunan Abu Dawud 5195, Jami' at-Tirmidhi 2689",
    "toilet_enter" to "Sahih al-Bukhari 142, Sahih Muslim 375; Bismillah: Jami' at-Tirmidhi 606",
    "toilet_leave" to "Sunan Abu Dawud 30, Jami' at-Tirmidhi 7",
    "mirror" to "Musnad Ahmad 3823",
    "jazakallah" to "Jami' at-Tirmidhi 2035",
    "before_wudu" to "Sunan Abu Dawud 101",
    "after_wudu" to "Sahih Muslim 234; last part: Jami' at-Tirmidhi 55",
    "after_azan" to "Sahih al-Bukhari 614",
    "after_salah" to "Sahih Muslim 591",
    "morning" to "Jami' at-Tirmidhi 3391",
    "evening" to "Jami' at-Tirmidhi 3391",
    "travel" to "Quran 43:13–14 (Sunan Abu Dawud 2602)",
    "rain" to "Sahih al-Bukhari 1032",
    "anger" to "Sahih al-Bukhari 3282",
    "visiting_sick" to "Sahih al-Bukhari 3616",
    "good_news" to "Sunan Ibn Majah 3803",
    "distress" to "Quran 21:87 (Jami' at-Tirmidhi 3505)",
    "sayyid_istighfar" to "Sahih al-Bukhari 6306",
)

val extraDuaAyahs: Map<String, List<Pair<Int, Int>>> = mapOf(
    "travel" to listOf(43 to 13, 43 to 14),
    "distress" to listOf(21 to 87),
)

private fun dua(
    id: String, title: String, arabTitle: String, emoji: String, arabic: String, transliteration: String,
    english: String, tip: String, arabTip: String, accent: Long, card: Long,
) = SupplicationItem(id, title, arabTitle, emoji, arabic, transliteration, english, tip, arabTip, Color(accent), Color(card))

val extraDuaItems: List<SupplicationItem> = listOf(
    dua("third_kalima", "Third Kalima: Tamjeed ✨", "الكلمة الثالثة: التمجيد ✨", "✨",
        "سُبْحَانَ اللّٰهِ وَالْحَمْدُ لِلّٰهِ وَلَا إِلٰهَ إِلَّا اللّٰهُ وَاللّٰهُ أَكْبَرُ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللّٰهِ الْعَلِيِّ الْعَظِيمِ",
        "Subhaanallaahi wal-hamdu lillaahi wa laa ilaaha illallaahu wallaahu akbar, wa laa hawla wa laa quwwata illaa billaahil-'aliyyil-'azeem",
        "Glory be to Allah, all praise is for Allah, there is no god but Allah, and Allah is the Greatest. There is no power and no strength except with Allah, the Most High, the Most Great",
        "Words that praise Allah: SubhanAllah, Alhamdulillah, La ilaha illallah, Allahu Akbar! 🌟",
        "كلمات تُمجِّد الله: سبحان الله والحمد لله ولا إله إلا الله والله أكبر 🌟", 0xFF00897B, 0xFFE0F2F1),
    dua("fourth_kalima", "Fourth Kalima: Tawheed ☝️", "الكلمة الرابعة: التوحيد ☝️", "🌍",
        "لَا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، يُحْيِي وَيُمِيتُ، وَهُوَ حَيٌّ لَا يَمُوتُ أَبَدًا أَبَدًا، ذُو الْجَلَالِ وَالْإِكْرَامِ، بِيَدِهِ الْخَيْرُ، وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
        "Laa ilaaha illallaahu wahdahoo laa shareeka lah, lahul-mulku wa lahul-hamd, yuhyee wa yumeet, wa Huwa hayyul-laa yamootu abadan abadaa, dhul-jalaali wal-ikraam, biyadihil-khayr, wa Huwa 'alaa kulli shay'in qadeer",
        "There is no god but Allah, alone, with no partner. His is the kingdom and His is all praise. He gives life and gives death, and He is Ever-Living and will never die. He is the Lord of majesty and honour; all good is in His hand, and He has power over everything",
        "Allah is One, Ever-Living, and all good is in His hand! 🌍",
        "الله واحد حي لا يموت، بيده الخير 🌍", 0xFF3949AB, 0xFFE8EAF6),
    dua("fifth_kalima", "Fifth Kalima: Istighfar 🤲", "الكلمة الخامسة: الاستغفار 🤲", "🤲",
        "أَسْتَغْفِرُ اللّٰهَ رَبِّي مِنْ كُلِّ ذَنْبٍ أَذْنَبْتُهُ عَمْدًا أَوْ خَطَأً، سِرًّا أَوْ عَلَانِيَةً، وَأَتُوبُ إِلَيْهِ مِنَ الذَّنْبِ الَّذِي أَعْلَمُ، وَمِنَ الذَّنْبِ الَّذِي لَا أَعْلَمُ، إِنَّكَ أَنْتَ عَلَّامُ الْغُيُوبِ، وَسَتَّارُ الْعُيُوبِ، وَغَفَّارُ الذُّنُوبِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللّٰهِ الْعَلِيِّ الْعَظِيمِ",
        "Astaghfirullaaha Rabbee min kulli dhambin adhnabtuhoo 'amdan aw khata'aa, sirran aw 'alaaniyah, wa atoobu ilayhi minadh-dhambil-ladhee a'lam, wa minadh-dhambil-ladhee laa a'lam, innaka Anta 'allaamul-ghuyoob, wa sattaarul-'uyoob, wa ghaffaarudh-dhunoob, wa laa hawla wa laa quwwata illaa billaahil-'aliyyil-'azeem",
        "I ask forgiveness from Allah, my Lord, for every sin I did on purpose or by mistake, in secret or openly, and I turn to Him in repentance from the sin I know and the sin I do not know. You are the Knower of the unseen, the Hider of faults and the Forgiver of sins. There is no power and no strength except with Allah, the Most High, the Most Great",
        "Say sorry to Allah — He loves to forgive! 💚",
        "اطلب المغفرة من الله، فهو يحب أن يغفر 💚", 0xFF2E7D32, 0xFFF1F8E9),
    dua("sixth_kalima", "Sixth Kalima: Radd-e-Kufr 🛡️", "الكلمة السادسة: رد الكفر 🛡️", "🛡️",
        "اللّٰهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ أَنْ أُشْرِكَ بِكَ شَيْئًا وَأَنَا أَعْلَمُ بِهِ، وَأَسْتَغْفِرُكَ لِمَا لَا أَعْلَمُ بِهِ، تُبْتُ عَنْهُ، وَتَبَرَّأْتُ مِنَ الْكُفْرِ وَالشِّرْكِ وَالْكِذْبِ وَالْغِيبَةِ وَالْبِدْعَةِ وَالنَّمِيمَةِ وَالْفَوَاحِشِ وَالْبُهْتَانِ وَالْمَعَاصِي كُلِّهَا، وَأَسْلَمْتُ، وَأَقُولُ: لَا إِلٰهَ إِلَّا اللّٰهُ مُحَمَّدٌ رَسُولُ اللّٰهِ",
        "Allaahumma innee a'oodhu bika min an ushrika bika shay'aw-wa ana a'lamu bih, wa astaghfiruka limaa laa a'lamu bih, tubtu 'anhu, wa tabarra'tu minal-kufri wash-shirki wal-kidhbi wal-gheebati wal-bid'ati wan-nameemati wal-fawaahishi wal-buhtaani wal-ma'aasee kullihaa, wa aslamtu, wa aqoolu: laa ilaaha illallaahu Muhammadur-Rasoolullaah",
        "O Allah, I seek Your protection from knowingly making anything a partner with You, and I ask Your forgiveness for what I do not know. I turn away from it, and I free myself from disbelief, shirk, lying, backbiting, bad innovation, telling tales, shameful deeds, false blame and all sins. I accept Islam and I say: there is no god but Allah, Muhammad is the Messenger of Allah",
        "Keep your heart clean and close to Allah! 🛡️",
        "احفظ قلبك نقيًّا قريبًا من الله 🛡️", 0xFF6D4C41, 0xFFEFEBE9),
    dua("salam", "Greeting: Salam 👋", "التحية: السلام 👋", "👋",
        "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللّٰهِ وَبَرَكَاتُهُ",
        "As-salaamu 'alaykum wa rahmatullaahi wa barakaatuh",
        "Peace be upon you, and the mercy of Allah and His blessings",
        "Say Salam first when you meet someone. The reply is: Wa 'alaykumus-salaam wa rahmatullaahi wa barakaatuh 👋",
        "ابدأ بالسلام، والرد: وعليكم السلام ورحمة الله وبركاته 👋", 0xFF0277BD, 0xFFE1F5FE),
    dua("toilet_enter", "Entering the Toilet 🚻", "دخول الخلاء 🚻", "🚻",
        "بِسْمِ اللّٰهِ، اللّٰهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ",
        "Bismillaah, Allaahumma innee a'oodhu bika minal-khubuthi wal-khabaa'ith",
        "In the name of Allah. O Allah, I seek Your protection from the bad male and female jinn",
        "Say it before you go in, and step in with your left foot 🦶",
        "قلها قبل الدخول، وادخل بالقدم اليسرى 🦶", 0xFF546E7A, 0xFFECEFF1),
    dua("toilet_leave", "Leaving the Toilet 🚪", "الخروج من الخلاء 🚪", "✨",
        "غُفْرَانَكَ",
        "Ghufraanak",
        "(O Allah,) I ask You for Your forgiveness",
        "Step out with your right foot and say Ghufraanak ✨",
        "اخرج بالقدم اليمنى وقل: غفرانك ✨", 0xFF546E7A, 0xFFECEFF1),
    dua("mirror", "Looking in the Mirror 🪞", "النظر في المرآة 🪞", "🪞",
        "اللّٰهُمَّ أَنْتَ حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي",
        "Allaahumma Anta hassanta khalqee fa-hassin khuluqee",
        "O Allah, You made my body beautiful, so make my manners beautiful too",
        "Allah made you beautiful — ask Him for beautiful manners too! 😊",
        "الله أحسن خَلقك، فاسأله حُسن الخُلُق 😊", 0xFFD81B60, 0xFFFCE4EC),
    dua("jazakallah", "Saying Thank You 💝", "الشكر للناس 💝", "💝",
        "جَزَاكَ اللّٰهُ خَيْرًا",
        "Jazaakallaahu khayraa",
        "May Allah reward you with good",
        "When someone helps you, thank them with this dua 💝",
        "إذا ساعدك أحد فقل له: جزاك الله خيرًا 💝", 0xFFE65100, 0xFFFFF3E0),
    dua("before_wudu", "Before Wudu 💧", "قبل الوضوء 💧", "💧",
        "بِسْمِ اللّٰهِ",
        "Bismillaah",
        "In the name of Allah",
        "Start every wudu with Bismillah 💧",
        "ابدأ وضوءك بـ بسم الله 💧", 0xFF0288D1, 0xFFE1F5FE),
    dua("after_wudu", "After Wudu 🌊", "بعد الوضوء 🌊", "🌊",
        "أَشْهَدُ أَنْ لَا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللّٰهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
        "Ash-hadu al-laa ilaaha illallaahu wahdahoo laa shareeka lah, wa ash-hadu anna Muhammadan 'abduhoo wa Rasooluh, Allaahummaj-'alnee minat-tawwaabeena waj-'alnee minal-mutatahhireen",
        "I bear witness that there is no god but Allah, alone, with no partner, and I bear witness that Muhammad is His servant and Messenger. O Allah, make me one of those who repent often, and make me one of those who keep themselves pure",
        "The eight gates of Jannah are opened for the one who says this after a good wudu 🌊",
        "تُفتح أبواب الجنة الثمانية لمن قالها بعد وضوء حسن 🌊", 0xFF0277BD, 0xFFE3F2FD),
    dua("after_azan", "After the Azan 📢", "بعد الأذان 📢", "📢",
        "اللّٰهُمَّ رَبَّ هٰذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ",
        "Allaahumma Rabba haadhihid-da'watit-taammah, was-salaatil-qaa'imah, aati Muhammadanil-waseelata wal-fadeelah, wab-'ath-hu maqaamam-mahmoodanil-ladhee wa'adtah",
        "O Allah, Lord of this perfect call and of the prayer about to begin, give Muhammad the Waseelah and the high rank, and raise him to the praised station that You promised him",
        "Repeat the words of the Azan, then say this dua 📢",
        "ردِّد مع المؤذن ثم قل هذا الدعاء 📢", 0xFF5E35B1, 0xFFEDE7F6),
    dua("after_salah", "After Salah 🕋", "بعد الصلاة 🕋", "🕋",
        "أَسْتَغْفِرُ اللّٰهَ، أَسْتَغْفِرُ اللّٰهَ، أَسْتَغْفِرُ اللّٰهَ، اللّٰهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
        "Astaghfirullaah, astaghfirullaah, astaghfirullaah. Allaahumma Antas-salaamu wa minkas-salaam, tabaarakta yaa dhal-jalaali wal-ikraam",
        "I ask Allah for forgiveness (three times). O Allah, You are Peace and from You comes peace. Blessed are You, O Owner of majesty and honour",
        "Say it right after the salam at the end of every salah 🕋",
        "قلها بعد السلام من كل صلاة 🕋", 0xFF37474F, 0xFFECEFF1),
    dua("morning", "Morning Dua 🌅", "دعاء الصباح 🌅", "🌅",
        "اللّٰهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
        "Allaahumma bika asbahnaa, wa bika amsaynaa, wa bika nahyaa, wa bika namootu, wa ilaykan-nushoor",
        "O Allah, by You we enter the morning and by You we enter the evening, by You we live and by You we die, and to You is the rising",
        "Start your morning by remembering Allah 🌅",
        "ابدأ صباحك بذكر الله 🌅", 0xFFF9A825, 0xFFFFFDE7),
    dua("evening", "Evening Dua 🌆", "دعاء المساء 🌆", "🌆",
        "اللّٰهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
        "Allaahumma bika amsaynaa, wa bika asbahnaa, wa bika nahyaa, wa bika namootu, wa ilaykal-maseer",
        "O Allah, by You we enter the evening and by You we enter the morning, by You we live and by You we die, and to You is the return",
        "Say it when the sun goes down 🌆",
        "قلها عند غروب الشمس 🌆", 0xFFEF6C00, 0xFFFFF3E0),
    dua("travel", "Riding & Travelling 🚗", "دعاء الركوب والسفر 🚗", "🚗",
        "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَىٰ رَبِّنَا لَمُنْقَلِبُونَ",
        "Subhaanal-ladhee sakhkhara lanaa haadhaa wa maa kunnaa lahoo muqrineen, wa innaa ilaa Rabbinaa lamunqaliboon",
        "Glory be to the One who made this easy for us to use, for we could never have done it ourselves, and to our Lord we will surely return",
        "Say it when you sit in a car, bus, train or plane 🚗✈️",
        "قلها إذا ركبت السيارة أو الحافلة أو الطائرة 🚗✈️", 0xFF1565C0, 0xFFE3F2FD),
    dua("rain", "When It Rains 🌧️", "عند نزول المطر 🌧️", "🌧️",
        "اللّٰهُمَّ صَيِّبًا نَافِعًا",
        "Allaahumma sayyiban naafi'aa",
        "O Allah, make it a rain that brings benefit",
        "Rain is a mercy from Allah — ask Him to make it helpful 🌧️🌱",
        "المطر رحمة من الله، فاسأله أن يكون نافعًا 🌧️🌱", 0xFF0097A7, 0xFFE0F7FA),
    dua("anger", "When Angry 😤", "عند الغضب 😤", "😤",
        "أَعُوذُ بِاللّٰهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
        "A'oodhu billaahi minash-shaytaanir-rajeem",
        "I seek the protection of Allah from Shaytan, the rejected one",
        "Feeling angry? Say this, stay calm, and sit down if you are standing 🧘",
        "إذا غضبت فقلها واهدأ، واجلس إن كنت قائمًا 🧘", 0xFFC62828, 0xFFFFEBEE),
    dua("visiting_sick", "Visiting Someone Ill 🤒", "عيادة المريض 🤒", "🤒",
        "لَا بَأْسَ، طَهُورٌ إِنْ شَاءَ اللّٰهُ",
        "Laa ba's, tahoorun in shaa' Allaah",
        "No harm (to you); it is a cleansing (of sins), if Allah wills",
        "Visit people who are ill and make them smile 💐",
        "زُر المريض وأدخل السرور على قلبه 💐", 0xFF7CB342, 0xFFF1F8E9),
    dua("good_news", "When Something Good Happens 🎉", "عند الفرح 🎉", "🎉",
        "الْحَمْدُ لِلّٰهِ الَّذِي بِنِعْمَتِهِ تَتِمُّ الصَّالِحَاتُ",
        "Alhamdu lillaahil-ladhee bi-ni'matihee tatimmus-saalihaat",
        "All praise is for Allah, by whose blessing good things are completed",
        "Got good news? Thank Allah first! 🎉",
        "إذا جاءك خبر سار فاحمد الله أولًا 🎉", 0xFFAB47BC, 0xFFF3E5F5),
    dua("distress", "When Worried 😟", "عند الكرب 😟", "😟",
        "لَا إِلٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
        "Laa ilaaha illaa Anta subhaanaka innee kuntu minaz-zaalimeen",
        "There is no god but You; glory be to You. I have certainly been one of the wrongdoers",
        "Prophet Yunus (AS) said this inside the whale, and Allah saved him 🐋",
        "دعا بها يونس عليه السلام في بطن الحوت فنجّاه الله 🐋", 0xFF00695C, 0xFFE0F2F1),
    dua("sayyid_istighfar", "The Best Istighfar 👑", "سيد الاستغفار 👑", "👑",
        "اللّٰهُمَّ أَنْتَ رَبِّي، لَا إِلٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي، فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
        "Allaahumma Anta Rabbee, laa ilaaha illaa Ant, khalaqtanee wa ana 'abduk, wa ana 'alaa 'ahdika wa wa'dika mas-tata't, a'oodhu bika min sharri maa sana't, aboo'u laka bi-ni'matika 'alayya, wa aboo'u laka bi-dhambee, faghfir lee, fa-innahoo laa yaghfirudh-dhunooba illaa Ant",
        "O Allah, You are my Lord; there is no god but You. You created me and I am Your servant, and I keep Your covenant and promise as much as I can. I seek Your protection from the evil of what I have done. I admit Your blessings upon me and I admit my sin, so forgive me, for no one forgives sins except You",
        "The Prophet ﷺ called this the best way to ask for forgiveness — say it morning and evening 👑",
        "قال النبي ﷺ إنه سيد الاستغفار؛ قله صباحًا ومساءً 👑", 0xFF4527A0, 0xFFEDE7F6),
)

/** Urdu meaning of every dua, shown under the English meaning. Written for this app. */
val duaUrdu: Map<String, String> = mapOf(
    "first_kalima" to "اللہ کے سوا کوئی معبود نہیں، محمد ﷺ اللہ کے رسول ہیں۔",
    "second_kalima" to "میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے، اس کا کوئی شریک نہیں، اور میں گواہی دیتا ہوں کہ محمد ﷺ اس کے بندے اور رسول ہیں۔",
    "third_kalima" to "اللہ پاک ہے، سب تعریفیں اللہ کے لیے ہیں، اللہ کے سوا کوئی معبود نہیں اور اللہ سب سے بڑا ہے۔ گناہ سے بچنے کی طاقت اور نیکی کرنے کی قوت صرف اللہ ہی کی طرف سے ہے جو بلند اور عظمت والا ہے۔",
    "fourth_kalima" to "اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے، اس کا کوئی شریک نہیں۔ اسی کی بادشاہی ہے اور اسی کے لیے سب تعریف ہے۔ وہی زندگی دیتا ہے اور وہی موت دیتا ہے، اور وہ ہمیشہ زندہ ہے، اسے کبھی موت نہیں آئے گی۔ وہ بڑی شان اور عزت والا ہے، ہر بھلائی اسی کے ہاتھ میں ہے اور وہ ہر چیز پر قادر ہے۔",
    "fifth_kalima" to "میں اللہ سے معافی مانگتا ہوں جو میرا رب ہے، ہر اس گناہ کی جو میں نے جان بوجھ کر یا بھول کر کیا، چھپ کر یا کھلم کھلا، اور میں اس کی طرف توبہ کرتا ہوں اس گناہ سے جو میں جانتا ہوں اور اس گناہ سے جو میں نہیں جانتا۔ بے شک تو ہی غیب کی باتیں جاننے والا، عیبوں کو چھپانے والا اور گناہوں کو بخشنے والا ہے۔ اور گناہ سے بچنے کی طاقت اور نیکی کی قوت صرف اللہ ہی سے ہے جو بلند اور عظمت والا ہے۔",
    "sixth_kalima" to "اے اللہ! میں تیری پناہ چاہتا ہوں اس بات سے کہ میں جانتے بوجھتے کسی چیز کو تیرا شریک بناؤں، اور تجھ سے معافی مانگتا ہوں اس (گناہ) کی جسے میں نہیں جانتا۔ میں نے اس سے توبہ کی، اور میں کفر، شرک، جھوٹ، غیبت، بدعت، چغلی، بے حیائی کے کاموں، بہتان اور ہر قسم کے گناہوں سے بیزار ہوا۔ میں اسلام لایا اور کہتا ہوں: اللہ کے سوا کوئی معبود نہیں، محمد ﷺ اللہ کے رسول ہیں۔",
    "before_eating" to "اللہ کے نام سے جو بہت مہربان، نہایت رحم والا ہے۔",
    "after_eating" to "سب تعریف اللہ کے لیے ہے جس نے مجھے یہ کھلایا اور میری کسی طاقت اور قوت کے بغیر مجھے یہ رزق دیا۔",
    "before_sleeping" to "اے اللہ! تیرے ہی نام کے ساتھ میں مرتا (سوتا) ہوں اور جیتا (جاگتا) ہوں۔",
    "waking_up" to "سب تعریف اللہ کے لیے ہے جس نے ہمیں موت (نیند) کے بعد زندگی دی، اور اسی کی طرف اٹھ کر جانا ہے۔",
    "salam" to "تم پر سلامتی ہو، اور اللہ کی رحمت اور اس کی برکتیں ہوں۔",
    "entering_home" to "اللہ کے نام سے ہم داخل ہوئے، اللہ کے نام سے ہم نکلے، اور اپنے رب اللہ ہی پر ہم نے بھروسہ کیا۔",
    "leaving_home" to "اللہ کے نام سے (نکلتا ہوں)، میں نے اللہ پر بھروسہ کیا۔ گناہ سے بچنے کی طاقت اور نیکی کی قوت صرف اللہ ہی کی مدد سے ہے۔",
    "toilet_enter" to "اللہ کے نام سے۔ اے اللہ! میں ناپاک جنوں (نر اور مادہ) سے تیری پناہ چاہتا ہوں۔",
    "toilet_leave" to "(اے اللہ!) میں تجھ سے بخشش مانگتا ہوں۔",
    "putting_clothes" to "سب تعریف اللہ کے لیے ہے جس نے مجھے یہ کپڑا پہنایا اور میری کسی طاقت اور قوت کے بغیر مجھے یہ عطا کیا۔",
    "mirror" to "اے اللہ! تو نے میری صورت اچھی بنائی، تو میرے اخلاق بھی اچھے بنا دے۔",
    "drinking_milk" to "اے اللہ! ہمارے لیے اس میں برکت دے اور ہمیں اور زیادہ عطا فرما۔",
    "sneezing_manners" to "سب تعریف اللہ کے لیے ہے۔",
    "jazakallah" to "اللہ تمہیں بہترین بدلہ دے۔",
    "before_wudu" to "اللہ کے نام سے۔",
    "after_wudu" to "میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے، اس کا کوئی شریک نہیں، اور میں گواہی دیتا ہوں کہ محمد ﷺ اس کے بندے اور رسول ہیں۔ اے اللہ! مجھے بہت توبہ کرنے والوں میں سے بنا اور پاک صاف رہنے والوں میں سے بنا۔",
    "after_azan" to "اے اللہ! اس مکمل پکار اور قائم ہونے والی نماز کے رب! محمد ﷺ کو وسیلہ اور فضیلت عطا فرما، اور انہیں اس مقامِ محمود پر پہنچا جس کا تو نے ان سے وعدہ کیا ہے۔",
    "entering_mosque" to "اے اللہ! میرے لیے اپنی رحمت کے دروازے کھول دے۔",
    "leaving_mosque" to "اے اللہ! میں تجھ سے تیرا فضل مانگتا ہوں۔",
    "after_salah" to "میں اللہ سے بخشش مانگتا ہوں (تین بار)۔ اے اللہ! تو سلامتی والا ہے اور تجھ ہی سے سلامتی ہے، تو بڑی برکت والا ہے، اے بڑی شان اور عزت والے!",
    "parents_dua" to "اے میرے رب! ان دونوں (ماں باپ) پر رحم فرما، جیسے انہوں نے بچپن میں مجھے پالا۔",
    "seeking_knowledge" to "اے میرے رب! میرے علم میں اضافہ فرما۔",
    "master_dua" to "اے ہمارے رب! ہمیں دنیا میں بھی بھلائی دے اور آخرت میں بھی بھلائی دے، اور ہمیں آگ کے عذاب سے بچا۔",
    "protection_harm" to "اللہ کے نام سے، جس کے نام کے ساتھ زمین اور آسمان کی کوئی چیز نقصان نہیں پہنچا سکتی، اور وہ سب کچھ سننے والا، سب کچھ جاننے والا ہے۔",
    "morning" to "اے اللہ! تیری ہی مدد سے ہم نے صبح کی اور تیری ہی مدد سے شام کی، تیرے ہی حکم سے ہم جیتے ہیں اور تیرے ہی حکم سے مرتے ہیں، اور تیری ہی طرف اٹھ کر جانا ہے۔",
    "evening" to "اے اللہ! تیری ہی مدد سے ہم نے شام کی اور تیری ہی مدد سے صبح کی، تیرے ہی حکم سے ہم جیتے ہیں اور تیرے ہی حکم سے مرتے ہیں، اور تیری ہی طرف لوٹ کر جانا ہے۔",
    "travel" to "پاک ہے وہ (اللہ) جس نے اسے ہمارے قابو میں کر دیا، ورنہ ہم اسے قابو میں لانے والے نہ تھے، اور بے شک ہم اپنے رب کی طرف لوٹ کر جانے والے ہیں۔",
    "rain" to "اے اللہ! اسے نفع دینے والی بارش بنا دے۔",
    "anger" to "میں مردود شیطان سے اللہ کی پناہ مانگتا ہوں۔",
    "visiting_sick" to "کوئی حرج نہیں، ان شاء اللہ یہ (بیماری گناہوں سے) پاک کرنے والی ہے۔",
    "good_news" to "سب تعریف اللہ کے لیے ہے جس کی نعمت سے سب اچھے کام پورے ہوتے ہیں۔",
    "distress" to "تیرے سوا کوئی معبود نہیں، تو پاک ہے، بے شک میں ہی قصور واروں میں سے تھا۔",
    "trust_and_courage" to "مجھے اللہ کافی ہے، اس کے سوا کوئی معبود نہیں، میں نے اسی پر بھروسہ کیا اور وہ عرشِ عظیم کا رب ہے۔",
    "patience_ease" to "اے میرے رب! میرا سینہ کھول دے اور میرا کام آسان کر دے۔",
    "forgiveness_parents" to "اے ہمارے رب! مجھے، میرے ماں باپ کو اور سب ایمان والوں کو اس دن بخش دے جس دن حساب قائم ہوگا۔",
    "steadfast_heart" to "اے دلوں کو پھیرنے والے! میرے دل کو اپنے دین پر ثابت قدم رکھ۔",
    "gratitude_thanks" to "اے میرے رب! مجھے توفیق دے کہ میں تیری اس نعمت کا شکر ادا کروں جو تو نے مجھ پر کی۔",
    "moses_speech" to "اے میرے رب! میرا سینہ کھول دے، میرا کام آسان کر دے، اور میری زبان کی گرہ کھول دے تاکہ لوگ میری بات سمجھ سکیں۔",
    "beneficial_knowledge" to "اے اللہ! میں تجھ سے نفع دینے والا علم، پاکیزہ رزق اور قبول ہونے والا عمل مانگتا ہوں۔",
    "protection_lazy" to "اے اللہ! میں تیری پناہ چاہتا ہوں بے بسی سے، سستی سے، بزدلی سے، بہت زیادہ بڑھاپے سے اور کنجوسی سے۔",
    "light_paths" to "اے اللہ! میرے دل میں نور کر دے، میری آنکھوں میں نور، میرے کانوں میں نور اور میرے دائیں طرف نور۔",
    "sayyid_istighfar" to "اے اللہ! تو میرا رب ہے، تیرے سوا کوئی معبود نہیں۔ تو نے مجھے پیدا کیا اور میں تیرا بندہ ہوں، اور میں اپنی طاقت کے مطابق تیرے عہد اور وعدے پر قائم ہوں۔ میں اپنے کیے کی برائی سے تیری پناہ مانگتا ہوں۔ میں تیری نعمتوں کا جو مجھ پر ہیں اقرار کرتا ہوں اور اپنے گناہ کا اقرار کرتا ہوں، پس مجھے بخش دے، کیونکہ تیرے سوا کوئی گناہوں کو نہیں بخشتا۔",
)

/**
 * A parent's own voice for a dua. Daily Duas has no built-in voice: a parent can record one
 * (or choose an audio file) for any dua, and remove it again. Files stay on this phone:
 * filesDir/dua_voice/<id>.m4a.
 */
class DuaVoiceStore(private val context: android.content.Context) {
    private var player: android.media.MediaPlayer? = null
    private var recorder: android.media.MediaRecorder? = null
    private var recordingId: String? = null

    private fun dir() = java.io.File(context.filesDir, "dua_voice").apply { mkdirs() }
    fun file(id: String) = java.io.File(dir(), "$id.m4a")
    fun has(id: String) = file(id).let { it.exists() && it.length() > 0 }
    fun count() = dir().listFiles()?.count { it.length() > 0 } ?: 0
    val isRecording get() = recorder != null

    fun play(id: String): Boolean {
        if (!has(id)) return false
        stopPlaying()
        return runCatching {
            player = android.media.MediaPlayer().apply {
                setDataSource(file(id).absolutePath)
                setOnCompletionListener { it.release(); if (player === it) player = null }
                prepare(); start()
            }
            true
        }.getOrDefault(false)
    }

    fun startRecording(id: String): Boolean {
        stopPlaying(); cancelRecording()
        val tmp = java.io.File(dir(), "$id.tmp.m4a")
        return runCatching {
            @Suppress("DEPRECATION")
            val r = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(context) else android.media.MediaRecorder()
            r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(96_000)
            r.setOutputFile(tmp.absolutePath)
            r.prepare(); r.start()
            recorder = r; recordingId = id
            true
        }.getOrElse { cancelRecording(); false }
    }

    /** Stops recording and keeps it as this dua's voice. */
    fun stopRecording(): Boolean {
        val r = recorder ?: return false
        val id = recordingId ?: return false
        recorder = null; recordingId = null
        val tmp = java.io.File(dir(), "$id.tmp.m4a")
        val ok = runCatching { r.stop(); true }.getOrDefault(false)
        r.release()
        return if (ok && tmp.length() > 0) tmp.renameTo(file(id).also { it.delete() }) else { tmp.delete(); false }
    }

    fun cancelRecording() {
        recorder?.let { runCatching { it.stop() }; it.release() }
        recordingId?.let { java.io.File(dir(), "$it.tmp.m4a").delete() }
        recorder = null; recordingId = null
    }

    /** Uses an audio file the parent picked (for example a qari's recording) as this dua's voice. */
    fun importFrom(id: String, uri: android.net.Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)!!.use { input -> file(id).outputStream().use { input.copyTo(it) } }
        has(id)
    }.getOrDefault(false)

    fun remove(id: String) { stopPlaying(); file(id).delete() }

    fun stopPlaying() { player?.let { runCatching { it.stop() }; it.release() }; player = null }

    fun release() { stopPlaying(); cancelRecording() }
}

/** Under each dua: add a parent's voice (record or choose a file), or play / re-record / remove it. */
@androidx.compose.runtime.Composable
fun DuaVoicePanel(item: SupplicationItem, store: DuaVoiceStore, hasVoice: Boolean, onChanged: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var recording by androidx.compose.runtime.remember(item.id) { androidx.compose.runtime.mutableStateOf(false) }
    var message by androidx.compose.runtime.remember(item.id) { androidx.compose.runtime.mutableStateOf<String?>(null) }
    androidx.compose.runtime.DisposableEffect(item.id) { onDispose { if (store.isRecording) store.cancelRecording() } }

    fun start() {
        recording = store.startRecording(item.id)
        message = if (recording) null else "Could not start the microphone."
    }
    val micPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) start() else { message = "Allow the microphone to record a voice." }
    }
    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            message = if (store.importFrom(item.id, uri)) "Voice added." else "Could not use that file."
            onChanged()
        }
    }

    androidx.compose.material3.Card(
        modifier = androidx.compose.ui.Modifier.fillMaxWidth().testTag("dua_voice_panel"),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Color(0xFFFFFBF0)),
        border = androidx.compose.foundation.BorderStroke(1.dp, item.accentColor.copy(alpha = 0.4f))
    ) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(14.dp)) {
            androidx.compose.material3.Text("🎙️ Parent's voice", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 14.sp)
            androidx.compose.material3.Text(
                when {
                    recording -> "Recording… recite the dua, then tap Stop."
                    hasVoice -> "Your voice plays when your child taps this dua."
                    else -> "No voice yet. Record yourself (or choose an audio file) so your child can listen."
                },
                fontSize = 12.sp, color = Color(0xFF5D6B7A)
            )
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(10.dp))
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                modifier = androidx.compose.ui.Modifier.fillMaxWidth()
            ) {
                val mod = androidx.compose.ui.Modifier.weight(1f)
                when {
                    recording -> androidx.compose.material3.Button(
                        onClick = { recording = false; message = if (store.stopRecording()) "Voice saved." else "Nothing was recorded."; onChanged() },
                        modifier = mod.testTag("dua_voice_stop"),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                    ) { androidx.compose.material3.Text("⏹ Stop") }
                    hasVoice -> {
                        androidx.compose.material3.Button(
                            onClick = { store.play(item.id) }, modifier = mod.testTag("dua_voice_play"),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = item.accentColor)
                        ) { androidx.compose.material3.Text("▶ Play") }
                        androidx.compose.material3.OutlinedButton(onClick = {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED) start()
                            else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
                        }, modifier = mod.testTag("dua_voice_rerecord")) { androidx.compose.material3.Text("🎙️ Again") }
                        androidx.compose.material3.OutlinedButton(
                            onClick = { store.remove(item.id); message = "Voice removed."; onChanged() },
                            modifier = mod.testTag("dua_voice_remove")
                        ) { androidx.compose.material3.Text("🗑 Remove") }
                    }
                    else -> {
                        androidx.compose.material3.Button(onClick = {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED) start()
                            else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
                        }, modifier = mod.testTag("dua_voice_add"),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = item.accentColor)
                        ) { androidx.compose.material3.Text("🎙️ Add voice") }
                        androidx.compose.material3.OutlinedButton(
                            onClick = { pickFile.launch(arrayOf("audio/*")) },
                            modifier = mod.testTag("dua_voice_file")
                        ) { androidx.compose.material3.Text("📁 Choose file") }
                    }
                }
            }
            message?.let { note: String ->
                androidx.compose.material3.Text(note, fontSize = 12.sp, color = Color(0xFF2E7D32),
                    modifier = androidx.compose.ui.Modifier.padding(top = 6.dp))
            }
        }
    }
}
