package app.muteaid.aac.data

import app.muteaid.aac.model.AppLanguage

data class TransliterationCandidate(
    val nativeText: String,
    val latinHint: String
)

/**
 * Offline phonetic transliteration helper for non-Latin scripts:
 * Chinese (Pinyin), Japanese (Romaji), Russian, Armenian, Amharic, and Persian (Finglish).
 * Allows users typing with a standard Latin keyboard to build native-script sentences effortlessly.
 */
object Transliterator {

    fun suggest(latinToken: String, language: AppLanguage): List<TransliterationCandidate> {
        if (!language.supportsTransliteration) return emptyList()
        val key = latinToken.trim().lowercase()
        if (key.isEmpty() || !key.any { it in 'a'..'z' }) return emptyList()

        val results = linkedMapOf<String, String>()

        // 1. Dictionary prefix matches (most accurate common AAC phrases & words)
        val dict = DICTIONARIES[language].orEmpty()
        dict.entries
            .filter { it.key.startsWith(key) }
            .sortedBy { it.key.length }
            .take(8)
            .forEach { (latin, native) -> results[native] = latin }

        // 2. Live rule-based phonetic conversion fallback for arbitrary words/names
        val converted = when (language) {
            AppLanguage.RUSSIAN -> convertRussian(key)
            AppLanguage.ARMENIAN -> convertArmenian(key)
            AppLanguage.PERSIAN -> convertPersian(key)
            AppLanguage.AMHARIC -> convertAmharic(key)
            AppLanguage.JAPANESE -> convertJapaneseHiragana(key)
            AppLanguage.CHINESE -> null
            else -> null
        }
        if (!converted.isNullOrBlank() && converted != key) {
            results.putIfAbsent(converted, key)
        }

        return results.entries.take(8).map { (native, hint) ->
            TransliterationCandidate(nativeText = native, latinHint = hint)
        }
    }

