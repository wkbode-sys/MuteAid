package app.muteaid.aac.data

import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.model.SpeakContext

data class LanguagePack(
    val language: AppLanguage,
    val starters: List<String>,
    val contextVocab: Map<SpeakContext, List<String>>,
    val bigrams: Map<String, List<String>>,
    val commonFollowups: List<String>,
    val defaultPhrases: List<SavedPhrase>,
    val previewSentence: String,
    val composerPlaceholder: String
)

/**
 * Built-in offline core vocabularies, context starters, saved phrases, and a 12-language
 * cross-lingual concept table powering Dual-Label / Bilingual Bridge Mode.
 */
object MultilingualData {

    /**
     * Core AAC concept rows across all 12 languages (en, nl, fr, pt, it, ru, hy, am, zh, ja, tr, fa).
     * Used to display native home-language dual labels on predicted word tiles in Bilingual Bridge Mode.
     */
    private val CORE_CONCEPTS: List<Map<AppLanguage, String>> = listOf(
        concept("I", "Ik", "Je", "Ich", "Eu", "Io", "Я", "Ես", "እኔ", "我", "私", "Ben", "من"),
        concept("You", "Jij", "Vous", "Sie", "Você", "Tu", "Вы", "Դուք", "አንተ", "你", "あなた", "Sen", "شما"),
        concept("We", "Wij", "Nous", "Wir", "Nós", "Noi", "Мы", "Մենք", "እኛ", "我们", "私たち", "Biz", "ما"),
        concept("Yes", "Ja", "Oui", "Ja", "Sim", "Sì", "Да", "Այո", "አዎ", "是", "はい", "Evet", "بله"),
        concept("No", "Nee", "Non", "Nein", "Não", "No", "Нет", "Ոչ", "አይ", "不是", "いいえ", "Hayır", "نه"),
        concept("Please", "Alstublieft", "S'il vous plaît", "Bitte", "Por favor", "Per favore", "Пожалуйста", "Խնդրում եմ", "እባክዎ", "请", "お願いします", "Lütfen", "لطفاً"),
        concept("Thank you", "Dank je", "Merci", "Danke", "Obrigado", "Grazie", "Спасибо", "Շնորհակալություն", "አመሰግናለሁ", "谢谢", "ありがとう", "Teşekkürler", "ممنون"),
        concept("Hello", "Hallo", "Bonjour", "Hallo", "Olá", "Ciao", "Привет", "Բարև", "ሰላም", "你好", "こんにちは", "Merhaba", "سلام"),
        concept("Sorry", "Sorry", "Pardon", "Entschuldigung", "Desculpa", "Scusa", "Извините", "Կներեք", "ይቅርታ", "对不起", "すみません", "Özür dilerim", "ببخشید"),
        concept("Excuse me", "Pardon", "Excusez-moi", "Entschuldigung", "Com licença", "Mi scusi", "Простите", "Ներեցեք", "ይቅርታ", "打扰一下", "すみません", "Affedersiniz", "ببخشید"),
        concept("Help", "Help", "Aide", "Hilfe", "Ajuda", "Aiuto", "Помощь", "Օգնություն", "እርዳታ", "帮助", "助けて", "Yardım", "کمک"),
        concept("Need", "Nodig", "Besoin", "Brauche", "Preciso", "Bisogno", "Нужно", "Պետք է", "ያስፈልጋል", "需要", "必要", "Lazım", "نیاز"),
        concept("Want", "Wil", "Veux", "Möchte", "Quero", "Voglio", "Хочу", "Ուզում եմ", "እፈልጋለሁ", "想要", "欲しい", "İstiyorum", "می‌خواهم"),
        concept("Can", "Kan", "Peux", "Kann", "Posso", "Posso", "Могу", "Կարող եմ", "እችላለሁ", "可以", "できます", "Yapabilirim", "می‌توانم"),
        concept("Have", "Heb", "Ai", "Habe", "Tenho", "Ho", "Есть", "Ունեմ", "አለኝ", "有", "ある", "Var", "دارم"),
        concept("Wait", "Wacht", "Attendez", "Warten", "Espere", "Aspetta", "Подождите", "Սպասեք", "ቆዩ", "等一下", "待って", "Bekle", "صبر کن"),
        concept("Stop", "Stop", "Arrêtez", "Stopp", "Pare", "Ferma", "Стоп", "Կանգնեք", "ቁም", "停", "止めて", "Dur", "توقف"),
        concept("Go", "Ga", "Aller", "Gehen", "Ir", "Andare", "Идти", "Գնալ", "ሂድ", "去", "行く", "Git", "برو"),
        concept("Come", "Kom", "Venir", "Kommen", "Vir", "Venire", "Прийти", "Գալ", "ና", "来", "来る", "Gel", "بیا"),
        concept("Good", "Goed", "Bon", "Gut", "Bom", "Buono", "Хорошо", "Լավ", "ጥሩ", "好", "良い", "İyi", "خوب"),
        concept("Okay", "Oké", "D'accord", "Okay", "Tudo bem", "Va bene", "Хорошо", "Լավ", "እሺ", "好的", "大丈夫", "Tamam", "باشه"),
        concept("Now", "Nu", "Maintenant", "Jetzt", "Agora", "Adesso", "Сейчас", "Հիմա", "አሁን", "现在", "今", "Şimdi", "الان"),
        concept("Today", "Vandaag", "Aujourd'hui", "Heute", "Hoje", "Oggi", "Сегодня", "Այսօր", "ዛሬ", "今天", "今日", "Bugün", "امروز"),
        concept("Tomorrow", "Morgen", "Demain", "Morgen", "Amanhã", "Domani", "Завтра", "Վաղը", "ነገ", "明天", "明日", "Yarın", "فردا"),
        concept("Here", "Hier", "Ici", "Hier", "Aqui", "Qui", "Здесь", "Այստեղ", "እዚህ", "这里", "ここ", "Burada", "اینجا"),
        concept("Where", "Waar", "Où", "Wo", "Onde", "Dove", "Где", "Որտեղ", "የት", "哪里", "どこ", "Nerede", "کجا"),
        concept("What", "Wat", "Quoi", "Was", "O quê", "Cosa", "Что", "Ինչ", "ምን", "什么", "何", "Ne", "چه"),
        concept("When", "Wanneer", "Quand", "Wann", "Quando", "Quando", "Когда", "Երբ", "መቼ", "什么时候", "いつ", "Ne zaman", "کی"),
        concept("How", "Hoe", "Comment", "Wie", "Como", "Come", "Как", "Ինչպես", "እንዴት", "怎么", "どうやって", "Nasıl", "چطور"),
        concept("Voice", "Stem", "Voix", "Stimme", "Voz", "Voce", "Голос", "Ձայն", "ድምፅ", "声音", "声", "Ses", "صدا"),
        concept("Water", "Water", "Eau", "Wasser", "Água", "Acqua", "Вода", "Ջուր", "ውሃ", "水", "水", "Su", "آب"),
        concept("Tea", "Thee", "Thé", "Tee", "Chá", "Tè", "Чай", "Թեյ", "ሻይ", "茶", "お茶", "Çay", "چای"),
        concept("Coffee", "Koffie", "Café", "Kaffee", "Café", "Caffè", "Кофе", "Սուրճ", "ቡና", "咖啡", "コーヒー", "Kahve", "قهوه"),
        concept("Food", "Eten", "Nourriture", "Essen", "Comida", "Cibo", "Еда", "Ուտելիք", "ምግብ", "食物", "食べ物", "Yemek", "غذا"),
        concept("Honey", "Honing", "Miel", "Honig", "Mel", "Miele", "Мёд", "Մեղր", "ማር", "蜂蜜", "はちみつ", "Bal", "عسل"),
        concept("Warm", "Warm", "Chaud", "Warm", "Morno", "Caldo", "Тёплый", "Տաք", "ሙቅ", "温热", "温かい", "Ilık", "گرم"),
        concept("Doctor", "Dokter", "Médecin", "Arzt", "Médico", "Medico", "Врач", "Բժիշկ", "ዶክተር", "医生", "医者", "Doktor", "دکتر"),
        concept("Medicine", "Medicijn", "Médicament", "Medizin", "Remédio", "Medicina", "Лекарство", "Դեղ", "መድኃኒት", "药", "薬", "İlaç", "دارو"),
        concept("Pain", "Pijn", "Douleur", "Schmerzen", "Dor", "Dolore", "Боль", "Ցավ", "ህመም", "痛", "痛み", "Ağrı", "درد"),
        concept("Throat", "Keel", "Gorge", "Hals", "Garganta", "Gola", "Горло", "Կոկորդ", "ጉሮሮ", "喉咙", "のど", "Boğaz", "گلو"),
        concept("Hospital", "Ziekenhuis", "Hôpital", "Krankenhaus", "Hospital", "Ospedale", "Больница", "Հիվանդանոց", "ሆስፒታል", "医院", "病院", "Hastane", "بیمارستان"),
        concept("Appointment", "Afspraak", "Rendez-vous", "Termin", "Consulta", "Appuntamento", "Приём", "Հանդիպում", "ቀጠሮ", "预约", "予約", "Randevu", "نوبت"),
        concept("Home", "Thuis", "Maison", "Zuhause", "Casa", "Casa", "Дом", "Տուն", "ቤት", "家", "家", "Ev", "خانه"),
        concept("Family", "Familie", "Famille", "Familie", "Família", "Famiglia", "Семья", "Ընտանիք", "ቤተሰብ", "家人", "家族", "Aile", "خانواده"),
        concept("Friend", "Vriend", "Ami", "Freund", "Amigo", "Amico", "Друг", "Ընկեր", "ጓደኛ", "朋友", "友達", "Arkadaş", "دوست"),
        concept("Phone", "Telefoon", "Téléphone", "Telefon", "Telefone", "Telefono", "Телефон", "Հեռախոս", "ስልክ", "手机", "電話", "Telefon", "تلفن"),
        concept("Bathroom", "Toilet", "Toilettes", "Toilette", "Banheiro", "Bagno", "Туалет", "Զուգարան", "መጸዳጃ", "洗手间", "トイレ", "Tuvalet", "دستشویی"),
        concept("Tired", "Moe", "Fatigué", "Müde", "Cansado", "Stanco", "Устал", "Հոգնած", "ደክሞኛል", "累", "疲れた", "Yorgun", "خسته"),
        concept("Happy", "Blij", "Heureux", "Glücklich", "Feliz", "Felice", "Счастлив", "Ուրախ", "ደስተኛ", "开心", "嬉しい", "Mutlu", "خوشحال"),
        concept("Better", "Beter", "Mieux", "Besser", "Melhor", "Meglio", "Лучше", "Ավելի լավ", "የተሻለ", "更好", "良くなった", "Daha iyi", "بهتر"),
        concept("God", "God", "Dieu", "Gott", "Deus", "Dio", "Бог", "Աստված", "እግዚአብሔር", "上帝", "神様", "Tanrı", "خدا"),
        concept("Pray", "Bidden", "Prier", "Beten", "Orar", "Pregare", "Молиться", "Աղոթել", "ጸሎት", "祷告", "祈る", "Dua", "دعا"),
        concept("Praise", "Prijs", "Louez", "Lob", "Louve", "Lode", "Слава", "Փառք", "ምስጋና", "赞美", "賛美", "Övgü", "ستایش"),
        concept("Bible", "Bijbel", "Bible", "Bibel", "Bíblia", "Bibbia", "Библия", "Աստվածաշունչ", "መጽሐፍ ቅዱስ", "圣经", "聖書", "İncil", "کتاب مقدس"),
        concept("Church", "Kerk", "Église", "Kirche", "Igreja", "Chiesa", "Церковь", "Եկեղեցի", "ቤተክርስቲያን", "教会", "教会", "Kilise", "کلیسا"),
        concept("Amen", "Amen", "Amen", "Amen", "Amém", "Amen", "Аминь", "Ամեն", "አሜን", "阿门", "アーメン", "Amin", "آمین"),
        concept("Bless", "Zegene", "Bénisse", "Segne", "Abençoe", "Benedica", "Благослови", "Օրհնի", "ይባርክ", "祝福", "祝福", "Kutsasın", "برکت"),
        concept("Love", "Liefde", "Amour", "Liebe", "Amor", "Amore", "Любовь", "Սեր", "ፍቅር", "爱", "愛", "Sevgi", "عشق"),
        concept("Peace", "Vrede", "Paix", "Frieden", "Paz", "Pace", "Мир", "Խաղաղություն", "ሰላም", "平安", "平和", "Barış", "آرامش"),
        concept("Work", "Werk", "Travail", "Arbeit", "Trabalho", "Lavoro", "Работа", "Աշխատանք", "ሥራ", "工作", "仕事", "İş", "کار"),
        concept("Call", "Bel", "Appeler", "Anrufen", "Ligar", "Chiamare", "Позвонить", "Զանգել", "ደውል", "打电话", "電話する", "Ara", "زنگ بزن"),
        concept("Message", "Bericht", "Message", "Nachricht", "Mensagem", "Messaggio", "Сообщение", "Հաղորդագրություն", "መልእክት", "消息", "メッセージ", "Mesaj", "پیام"),
        concept("Price", "Prijs", "Prix", "Preis", "Preço", "Prezzo", "Цена", "Գին", "ዋጋ", "价格", "値段", "Fiyat", "قیمت"),
        concept("Card", "Kaart", "Carte", "Karte", "Cartão", "Carta", "Карта", "Քարտ", "ካርድ", "卡", "カード", "Kart", "کارت"),
        concept("Cash", "Contant", "Espèces", "Bargeld", "Dinheiro", "Contanti", "Наличные", "Կանխիկ", "ጥሬ ገንዘብ", "现金", "現金", "Nakit", "نقد"),
        concept("Receipt", "Bon", "Reçu", "Quittung", "Recibo", "Scontrino", "Чек", "Կտրոն", "ደረሰኝ", "收据", "レシート", "Fiş", "رسید"),
        concept("Emergency", "Noodgeval", "Urgence", "Notfall", "Emergência", "Emergenza", "Срочно", "Շտապ", "አስቸኳይ", "紧急", "緊急", "Acil", "اورژانسی"),
        concept("Allergy", "Allergie", "Allergie", "Allergie", "Alergia", "Allergia", "Аллергия", "Ալերգիա", "አለርጂ", "过敏", "アレルギー", "Alerji", "آلرژی"),
        concept("Rest", "Rust", "Repos", "Ruhe", "Descanso", "Riposo", "Отдых", "Հանգիստ", "እረፍት", "休息", "休み", "Dinlenmek", "استراحت"),
        concept("Morning", "Morgen", "Matin", "Morgen", "Manhã", "Mattina", "Утро", "Առավոտ", "ጠዋት", "早上", "朝", "Sabah", "صبح"),
        concept("Evening", "Avond", "Soir", "Abend", "Noite", "Sera", "Вечер", "Երեկո", "ማታ", "晚上", "夜", "Akşam", "شب"),
        concept("Time", "Tijd", "Temps", "Zeit", "Tempo", "Tempo", "Время", "Ժամանակ", "ጊዜ", "时间", "時間", "Zaman", "زمان"),
        concept("Minute", "Minuut", "Minute", "Minute", "Minuto", "Minuto", "Минута", "Րոպե", "ደቂቃ", "分钟", "分", "Dakika", "دقیقه"),
        concept("More", "Meer", "Plus", "Mehr", "Mais", "Più", "Ещё", "Ավելի", "ተጨማሪ", "更多", "もっと", "Daha", "بیشتر"),
        concept("Less", "Minder", "Moins", "Weniger", "Menos", "Meno", "Меньше", "Քիչ", "ያነሰ", "少一点", "少なく", "Daha az", "کمتر"),
        concept("Check", "Rekening", "Addition", "Rechnung", "Conta", "Conto", "Счёт", "Հաշիվ", "ሂሳብ", "买单", "お会計", "Hesap", "صورتحساب")
    )

