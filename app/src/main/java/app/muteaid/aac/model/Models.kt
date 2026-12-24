package app.muteaid.aac.model

import java.util.UUID

enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val bcp47: String,
    val flag: String,
    val isRtl: Boolean = false,
    val usesSpaces: Boolean = true,
    val supportsTransliteration: Boolean = false
) {
    ENGLISH("en", "English", "English", "en-US", "🇬🇧"),
    FLEMISH("nl-be", "Flemish (Belgium)", "Vlaams", "nl-BE", "🇧🇪"),
    DUTCH("nl", "Dutch (Netherlands)", "Nederlands", "nl-NL", "🇳🇱"),
    FRENCH("fr", "French", "Français", "fr-BE", "🇫🇷"),
    GERMAN("de", "German", "Deutsch", "de-DE", "🇩🇪"),
    PORTUGUESE("pt", "Portuguese", "Português", "pt-BR", "🇧🇷"),
    ITALIAN("it", "Italian", "Italiano", "it-IT", "🇮🇹"),
    RUSSIAN("ru", "Russian", "Русский", "ru-RU", "🇷🇺", supportsTransliteration = true),
    ARMENIAN("hy", "Armenian", "Հայերեն", "hy-AM", "🇦🇲", supportsTransliteration = true),
    AMHARIC("am", "Amharic", "አማርኛ", "am-ET", "🇪🇹", supportsTransliteration = true),
    CHINESE("zh", "Chinese", "中文", "zh-CN", "🇨🇳", usesSpaces = false, supportsTransliteration = true),
    JAPANESE("ja", "Japanese", "日本語", "ja-JP", "🇯🇵", usesSpaces = false, supportsTransliteration = true),
    TURKISH("tr", "Turkish", "Türkçe", "tr-TR", "🇹🇷"),
    PERSIAN("fa", "Persian", "فارسی", "fa-IR", "🇮🇷", isRtl = true, supportsTransliteration = true);

    val shortBadge: String
        get() = if (this == FLEMISH) "$flag VL" else "$flag ${code.uppercase()}"

    val fullLabel: String
        get() = if (englishName == nativeName) "$flag $englishName" else "$flag $englishName ($nativeName)"

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class SpeakContext(
    val displayName: String,
    val emoji: String
) {
    EVERYDAY("Everyday", "💬"),
    FAITH("Faith", "🙏"),
    HOME("Home", "🏠"),
    MEDICAL("Medical", "🩺"),
    RESTAURANT("Food & Drink", "☕"),
    SHOPPING("Shopping", "🛒"),
    EMERGENCY("Urgent", "🚨"),
    FEELINGS("Feelings", "🙂"),
    WORK("Work", "💼")
}

enum class SpeakMode(val label: String, val description: String) {
    MANUAL("Tap Speak", "Only speak when you tap the Speak button"),
    WORD_BY_WORD("Speak Each Word", "Speak each word as you tap or finish typing it"),
    ON_PUNCTUATION("Speak on Punctuation", "Speak automatically when you type . ? or !")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AttentionSound(val label: String) {
    GENTLE_CHIME("Gentle Chime"),
    DOUBLE_BELL("Double Bell"),
    CLEAR_ALERT("Clear Alert")
}

enum class TtsEngineMode(val label: String, val description: String) {
    AUTO("Smart Auto", "Uses downloaded offline neural voice for active language, otherwise Android TTS"),
    SHERPA_NEURAL("Offline Neural (Sherpa-ONNX)", "Uses Piper/VITS & Kokoro neural voices locally"),
    SYSTEM_TTS("Android System TTS", "Uses voices installed on your Android device")
}

enum class VoiceStyleTag(val label: String, val tagPrefix: String, val rateMult: Float, val pitchMult: Float) {
    NORMAL("Natural", "", 1.0f, 1.0f),
    WHISPER("Quiet / Whisper", "[whisper]", 0.88f, 0.90f),
    HAPPY("Warm / Bright", "[happy]", 1.06f, 1.08f)
}

enum class NeuralPackKind(val label: String) {
    PIPER_VITS("Piper VITS Voice"),
    MMS_VITS("Meta MMS Neural Voice"),
    KOKORO("Kokoro Neural Voice"),
    WHISPER_ASR("Whisper Offline Speech-to-Text"),
    SENSE_VOICE_ASR("SenseVoice Multilingual ASR"),
    LOCAL_ONNX("Imported Local ONNX Voice")
}

data class NeuralPackCatalogItem(
    val id: String,
    val displayName: String,
    val languageCode: String,
    val localeTag: String,
    val kind: NeuralPackKind,
    val sizeMb: Int,
    val downloadUrl: String,
    val description: String,
    val speakerId: Int = 0,
    val tokensUrl: String = ""
)

data class PackDownloadProgress(
    val packId: String,
    val progress: Float, // 0f..1f, negative for indeterminate
    val statusText: String
)

data class CommunicationProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val spokenLanguage: AppLanguage,
    val homeLanguage: AppLanguage = spokenLanguage,
    val bilingualBridgeMode: Boolean = false,
    val systemVoiceName: String? = null,
    val neuralPackId: String? = null
)

data class PredictedWord(
    val word: String,
    val icon: String? = null,
    val isPersonal: Boolean = false,
    val secondaryLabel: String? = null
)

data class SavedPhrase(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val category: String = "Essentials",
    val languageCode: String = "en",
    val voiceClipPath: String? = null,
    val secondaryLabel: String? = null
) {
    val isIncompleteStarter: Boolean
        get() = text.trimEnd().endsWith("...")

    val hasVoiceClip: Boolean
        get() = !voiceClipPath.isNullOrBlank()
}

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class VoiceOption(
    val name: String,
    val displayName: String,
    val localeDisplay: String,
    val isOffline: Boolean,
    val quality: Int,
    val languageCode: String = ""
)

enum class HarvestSource(val label: String) {
    CHAT_IMPORT("Chat / Email Export"),
    LISTENING_MODE("Listening Mode"),
    SHARED_TEXT("Shared to MuteAid")
}

data class HarvestedPhrase(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val count: Int = 1,
    val source: HarvestSource = HarvestSource.CHAT_IMPORT,
    val suggestedCategory: String = "Everyday",
    val audioClipPath: String? = null,
    val selected: Boolean = true
)

data class PronunciationRule(
    val id: String = UUID.randomUUID().toString(),
    val written: String,
    val spoken: String,
    val slowEmphasis: Boolean = true,
    val speedFactor: Float = 0.78f
)

data class AppSettings(
    val selectedVoiceName: String? = null,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val speakMode: SpeakMode = SpeakMode.MANUAL,
    val autoClearAfterSpeak: Boolean = false,
    val largePrint: Boolean = false,
    val wordDividers: Boolean = true,
    val showPredictionIcons: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val keepSavedPhrasesOpen: Boolean = false,
    val savedPhraseTapSpeaks: Boolean = true,
    val attentionSound: AttentionSound = AttentionSound.GENTLE_CHIME,
    val attentionFlashlight: Boolean = true,
    // v2.0.0 Multilingual, Neural TTS & Prep settings
    val spokenLanguage: AppLanguage = AppLanguage.ENGLISH,
    val homeLanguage: AppLanguage = AppLanguage.ENGLISH,
    val bilingualBridgeMode: Boolean = false,
    val showTransliterationBar: Boolean = true,
    val ttsEngineMode: TtsEngineMode = TtsEngineMode.AUTO,
    val selectedNeuralPackId: String? = null,
    val selectedAsrPackId: String? = null,
    val voiceStyleTag: VoiceStyleTag = VoiceStyleTag.NORMAL,
    val messageBankingInListeningMode: Boolean = false,
    val activeProfileId: String = "profile_en_default",
    val voiceByLanguage: Map<String, String> = emptyMap(),
    val neuralPackByLanguage: Map<String, String> = emptyMap(),
    val enabledLanguages: Set<String> = AppLanguage.entries.map { it.code }.toSet(),
    val pronunciationRules: List<PronunciationRule> = defaultPronunciationRules()
) {
    fun effectiveEnabledCodes(): Set<String> {
        val base = enabledLanguages.ifEmpty { AppLanguage.entries.map { it.code }.toSet() }.toMutableSet()
        base.add(spokenLanguage.code)
        if (bilingualBridgeMode) base.add(homeLanguage.code)
        return base
    }

    fun visibleLanguages(): List<AppLanguage> {
        val codes = effectiveEnabledCodes()
        return AppLanguage.entries.filter { it.code in codes }
    }

    companion object {
        const val MAX_ACTIVE_LANGUAGES = 3

        fun defaultPronunciationRules(): List<PronunciationRule> = listOf(
            PronunciationRule(
                id = "pron_muteaid",
                written = "MuteAid",
                spoken = "Mute, Aid",
                slowEmphasis = true,
                speedFactor = 0.78f
            ),
            PronunciationRule(
                id = "pron_mute_aid",
                written = "Mute aid",
                spoken = "Mute, Aid",
                slowEmphasis = true,
                speedFactor = 0.78f
            )
        )
    }
}