    private val DICTIONARIES: Map<AppLanguage, Map<String, String>> = mapOf(
        AppLanguage.CHINESE to mapOf(
            "wo" to "我", "ni" to "你", "nihao" to "你好", "women" to "我们",
            "xiexie" to "谢谢", "qing" to "请", "shi" to "是", "bushi" to "不是",
            "duibuqi" to "对不起", "bangzhu" to "帮助", "shui" to "水", "cha" to "茶",
            "kafei" to "咖啡", "yisheng" to "医生", "yao" to "药", "tong" to "痛",
            "houlong" to "喉咙", "shengyin" to "声音", "dengyixia" to "等一下",
            "hao" to "好", "haode" to "好的", "xianzai" to "现在", "jintian" to "今天",
            "mingtian" to "明天", "jia" to "家", "shangdi" to "上帝", "daogao" to "祷告",
            "amen" to "阿门", "shengjing" to "圣经", "jiaohui" to "教会", "zhufu" to "祝福",
            "maidan" to "买单", "xiangyao" to "想要", "xuyao" to "需要", "keyi" to "可以"
        ),
        AppLanguage.JAPANESE to mapOf(
            "konnichiwa" to "こんにちは", "arigatou" to "ありがとう", "arigato" to "ありがとう",
            "onegaishimasu" to "お願いします", "hai" to "はい", "iie" to "いいえ",
            "sumimasen" to "すみません", "watashi" to "私", "koe" to "声", "mizu" to "水",
            "ocha" to "お茶", "koohii" to "コーヒー", "isha" to "医者", "kusuri" to "薬",
            "itai" to "痛い", "nodo" to "のど", "tasukete" to "助けて", "matte" to "待って",
            "daijoubu" to "大丈夫", "ima" to "今", "kyou" to "今日", "ashita" to "明日",
            "kami" to "神様", "inoru" to "祈る", "aamen" to "アーメン", "kyoukai" to "教会",
            "okaikei" to "お会計"
        ),
        AppLanguage.RUSSIAN to mapOf(
            "privet" to "привет", "zdravstvuyte" to "здравствуйте", "spasibo" to "спасибо",
            "pozhaluysta" to "пожалуйста", "da" to "да", "net" to "нет", "izvinite" to "извините",
            "ya" to "я", "golos" to "голос", "voda" to "вода", "chay" to "чай", "kofe" to "кофе",
            "vrach" to "врач", "bol" to "боль", "gorlo" to "горло", "pomoshch" to "помощь",
            "bog" to "Бог", "amin" to "Аминь", "molitsya" to "молиться", "bibliya" to "Библия",
            "tserkov" to "церковь", "khorosho" to "хорошо", "seychas" to "сейчас"
        ),
        AppLanguage.ARMENIAN to mapOf(
            "barev" to "բարև", "shnorhakalutyun" to "շնորհակալություն", "merci" to "շնորհակալություն",
            "ayo" to "այո", "voch" to "ոչ", "knereq" to "կներեք", "khndrum" to "խնդրում եմ",
            "yes" to "ես", "dzayn" to "ձայն", "jur" to "ջուր", "tey" to "թեյ", "surch" to "սուրճ",
            "bzhishk" to "բժիշկ", "tsav" to "ցավ", "kokord" to "կոկորդ", "ognutyun" to "օգնություն",
            "astvats" to "Աստված", "amen" to "Ամեն", "aghotel" to "աղոթել", "ekeghetsi" to "եկեղեցի",
            "lav" to "լավ", "hima" to "հիմա", "aysor" to "այսօր"
        ),
        AppLanguage.AMHARIC to mapOf(
            "selam" to "ሰላም", "ameseginalehu" to "አመሰግናለሁ", "ebakwo" to "እባክዎ",
            "awo" to "አዎ", "ay" to "አይ", "yikirta" to "ይቅርታ", "ene" to "እኔ",
            "dimts" to "ድምፅ", "wuha" to "ውሃ", "shay" to "ሻይ", "buna" to "ቡና",
            "dokter" to "ዶክተር", "himem" to "ህመም", "gororo" to "ጉሮሮ", "erdata" to "እርዳታ",
            "egziabher" to "እግዚአብሔር", "amen" to "አሜን", "tselot" to "ጸሎት", "tiru" to "ጥሩ",
            "ahun" to "አሁን", "zare" to "ዛሬ", "koyu" to "ቆዩ"
        ),
        AppLanguage.PERSIAN to mapOf(
            "salam" to "سلام", "mamnoon" to "ممنون", "merci" to "مرسی", "lotfan" to "لطفاً",
            "bale" to "بله", "na" to "نه", "bebakhshid" to "ببخشید", "man" to "من",
            "shoma" to "شما", "seda" to "صدا", "ab" to "آب", "chay" to "چای", "ghahve" to "قهوه",
            "asal" to "عسل", "garm" to "گرم", "doktor" to "دکتر", "dard" to "درد",
            "galoo" to "گلو", "daru" to "دارو", "komak" to "کمک", "khoda" to "خدا",
            "amin" to "آمین", "doa" to "دعا", "kelisa" to "کلیسا", "khub" to "خوب",
            "alan" to "الان", "emruz" to "امروز", "sabr" to "صبر", "bashe" to "باشه"
        )
    )

    private fun convertRussian(s: String): String {
        val multi = listOf("shch" to "щ", "zh" to "ж", "kh" to "х", "ts" to "ц", "ch" to "ч", "sh" to "ш", "yu" to "ю", "ya" to "я", "yo" to "ё")
        val single = mapOf(
            'a' to "а", 'b' to "б", 'v' to "в", 'g' to "г", 'd' to "д", 'e' to "е", 'z' to "з",
            'i' to "и", 'y' to "й", 'k' to "к", 'l' to "л", 'm' to "м", 'n' to "н", 'o' to "о",
            'p' to "п", 'r' to "р", 's' to "с", 't' to "т", 'u' to "у", 'f' to "ф", 'h' to "х", 'c' to "к"
        )
        return applyTable(s, multi, single)
    }

    private fun convertArmenian(s: String): String {
        val multi = listOf("sh" to "շ", "ch" to "չ", "kh" to "խ", "gh" to "ղ", "ts" to "ծ", "dz" to "ձ", "ev" to "և", "oo" to "ու")
        val single = mapOf(
            'a' to "ա", 'b' to "բ", 'g' to "գ", 'd' to "դ", 'e' to "ե", 'z' to "զ", 'i' to "ի",
            'l' to "լ", 'k' to "կ", 'h' to "հ", 'm' to "մ", 'y' to "յ", 'n' to "ն", 'o' to "ո",
            'p' to "պ", 'r' to "ր", 's' to "ս", 'v' to "վ", 't' to "տ", 'u' to "ու", 'f' to "ֆ", 'j' to "ջ"
        )
        return applyTable(s, multi, single)
    }