    private fun concept(
        en: String, nl: String, fr: String, de: String, pt: String, it: String, ru: String,
        hy: String, am: String, zh: String, ja: String, tr: String, fa: String
    ): Map<AppLanguage, String> {
        val vls = when (en) {
            "Hello" -> "Goeiedag"
            "Thank you" -> "Merci"
            "Phone" -> "Gsm"
            "Wait" -> "Momentje"
            "Receipt" -> "Ticketje"
            "Cash" -> "Cash"
            "I have lost my voice, so I'm using this app to speak." -> "Ik ben mijn stem kwijt, dus ik gebruik deze app om te praten."
            "Hold on a second, I'm typing my reply." -> "Een momentje, ik typ mijn antwoord."
            "Thank you so much!" -> "Heel hard bedankt!"
            "God bless you!" -> "God zegene u!"
            else -> nl
        }
        return mapOf(
            AppLanguage.ENGLISH to en,
            AppLanguage.FLEMISH to vls,
            AppLanguage.DUTCH to nl,
            AppLanguage.FRENCH to fr,
            AppLanguage.GERMAN to de,
            AppLanguage.PORTUGUESE to pt,
            AppLanguage.ITALIAN to it,
            AppLanguage.RUSSIAN to ru,
            AppLanguage.ARMENIAN to hy,
            AppLanguage.AMHARIC to am,
            AppLanguage.CHINESE to zh,
            AppLanguage.JAPANESE to ja,
            AppLanguage.TURKISH to tr,
            AppLanguage.PERSIAN to fa
        )
    }