    private fun convertPersian(s: String): String {
        val multi = listOf("sh" to "ش", "ch" to "چ", "kh" to "خ", "gh" to "ق", "zh" to "ژ", "aa" to "آ", "oo" to "و", "ee" to "ی")
        val single = mapOf(
            'a' to "ا", 'b' to "ب", 'p' to "پ", 't' to "ت", 's' to "س", 'j' to "ج", 'h' to "ه",
            'd' to "د", 'r' to "ر", 'z' to "ز", 'f' to "ف", 'k' to "ک", 'g' to "گ", 'l' to "ل",
            'm' to "م", 'n' to "ن", 'v' to "و", 'w' to "و", 'o' to "و", 'u' to "و", 'y' to "ی", 'i' to "ی", 'e' to "ه"
        )
        return applyTable(s, multi, single)
    }

    private fun convertAmharic(s: String): String {
        val multi = listOf(
            "se" to "ሰ", "sa" to "ሳ", "si" to "ሲ", "su" to "ሱ", "so" to "ሶ",
            "la" to "ላ", "le" to "ለ", "li" to "ሊ", "lu" to "ሉ", "lo" to "ሎ",
            "ma" to "ማ", "me" to "መ", "mi" to "ሚ", "mu" to "ሙ", "mo" to "ሞ",
            "ba" to "ባ", "be" to "በ", "bi" to "ቢ", "bu" to "ቡ", "bo" to "ቦ",
            "na" to "ና", "ne" to "ነ", "ni" to "ኒ", "nu" to "ኑ", "no" to "ኖ",
            "ta" to "ታ", "te" to "ተ", "ti" to "ቲ", "tu" to "ቱ", "to" to "ቶ",
            "ka" to "ካ", "ke" to "ከ", "ki" to "ኪ", "ku" to "ኩ", "ko" to "ኮ",
            "ha" to "ሀ", "he" to "ሄ", "hi" to "ሂ", "hu" to "ሁ", "ho" to "ሆ",
            "da" to "ዳ", "de" to "ደ", "di" to "ዲ", "du" to "ዱ", "do" to "ዶ",
            "ra" to "ራ", "re" to "ረ", "ri" to "ሪ", "ru" to "ሩ", "ro" to "ሮ",
            "wa" to "ዋ", "we" to "ወ", "wu" to "ዉ", "ya" to "ያ", "ye" to "የ", "yi" to "ዪ", "za" to "ዛ", "ze" to "ዘ"
        )
        val single = mapOf(
            'a' to "አ", 'e' to "እ", 'i' to "ኢ", 'o' to "ኦ", 'u' to "ኡ",
            'm' to "ም", 'n' to "ን", 's' to "ስ", 'l' to "ል", 'r' to "ር", 'b' to "ብ", 't' to "ት", 'k' to "ክ", 'd' to "ድ"
        )
        return applyTable(s, multi, single)
    }

    private fun convertJapaneseHiragana(s: String): String {
        val multi = listOf(
            "shi" to "し", "chi" to "ち", "tsu" to "つ",
            "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
            "sa" to "さ", "su" to "す", "se" to "せ", "so" to "そ",
            "ta" to "た", "te" to "て", "to" to "と",
            "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
            "ha" to "は", "hi" to "ひ", "fu" to "ふ", "he" to "へ", "ho" to "ほ",
            "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
            "ya" to "や", "yu" to "ゆ", "yo" to "よ",
            "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
            "wa" to "わ", "wo" to "を", "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
            "da" to "だ", "de" to "で", "do" to "ど", "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ"
        )
        val single = mapOf('a' to "あ", 'i' to "い", 'u' to "う", 'e' to "え", 'o' to "お", 'n' to "ん")
        return applyTable(s, multi, single)
    }

    private fun applyTable(s: String, multi: List<Pair<String, String>>, single: Map<Char, String>): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            var matched = false
            for ((lat, nat) in multi) {
                if (s.startsWith(lat, i)) {
                    sb.append(nat)
                    i += lat.length
                    matched = true
                    break
                }
            }
            if (!matched) {
                val ch = s[i]
                sb.append(single[ch] ?: ch)
                i++
            }
        }
        return sb.toString()
    }
}