    private val BRIDGE_PHRASES: List<Map<AppLanguage, String>> = listOf(
        concept(
            "I have lost my voice, so I'm using this app to speak.",
            "Ik ben mijn stem kwijt, dus ik gebruik deze app om te spreken.",
            "J'ai perdu ma voix, j'utilise cette application pour parler.",
            "Ich habe meine Stimme verloren und nutze diese App zum Sprechen.",
            "Perdi minha voz, estou usando este aplicativo para falar.",
            "Ho perso la voce, uso questa app per parlare.",
            "Я потерял голос и использую это приложение, чтобы говорить.",
            "Ես կորցրել եմ ձայնս և օգտագործում եմ այս հավելվածը խոսելու համար։",
            "ድምፄ ስለጠፋ ለመናገር ይህን መተግበሪያ እየተጠቀምኩ ነው።",
            "我失声了，正在用这个软件说话。",
            "声が出ないので、このアプリで話しています。",
            "Sesimi kaybettim, konuşmak için bu uygulamayı kullanıyorum.",
            "صدایم گرفته است و برای صحبت از این برنامه استفاده می‌کنم."
        ),
        concept(
            "Hold on a second, I'm typing my reply.",
            "Momentje, ik typ mijn antwoord.",
            "Un instant, j'écris ma réponse.",
            "Einen Moment bitte, ich tippe meine Antwort.",
            "Um momento, estou digitando.",
            "Un attimo, sto scrivendo.",
            "Подождите секунду, я печатаю ответ.",
            "Մի րոպե, ես գրում եմ պատասխանը։",
            "ትንሽ ይቆዩ፣ መልሴን እየጻፍኩ ነው።",
            "请等一下，我正在打字。",
            "少し待ってください、入力しています。",
            "Bir saniye, cevabımı yazıyorum.",
            "یک لحظه صبر کنید، دارم تایپ می‌کنم."
        ),
        concept(
            "Thank you so much!",
            "Heel erg bedankt!",
            "Merci beaucoup !",
            "Vielen Dank!",
            "Muito obrigado!",
            "Grazie mille!",
            "Спасибо большое!",
            "Շատ շնորհակալություն։",
            "በጣም አመሰግናለሁ!",
            "非常感谢！",
            "ありがとうございます！",
            "Çok teşekkür ederim!",
            "خیلی ممنون!"
        ),
        concept(
            "Warm water, please.",
            "Warm water, alstublieft.",
            "De l'eau chaude, s'il vous plaît.",
            "Warmes Wasser, bitte.",
            "Água morna, por favor.",
            "Acqua calda, per favore.",
            "Тёплой воды, пожалуйста.",
            "Տաք ջուր, խնդրում եմ։",
            "ሙቅ ውሃ እባክዎ።",
            "请给我一杯温水。",
            "温かいお水をください。",
            "Ilık su alabilir miyim, lütfen?",
            "لطفاً آب گرم بدهید."
        ),
        concept(
            "God bless you!",
            "God zegene je!",
            "Que Dieu vous bénisse !",
            "Gott segne dich!",
            "Deus te abençoe!",
            "Dio ti benedica!",
            "Благослови вас Бог!",
            "Աստված օրհնի ձեզ։",
            "እግዚአብሔር ይባርክህ!",
            "愿上帝祝福你！",
            "神様の祝福がありますように。",
            "Tanrı sizi kutsasın!",
            "خدا به شما برکت بدهد!"
        )
    )

    fun translatePhrase(phraseText: String, from: AppLanguage, to: AppLanguage): String? {
        if (from == to) return null
        val key = phraseText.trim().lowercase()
        val match = BRIDGE_PHRASES.firstOrNull { row ->
            row[from]?.trim()?.lowercase() == key
        }
        return match?.get(to) ?: translateWord(phraseText, from, to)
    }

    /**
     * Looks up the native home-language label for a word in the spoken language
     * (used for Dual-Label / Bilingual Bridge Mode).
     */
    fun translateWord(word: String, from: AppLanguage, to: AppLanguage): String? {
        if (from == to) return null
        val key = word.trim().lowercase()
        val match = CORE_CONCEPTS.firstOrNull { row ->
            row[from]?.lowercase() == key
        }
        return match?.get(to)
    }

    /**
     * Finds spoken-language words whose home-language translation matches a typed prefix.
     * Lets non-native users type in their home language and see spoken-language word tiles!
     */
    fun findBridgeMatches(prefix: String, spoken: AppLanguage, home: AppLanguage): List<Pair<String, String>> {
        if (spoken == home || prefix.isBlank()) return emptyList()
        val p = prefix.trim().lowercase()
        return CORE_CONCEPTS.mapNotNull { row ->
            val homeWord = row[home] ?: return@mapNotNull null
            val spokenWord = row[spoken] ?: return@mapNotNull null
            if (homeWord.lowercase().startsWith(p)) spokenWord to homeWord else null
        }
    }

    fun getPack(language: AppLanguage): LanguagePack = PACKS[language] ?: PACKS.getValue(AppLanguage.ENGLISH)

    fun defaultPhrasesFor(language: AppLanguage): List<SavedPhrase> = getPack(language).defaultPhrases

    private val PACKS: Map<AppLanguage, LanguagePack> = mapOf(
        AppLanguage.ENGLISH to LanguagePack(
            language = AppLanguage.ENGLISH,
            starters = listOf("I", "Hi", "Thank", "Can", "Could", "Please", "Yes", "No", "Excuse", "Where", "What", "Sorry", "My", "We"),
            contextVocab = emptyMap(), // Handled by full rich English engine
            bigrams = emptyMap(),
            commonFollowups = listOf("to", "the", "a", "for", "with", "please", "now", "today", "here", "and", "or", "is"),
            defaultPhrases = StorageRepository.defaultSavedPhrases(),
            previewSentence = "Hi, this is how my voice sounds in MuteAid.",
            composerPlaceholder = "Tap predicted words below or type here..."
        ),
        AppLanguage.FLEMISH to LanguagePack(
            language = AppLanguage.FLEMISH,
            starters = listOf("Ik", "Goeiedag", "Merci", "Kan", "Mag", "Alstublieft", "Ja", "Nee", "Sorry", "Waar", "Wat", "Mijn", "Wij", "Prijs", "Laten"),
            contextVocab = mapOf(
                SpeakContext.EVERYDAY to listOf("Ik", "Goeiedag", "Merci", "Alstublieft", "Ja", "Nee", "Sorry", "stem", "kwijt", "momentje", "typ", "goed", "oké", "help", "nu", "vandaag", "morgen", "graag", "bedankt"),
                SpeakContext.FAITH to listOf("Prijs", "God", "Dank", "Amen", "bidden", "gebed", "Bijbel", "kerk", "Heer", "Jezus", "zegen", "zegene", "geloof", "genade", "vrede", "hoop", "liefde", "trouw", "samen", "lezen"),
                SpeakContext.HOME to listOf("thuis", "water", "koffie", "thee", "eten", "moe", "rust", "toilet", "gsm", "deur", "licht", "koud", "warm", "familie", "bellen", "bericht"),
                SpeakContext.MEDICAL to listOf("dokter", "pijn", "keel", "stem", "medicijn", "voorschrift", "afspraak", "apotheek", "ziekenhuis", "kliniek", "allergie", "rust", "beter", "koorts", "hoesten", "help"),
                SpeakContext.RESTAURANT to listOf("water", "warm", "thee", "honing", "koffie", "rekening", "menukaart", "eten", "brood", "soep", "zonder", "alstublieft", "lekker", "betalen"),
                SpeakContext.SHOPPING to listOf("prijs", "hoeveel", "kaart", "cash", "ticketje", "zakje", "zoeken", "maat", "kassa", "betalen", "merci"),
                SpeakContext.EMERGENCY to listOf("Help", "Noodgeval", "bel", "dokter", "ziekenwagen", "pijn", "ademen", "allergie", "nu", "stop"),
                SpeakContext.FEELINGS to listOf("blij", "dankbaar", "moe", "beter", "pijn", "rustig", "bezorgd", "goed", "oké", "liefde"),
                SpeakContext.WORK to listOf("werk", "vergadering", "e-mail", "bericht", "klaar", "vandaag", "morgen", "bellen", "tijd", "collega")
            ),
            bigrams = mapOf(
                "ik" to listOf("ben", "heb", "wil", "kan", "ga", "voel", "zoek", "bid"),
                "ben" to listOf("mijn", "moe", "hier", "blij", "dankbaar", "klaar"),
                "mijn" to listOf("stem", "keel", "familie", "gsm", "naam", "afspraak"),
                "stem" to listOf("kwijt", "is", "doet"),
                "prijs" to listOf("God", "de"),
                "merci" to listOf("veel", "wel"),
                "god" to listOf("zegene", "is", "dank"),
                "laten" to listOf("we", "ons"),
                "we" to listOf("ervoor", "samen", "bidden", "gaan"),
                "mag" to listOf("ik", "het"),
                "kunt" to listOf("u", "het"),
                "waar" to listOf("is", "zijn"),
                "warm" to listOf("water", "eten"),
                "warme" to listOf("thee", "koffie"),
                "thee" to listOf("met", "alstublieft")
            ),
            commonFollowups = listOf("een", "de", "het", "voor", "met", "alstublieft", "graag", "nu", "vandaag", "hier", "en", "of", "niet"),
            defaultPhrases = listOf(
                SavedPhrase(text = "Ik ben mijn stem kwijt, dus ik gebruik deze app om te praten.", category = "Essentials", languageCode = "nl-be"),
                SavedPhrase(text = "Een momentje, ik typ mijn antwoord.", category = "Essentials", languageCode = "nl-be"),
                SavedPhrase(text = "Ja", category = "Essentials", languageCode = "nl-be"),
                SavedPhrase(text = "Nee", category = "Essentials", languageCode = "nl-be"),
                SavedPhrase(text = "Heel hard bedankt!", category = "Essentials", languageCode = "nl-be"),
                SavedPhrase(text = "Sorry, kunt u dat nog eens herhalen?", category = "Essentials", languageCode = "nl-be"),
                SavedPhrase(text = "Ik zou graag...", category = "Starters", languageCode = "nl-be"),
                SavedPhrase(text = "Mag ik alstublieft...", category = "Starters", languageCode = "nl-be"),
                SavedPhrase(text = "Kunt u mij helpen met...", category = "Starters", languageCode = "nl-be"),
                SavedPhrase(text = "Ik heb keelpijn en ben mijn stem kwijt.", category = "Medical", languageCode = "nl-be"),
                SavedPhrase(text = "Ik heb een afspraak bij de dokter.", category = "Medical", languageCode = "nl-be"),
                SavedPhrase(text = "Warm water, alstublieft.", category = "Food & Drink", languageCode = "nl-be"),
                SavedPhrase(text = "Warme thee met honing, alstublieft.", category = "Food & Drink", languageCode = "nl-be"),
                SavedPhrase(text = "Mag ik de rekening, alstublieft?", category = "Food & Drink", languageCode = "nl-be"),
                SavedPhrase(text = "Prijs God!", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "Dank God!", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "Amen!", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "God zegene u!", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "Laten we ervoor bidden.", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "Ik bid voor u en uw familie.", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "Lees uw Bijbel.", category = "Faith", languageCode = "nl-be"),
                SavedPhrase(text = "Ga naar de kerk.", category = "Faith", languageCode = "nl-be")
            ),
            previewSentence = "Goeiedag, zo klinkt mijn Vlaamse stem in MuteAid.",
            composerPlaceholder = "Tik op woorden hieronder of typ hier..."
        ),
        AppLanguage.DUTCH to LanguagePack(
            language = AppLanguage.DUTCH,
            starters = listOf("Ik", "Hallo", "Dank", "Kun", "Mag", "Alstublieft", "Ja", "Nee", "Pardon", "Waar", "Wat", "Sorry", "Mijn", "Wij", "Prijs", "Laten"),
            contextVocab = mapOf(
                SpeakContext.EVERYDAY to listOf("Ik", "Hallo", "Dank", "Alstublieft", "Ja", "Nee", "Pardon", "Sorry", "stem", "kwijt", "momentje", "typ", "goed", "oké", "help", "nu", "vandaag", "morgen", "graag", "bedankt"),
                SpeakContext.FAITH to listOf("Prijs", "God", "Dank", "Amen", "bidden", "gebed", "Bijbel", "kerk", "Heer", "Jezus", "zegen", "zegene", "geloof", "genade", "vrede", "hoop", "liefde", "trouw", "samen", "lezen"),
                SpeakContext.HOME to listOf("thuis", "water", "koffie", "thee", "eten", "moe", "rust", "toilet", "telefoon", "deur", "licht", "koud", "warm", "familie", "bellen", "bericht"),
                SpeakContext.MEDICAL to listOf("dokter", "pijn", "keel", "stem", "medicijn", "recept", "afspraak", "apotheek", "ziekenhuis", "allergie", "rust", "beter", "koorts", "hoesten", "help"),
                SpeakContext.RESTAURANT to listOf("water", "warm", "thee", "honing", "koffie", "rekening", "menukaart", "eten", "brood", "soep", "zonder", "alstublieft", "lekker", "betalen"),
                SpeakContext.SHOPPING to listOf("prijs", "hoeveel", "kaart", "contant", "bon", "tas", "zoeken", "maat", "kassa", "betalen", "bedankt"),
                SpeakContext.EMERGENCY to listOf("Help", "Noodgeval", "bel", "dokter", "ambulance", "pijn", "ademen", "allergie", "nu", "stop"),
                SpeakContext.FEELINGS to listOf("blij", "dankbaar", "moe", "beter", "pijn", "rustig", "bezorgd", "goed", "oké", "liefde"),
                SpeakContext.WORK to listOf("werk", "vergadering", "e-mail", "bericht", "klaar", "vandaag", "morgen", "bellen", "tijd", "collega")
            ),
            bigrams = mapOf(
                "ik" to listOf("ben", "heb", "wil", "kan", "ga", "voel", "zoek", "bid"),
                "ben" to listOf("mijn", "moe", "hier", "blij", "dankbaar", "klaar"),
                "mijn" to listOf("stem", "keel", "familie", "telefoon", "naam", "afspraak"),
                "stem" to listOf("kwijt", "is", "doet"),
                "prijs" to listOf("God", "de"),
                "dank" to listOf("je", "u", "God", "voor"),
                "god" to listOf("zegene", "is", "dank"),
                "laten" to listOf("we", "ons"),
                "we" to listOf("ervoor", "samen", "bidden", "gaan"),
                "lees" to listOf("je", "de"),
                "mag" to listOf("ik", "het"),
                "kun" to listOf("je", "u"),
                "kunt" to listOf("u", "het"),
                "waar" to listOf("is", "zijn"),
                "warm" to listOf("water", "eten"),
                "hete" to listOf("thee", "koffie"),
                "thee" to listOf("met", "alstublieft")
            ),
            commonFollowups = listOf("een", "de", "het", "voor", "met", "alstublieft", "graag", "nu", "vandaag", "hier", "en", "of", "niet"),
            defaultPhrases = listOf(
                SavedPhrase(text = "Ik ben mijn stem kwijt, dus ik gebruik deze app om te spreken.", category = "Essentials", languageCode = "nl"),
                SavedPhrase(text = "Momentje, ik typ mijn antwoord.", category = "Essentials", languageCode = "nl"),
                SavedPhrase(text = "Ja", category = "Essentials", languageCode = "nl"),
                SavedPhrase(text = "Nee", category = "Essentials", languageCode = "nl"),
                SavedPhrase(text = "Heel erg bedankt!", category = "Essentials", languageCode = "nl"),
                SavedPhrase(text = "Pardon, kunt u dat herhalen?", category = "Essentials", languageCode = "nl"),
                SavedPhrase(text = "Ik wil graag...", category = "Starters", languageCode = "nl"),
                SavedPhrase(text = "Mag ik alstublieft...", category = "Starters", languageCode = "nl"),
                SavedPhrase(text = "Kunt u mij helpen met...", category = "Starters", languageCode = "nl"),
                SavedPhrase(text = "Ik heb keelpijn en ben mijn stem kwijt.", category = "Medical", languageCode = "nl"),
                SavedPhrase(text = "Ik heb een afspraak bij de dokter.", category = "Medical", languageCode = "nl"),
                SavedPhrase(text = "Warm water, alstublieft.", category = "Food & Drink", languageCode = "nl"),
                SavedPhrase(text = "Hete thee met honing, alstublieft.", category = "Food & Drink", languageCode = "nl"),
                SavedPhrase(text = "Mag ik de rekening, alstublieft?", category = "Food & Drink", languageCode = "nl"),
                SavedPhrase(text = "Prijs God!", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "Dank God!", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "Amen!", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "God zegene je!", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "Laten we ervoor bidden.", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "Ik bid voor jou en je familie.", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "Lees je Bijbel.", category = "Faith", languageCode = "nl"),
                SavedPhrase(text = "Ga naar de kerk.", category = "Faith", languageCode = "nl")
            ),
            previewSentence = "Hallo, zo klinkt mijn stem in MuteAid.",
            composerPlaceholder = "Tik op woorden hieronder of typ hier..."
        ),
        AppLanguage.FRENCH to buildPack(
            lang = AppLanguage.FRENCH,
            starters = listOf("Je", "Bonjour", "Merci", "Pouvez-vous", "S'il vous plaît", "Oui", "Non", "Excusez-moi", "Où", "Pardon", "Nous", "J'ai"),
            everyday = listOf("Je", "Bonjour", "Merci", "Oui", "Non", "voix", "perdu", "instant", "écris", "aide", "eau", "bien", "maintenant", "aujourd'hui"),
            faith = listOf("Dieu", "Louez", "Merci", "Amen", "prier", "Bible", "église", "Seigneur", "bénisse", "paix", "amour", "foi"),
            medical = listOf("médecin", "douleur", "gorge", "voix", "médicament", "rendez-vous", "pharmacie", "hôpital", "allergie", "repos"),
            food = listOf("eau", "chaude", "thé", "miel", "café", "addition", "menu", "merci", "s'il vous plaît"),
            bigrams = mapOf("je" to listOf("suis", "veux", "peux", "voudrais", "vais"), "j'ai" to listOf("perdu", "besoin", "mal", "un"), "merci" to listOf("beaucoup", "bien")),
            followups = listOf("de", "le", "la", "un", "une", "pour", "avec", "s'il vous plaît", "ici", "maintenant"),
            phrases = listOf(
                SavedPhrase(text = "J'ai perdu ma voix, j'utilise cette application pour parler.", category = "Essentials", languageCode = "fr"),
                SavedPhrase(text = "Un instant, j'écris ma réponse.", category = "Essentials", languageCode = "fr"),
                SavedPhrase(text = "Merci beaucoup !", category = "Essentials", languageCode = "fr"),
                SavedPhrase(text = "Je voudrais...", category = "Starters", languageCode = "fr"),
                SavedPhrase(text = "De l'eau chaude, s'il vous plaît.", category = "Food & Drink", languageCode = "fr"),
                SavedPhrase(text = "Que Dieu vous bénisse !", category = "Faith", languageCode = "fr"),
                SavedPhrase(text = "Prions ensemble.", category = "Faith", languageCode = "fr")
            ),
            preview = "Bonjour, voici ma voix dans MuteAid.",
            placeholder = "Touchez un mot ou écrivez ici..."
        ),
        AppLanguage.GERMAN to buildPack(
            lang = AppLanguage.GERMAN,
            starters = listOf("Ich", "Hallo", "Danke", "Bitte", "Können", "Ja", "Nein", "Entschuldigung", "Wo", "Was", "Wir", "Möchte"),
            everyday = listOf("Ich", "Hallo", "Danke", "Bitte", "Ja", "Nein", "Stimme", "verloren", "Moment", "schreibe", "Hilfe", "Wasser", "gut", "jetzt", "heute"),
            faith = listOf("Gott", "Lob", "Danke", "Amen", "beten", "Bibel", "Kirche", "Herr", "segne", "Frieden", "Liebe", "Glaube"),
            medical = listOf("Arzt", "Schmerzen", "Hals", "Stimme", "Medizin", "Rezept", "Termin", "Apotheke", "Krankenhaus", "Allergie", "Ruhe"),
            food = listOf("Wasser", "warm", "Tee", "Honig", "Kaffee", "Rechnung", "Speisekarte", "bitte", "danke"),
            bigrams = mapOf("ich" to listOf("habe", "möchte", "brauche", "kann", "bin"), "habe" to listOf("meine", "Schmerzen"), "meine" to listOf("Stimme"), "vielen" to listOf("Dank")),
            followups = listOf("ein", "eine", "der", "die", "das", "für", "mit", "bitte", "hier", "jetzt", "heute"),
            phrases = listOf(
                SavedPhrase(text = "Ich habe meine Stimme verloren und nutze diese App zum Sprechen.", category = "Essentials", languageCode = "de"),
                SavedPhrase(text = "Einen Moment bitte, ich tippe meine Antwort.", category = "Essentials", languageCode = "de"),
                SavedPhrase(text = "Ja", category = "Essentials", languageCode = "de"),
                SavedPhrase(text = "Nein", category = "Essentials", languageCode = "de"),
                SavedPhrase(text = "Vielen Dank!", category = "Essentials", languageCode = "de"),
                SavedPhrase(text = "Könnten Sie das bitte wiederholen?", category = "Essentials", languageCode = "de"),
                SavedPhrase(text = "Ich möchte gerne...", category = "Starters", languageCode = "de"),
                SavedPhrase(text = "Warmes Wasser, bitte.", category = "Food & Drink", languageCode = "de"),
                SavedPhrase(text = "Heißen Tee mit Honig, bitte.", category = "Food & Drink", languageCode = "de"),
                SavedPhrase(text = "Die Rechnung, bitte.", category = "Food & Drink", languageCode = "de"),
                SavedPhrase(text = "Gott segne dich!", category = "Faith", languageCode = "de"),
                SavedPhrase(text = "Lass uns dafür beten.", category = "Faith", languageCode = "de")
            ),
            preview = "Hallo, so klingt meine Stimme in MuteAid.",
            placeholder = "Tippe auf Wörter unten oder schreibe hier..."
        ),
        AppLanguage.PORTUGUESE to buildPack(
            lang = AppLanguage.PORTUGUESE,
            starters = listOf("Eu", "Olá", "Obrigado", "Por favor", "Pode", "Sim", "Não", "Desculpa", "Onde", "Com licença", "Nós", "Quero"),
            everyday = listOf("Eu", "Olá", "Obrigado", "Sim", "Não", "voz", "perdi", "momento", "digitando", "ajuda", "água", "bem", "agora", "hoje"),
            faith = listOf("Deus", "Louvado", "Amém", "orar", "Bíblia", "igreja", "Senhor", "abençoe", "paz", "amor", "fé"),
            medical = listOf("médico", "dor", "garganta", "voz", "remédio", "consulta", "farmácia", "hospital", "alergia", "descanso"),
            food = listOf("água", "morna", "chá", "mel", "café", "conta", "cardápio", "por favor"),
            bigrams = mapOf("eu" to listOf("perdi", "preciso", "quero", "estou", "posso"), "por" to listOf("favor"), "deus" to listOf("abençoe", "é")),
            followups = listOf("de", "o", "a", "um", "para", "com", "por favor", "aqui", "agora"),
            phrases = listOf(
                SavedPhrase(text = "Perdi minha voz, estou usando este aplicativo para falar.", category = "Essentials", languageCode = "pt"),
                SavedPhrase(text = "Um momento, estou digitando.", category = "Essentials", languageCode = "pt"),
                SavedPhrase(text = "Muito obrigado!", category = "Essentials", languageCode = "pt"),
                SavedPhrase(text = "Eu gostaria de...", category = "Starters", languageCode = "pt"),
                SavedPhrase(text = "Água morna, por favor.", category = "Food & Drink", languageCode = "pt"),
                SavedPhrase(text = "Deus te abençoe!", category = "Faith", languageCode = "pt"),
                SavedPhrase(text = "Vamos orar por isso.", category = "Faith", languageCode = "pt")
            ),
            preview = "Olá, esta é a minha voz no MuteAid.",
            placeholder = "Toque nas palavras abaixo ou digite aqui..."
        ),
        AppLanguage.ITALIAN to buildPack(
            lang = AppLanguage.ITALIAN,
            starters = listOf("Io", "Ciao", "Grazie", "Per favore", "Posso", "Sì", "No", "Scusa", "Dove", "Mi scusi", "Noi", "Vorrei"),
            everyday = listOf("Io", "Ciao", "Grazie", "Sì", "No", "voce", "perso", "attimo", "scrivendo", "aiuto", "acqua", "bene", "adesso", "oggi"),
            faith = listOf("Dio", "Lode", "Amen", "pregare", "Bibbia", "chiesa", "Signore", "benedica", "pace", "amore", "fede"),
            medical = listOf("medico", "dolore", "gola", "voce", "medicina", "appuntamento", "farmacia", "ospedale", "allergia", "riposo"),
            food = listOf("acqua", "calda", "tè", "miele", "caffè", "conto", "menu", "per favore"),
            bigrams = mapOf("ho" to listOf("perso", "bisogno", "mal"), "per" to listOf("favore"), "vorrei" to listOf("un", "una", "dell'acqua")),
            followups = listOf("di", "il", "la", "un", "per", "con", "per favore", "qui", "adesso"),
            phrases = listOf(
                SavedPhrase(text = "Ho perso la voce, uso questa app per parlare.", category = "Essentials", languageCode = "it"),
                SavedPhrase(text = "Un attimo, sto scrivendo.", category = "Essentials", languageCode = "it"),
                SavedPhrase(text = "Grazie mille!", category = "Essentials", languageCode = "it"),
                SavedPhrase(text = "Vorrei...", category = "Starters", languageCode = "it"),
                SavedPhrase(text = "Acqua calda, per favore.", category = "Food & Drink", languageCode = "it"),
                SavedPhrase(text = "Dio ti benedica!", category = "Faith", languageCode = "it")
            ),
            preview = "Ciao, questa è la mia voce in MuteAid.",
            placeholder = "Tocca le parole qui sotto o scrivi qui..."
        ),
        AppLanguage.RUSSIAN to buildPack(
            lang = AppLanguage.RUSSIAN,
            starters = listOf("Я", "Привет", "Спасибо", "Пожалуйста", "Можно", "Да", "Нет", "Извините", "Где", "Мне", "Мы", "Хочу"),
            everyday = listOf("Я", "Привет", "Спасибо", "Пожалуйста", "Да", "Нет", "голос", "потерял", "минуту", "печатаю", "помощь", "вода", "хорошо", "сейчас"),
            faith = listOf("Бог", "Слава", "Аминь", "молиться", "Библия", "церковь", "Господь", "благослови", "мир", "любовь", "вера"),
            medical = listOf("врач", "боль", "горло", "голос", "лекарство", "приём", "аптека", "больница", "аллергия", "отдых"),
            food = listOf("вода", "тёплая", "чай", "мёд", "кофе", "счёт", "меню", "пожалуйста"),
            bigrams = mapOf("я" to listOf("потерял", "хочу", "могу", "здесь"), "мне" to listOf("нужно", "нужна", "плохо"), "спасибо" to listOf("большое", "вам")),
            followups = listOf("и", "в", "на", "для", "с", "пожалуйста", "здесь", "сейчас", "сегодня"),
            phrases = listOf(
                SavedPhrase(text = "Я потерял голос и использую это приложение, чтобы говорить.", category = "Essentials", languageCode = "ru"),
                SavedPhrase(text = "Подождите секунду, я печатаю ответ.", category = "Essentials", languageCode = "ru"),
                SavedPhrase(text = "Спасибо большое!", category = "Essentials", languageCode = "ru"),
                SavedPhrase(text = "Мне нужно...", category = "Starters", languageCode = "ru"),
                SavedPhrase(text = "Тёплой воды, пожалуйста.", category = "Food & Drink", languageCode = "ru"),
                SavedPhrase(text = "Благослови вас Бог!", category = "Faith", languageCode = "ru"),
                SavedPhrase(text = "Давайте помолимся об этом.", category = "Faith", languageCode = "ru")
            ),
            preview = "Здравствуйте, так звучит мой голос в MuteAid.",
            placeholder = "Нажмите на слово ниже или введите текст..."
        ),
        AppLanguage.ARMENIAN to buildPack(
            lang = AppLanguage.ARMENIAN,
            starters = listOf("Ես", "Բարև", "Շնորհակալություն", "Խնդրում եմ", "Կարո՞ղ եմ", "Այո", "Ոչ", "Կներեք", "Որտե՞ղ", "Ինձ", "Մենք"),
            everyday = listOf("Ես", "Բարև", "Շնորհակալություն", "Այո", "Ոչ", "ձայն", "կորցրել", "սպասեք", "գրում", "օգնություն", "ջուր", "լավ", "հիմա", "այսօր"),
            faith = listOf("Աստված", "Փառք", "Ամեն", "աղոթել", "Աստվածաշունչ", "եկեղեցի", "Տեր", "օրհնի", "խաղաղություն", "սեր", "հավատ"),
            medical = listOf("բժիշկ", "ցավ", "կոկորդ", "ձայն", "դեղ", "հանդիպում", "դեղատուն", "հիվանդանոց", "ալերգիա", "հանգիստ"),
            food = listOf("ջուր", "տաք", "թեյ", "մեղր", "սուրճ", "հաշիվ", "խնդրում եմ"),
            bigrams = mapOf("ես" to listOf("կորցրել", "ուզում", "կարող", "այստեղ"), "խնդրում" to listOf("եմ")),
            followups = listOf("և", "համար", "հետ", "խնդրում եմ", "այստեղ", "հիմա", "այսօր"),
            phrases = listOf(
                SavedPhrase(text = "Ես կորցրել եմ ձայնս և օգտագործում եմ այս հավելվածը խոսելու համար։", category = "Essentials", languageCode = "hy"),
                SavedPhrase(text = "Մի րոպե, ես գրում եմ պատասխանը։", category = "Essentials", languageCode = "hy"),
                SavedPhrase(text = "Շատ շնորհակալություն։", category = "Essentials", languageCode = "hy"),
                SavedPhrase(text = "Ես կուզենայի...", category = "Starters", languageCode = "hy"),
                SavedPhrase(text = "Տաք ջուր, խնդրում եմ։", category = "Food & Drink", languageCode = "hy"),
                SavedPhrase(text = "Աստված օրհնի ձեզ։", category = "Faith", languageCode = "hy"),
                SavedPhrase(text = "Եկեք աղոթենք դրա համար։", category = "Faith", languageCode = "hy")
            ),
            preview = "Բարև, այսպես է հնչում իմ ձայնը MuteAid-ում։",
            placeholder = "Սեղմեք բառի վրա կամ գրեք այստեղ..."
        ),
        AppLanguage.AMHARIC to buildPack(
            lang = AppLanguage.AMHARIC,
            starters = listOf("እኔ", "ሰላም", "አመሰግናለሁ", "እባክዎ", "አዎ", "አይ", "ይቅርታ", "የት", "ምን", "እኛ", "እፈልጋለሁ"),
            everyday = listOf("እኔ", "ሰላም", "አመሰግናለሁ", "እባክዎ", "አዎ", "አይ", "ድምፅ", "ጠፍቷል", "ቆዩ", "እየጻፍኩ", "እርዳታ", "ውሃ", "ጥሩ", "አሁን"),
            faith = listOf("እግዚአብሔር", "ምስጋና", "አሜን", "ጸሎት", "መጽሐፍ ቅዱስ", "ቤተክርስቲያን", "ጌታ", "ይባርክ", "ሰላም", "ፍቅር", "እምነት"),
            medical = listOf("ዶክተር", "ህመም", "ጉሮሮ", "ድምፅ", "መድኃኒት", "ቀጠሮ", "ፋርማሲ", "ሆስፒታል", "አለርጂ", "እረፍት"),
            food = listOf("ውሃ", "ሙቅ", "ሻይ", "ማር", "ቡና", "ሂሳብ", "ምግብ", "እባክዎ"),
            bigrams = mapOf("እኔ" to listOf("ድምፄ", "እፈልጋለሁ", "እዚህ"), "እባክዎ" to listOf("ይቆዩ", "ይርዱኝ")),
            followups = listOf("እና", "ለ", "ጋር", "እባክዎ", "እዚህ", "አሁን", "ዛሬ"),
            phrases = listOf(
                SavedPhrase(text = "ድምፄ ስለጠፋ ለመናገር ይህን መተግበሪያ እየተጠቀምኩ ነው።", category = "Essentials", languageCode = "am"),
                SavedPhrase(text = "ትንሽ ይቆዩ፣ መልሴን እየጻፍኩ ነው።", category = "Essentials", languageCode = "am"),
                SavedPhrase(text = "በጣም አመሰግናለሁ!", category = "Essentials", languageCode = "am"),
                SavedPhrase(text = "እባክዎ...", category = "Starters", languageCode = "am"),
                SavedPhrase(text = "ሙቅ ውሃ እባክዎ።", category = "Food & Drink", languageCode = "am"),
                SavedPhrase(text = "እግዚአብሔር ይባርክህ!", category = "Faith", languageCode = "am"),
                SavedPhrase(text = "ስለዚህ እንጸልይ።", category = "Faith", languageCode = "am")
            ),
            preview = "ሰላም፣ ድምፄ በ MuteAid ውስጥ እንደዚህ ይሰማል።",
            placeholder = "ከታች ያሉትን ቃላት ይንኩ ወይም እዚህ ይጻፉ..."
        ),
        AppLanguage.CHINESE to buildPack(
            lang = AppLanguage.CHINESE,
            starters = listOf("我", "你好", "谢谢", "请", "可以", "是", "不是", "对不起", "哪里", "什么", "我们", "想要"),
            everyday = listOf("我", "你好", "谢谢", "请", "是", "不是", "声音", "失声", "等一下", "打字", "帮助", "水", "好", "现在", "今天"),
            faith = listOf("上帝", "赞美", "阿门", "祷告", "圣经", "教会", "主", "祝福", "平安", "爱", "信心"),
            medical = listOf("医生", "痛", "喉咙", "声音", "药", "预约", "药房", "医院", "过敏", "休息"),
            food = listOf("水", "温水", "茶", "蜂蜜", "咖啡", "买单", "菜单", "请"),
            bigrams = mapOf("我" to listOf("想要", "需要", "不能", "失声了"), "请" to listOf("给我", "帮我", "等一下"), "谢谢" to listOf("你", "您")),
            followups = listOf("的", "了", "吗", "请", "这里", "现在", "今天", "谢谢"),
            phrases = listOf(
                SavedPhrase(text = "我失声了，正在用这个软件说话。", category = "Essentials", languageCode = "zh"),
                SavedPhrase(text = "请等一下，我正在打字。", category = "Essentials", languageCode = "zh"),
                SavedPhrase(text = "非常感谢！", category = "Essentials", languageCode = "zh"),
                SavedPhrase(text = "我想要...", category = "Starters", languageCode = "zh"),
                SavedPhrase(text = "请给我一杯温水。", category = "Food & Drink", languageCode = "zh"),
                SavedPhrase(text = "愿上帝祝福你！", category = "Faith", languageCode = "zh"),
                SavedPhrase(text = "我们一起祷告吧。", category = "Faith", languageCode = "zh")
            ),
            preview = "你好，这是我在 MuteAid 中的语音。",
            placeholder = "点击下方词语或在此输入（支持拼音）..."
        ),
        AppLanguage.JAPANESE to buildPack(
            lang = AppLanguage.JAPANESE,
            starters = listOf("私", "こんにちは", "ありがとう", "お願いします", "はい", "いいえ", "すみません", "どこ", "何", "少し", "助けて"),
            everyday = listOf("私", "こんにちは", "ありがとう", "はい", "いいえ", "声", "出ない", "待って", "入力", "助けて", "水", "大丈夫", "今", "今日"),
            faith = listOf("神様", "賛美", "アーメン", "祈る", "聖書", "教会", "主", "祝福", "平和", "愛", "信仰"),
            medical = listOf("医者", "痛み", "のど", "声", "薬", "予約", "薬局", "病院", "アレルギー", "休み"),
            food = listOf("水", "温かい", "お茶", "はちみつ", "コーヒー", "お会計", "メニュー", "お願いします"),
            bigrams = mapOf("私" to listOf("は", "の"), "ありがとう" to listOf("ございます"), "すみません" to listOf("少し", "もう一度")),
            followups = listOf("は", "を", "に", "の", "です", "ます", "お願いします", "今"),
            phrases = listOf(
                SavedPhrase(text = "声が出ないので、このアプリで話しています。", category = "Essentials", languageCode = "ja"),
                SavedPhrase(text = "少し待ってください、入力しています。", category = "Essentials", languageCode = "ja"),
                SavedPhrase(text = "ありがとうございます！", category = "Essentials", languageCode = "ja"),
                SavedPhrase(text = "お願いします...", category = "Starters", languageCode = "ja"),
                SavedPhrase(text = "温かいお水をください。", category = "Food & Drink", languageCode = "ja"),
                SavedPhrase(text = "神様の祝福がありますように。", category = "Faith", languageCode = "ja")
            ),
            preview = "こんにちは、MuteAidでの私の声です。",
            placeholder = "下の言葉をタップするか入力してください..."
        ),
        AppLanguage.TURKISH to buildPack(
            lang = AppLanguage.TURKISH,
            starters = listOf("Ben", "Merhaba", "Teşekkürler", "Lütfen", "Evet", "Hayır", "Affedersiniz", "Nerede", "Ne", "Özür dilerim", "Biz"),
            everyday = listOf("Ben", "Merhaba", "Teşekkürler", "Lütfen", "Evet", "Hayır", "ses", "kısıldı", "bekle", "yazıyorum", "yardım", "su", "iyi", "şimdi"),
            faith = listOf("Tanrı", "Şükür", "Amin", "dua", "İncil", "kilise", "Rab", "kutsasın", "barış", "sevgi", "inanç"),
            medical = listOf("doktor", "ağrı", "boğaz", "ses", "ilaç", "randevu", "eczane", "hastane", "alerji", "dinlenmek"),
            food = listOf("su", "ılık", "çay", "bal", "kahve", "hesap", "menü", "lütfen"),
            bigrams = mapOf("ben" to listOf("sesimi", "istiyorum", "buradayım"), "çok" to listOf("teşekkürler", "iyi")),
            followups = listOf("ve", "için", "ile", "lütfen", "burada", "şimdi", "bugün"),
            phrases = listOf(
                SavedPhrase(text = "Sesimi kaybettim, konuşmak için bu uygulamayı kullanıyorum.", category = "Essentials", languageCode = "tr"),
                SavedPhrase(text = "Bir saniye, cevabımı yazıyorum.", category = "Essentials", languageCode = "tr"),
                SavedPhrase(text = "Çok teşekkür ederim!", category = "Essentials", languageCode = "tr"),
                SavedPhrase(text = "Ben istiyorum...", category = "Starters", languageCode = "tr"),
                SavedPhrase(text = "Ilık su alabilir miyim, lütfen?", category = "Food & Drink", languageCode = "tr"),
                SavedPhrase(text = "Tanrı sizi kutsasın!", category = "Faith", languageCode = "tr")
            ),
            preview = "Merhaba, MuteAid uygulamasında sesim böyle duyuluyor.",
            placeholder = "Aşağıdaki kelimelere dokunun veya buraya yazın..."
        ),
        AppLanguage.PERSIAN to buildPack(
            lang = AppLanguage.PERSIAN,
            starters = listOf("من", "سلام", "ممنون", "لطفاً", "بله", "نه", "ببخشید", "کجا", "چه", "ما", "می‌خواهم", "کمک"),
            everyday = listOf("من", "سلام", "ممنون", "لطفاً", "بله", "نه", "صدا", "گرفته", "صبر", "می‌نویسم", "کمک", "آب", "خوب", "الان", "امروز"),
            faith = listOf("خدا", "شکر", "آمین", "دعا", "کتاب مقدس", "کلیسا", "خداوند", "برکت", "آرامش", "عشق", "ایمان"),
            medical = listOf("دکتر", "درد", "گلو", "صدا", "دارو", "نوبت", "داروخانه", "بیمارستان", "آلرژی", "استراحت"),
            food = listOf("آب", "گرم", "چای", "عسل", "قهوه", "صورتحساب", "غذا", "لطفاً"),
            bigrams = mapOf("من" to listOf("صدایم", "می‌خواهم", "نیاز", "اینجا"), "خیلی" to listOf("ممنون", "خوب"), "خدا" to listOf("برکت", "شکر")),
            followups = listOf("و", "به", "از", "برای", "با", "لطفاً", "اینجا", "الان", "امروز"),
            phrases = listOf(
                SavedPhrase(text = "صدایم گرفته است و برای صحبت از این برنامه استفاده می‌کنم.", category = "Essentials", languageCode = "fa"),
                SavedPhrase(text = "یک لحظه صبر کنید، دارم تایپ می‌کنم.", category = "Essentials", languageCode = "fa"),
                SavedPhrase(text = "خیلی ممنون!", category = "Essentials", languageCode = "fa"),
                SavedPhrase(text = "من می‌خواهم...", category = "Starters", languageCode = "fa"),
                SavedPhrase(text = "لطفاً آب گرم بدهید.", category = "Food & Drink", languageCode = "fa"),
                SavedPhrase(text = "خدا به شما برکت بدهد!", category = "Faith", languageCode = "fa"),
                SavedPhrase(text = "بیایید با هم دعا کنیم.", category = "Faith", languageCode = "fa")
            ),
            preview = "سلام، صدای من در برنامه میوت‌اید اینگونه است.",
            placeholder = "روی کلمات زیر بزنید یا اینجا تایپ کنید..."
        )
    )

    private fun buildPack(
        lang: AppLanguage,
        starters: List<String>,
        everyday: List<String>,
        faith: List<String>,
        medical: List<String>,
        food: List<String>,
        bigrams: Map<String, List<String>>,
        followups: List<String>,
        phrases: List<SavedPhrase>,
        preview: String,
        placeholder: String
    ): LanguagePack = LanguagePack(
        language = lang,
        starters = starters,
        contextVocab = mapOf(
            SpeakContext.EVERYDAY to everyday,
            SpeakContext.FAITH to faith,
            SpeakContext.HOME to everyday,
            SpeakContext.MEDICAL to medical,
            SpeakContext.RESTAURANT to food,
            SpeakContext.SHOPPING to everyday,
            SpeakContext.EMERGENCY to (listOfNotNull(CORE_CONCEPTS.firstOrNull { it[AppLanguage.ENGLISH] == "Help" }?.get(lang), CORE_CONCEPTS.firstOrNull { it[AppLanguage.ENGLISH] == "Emergency" }?.get(lang)) + medical),
            SpeakContext.FEELINGS to everyday,
            SpeakContext.WORK to everyday
        ),
        bigrams = bigrams,
        commonFollowups = followups,
        defaultPhrases = phrases,
        previewSentence = preview,
        composerPlaceholder = placeholder
    )
}
