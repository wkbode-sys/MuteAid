package app.muteaid.aac.model

import java.util.UUID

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

data class PredictedWord(
    val word: String,
    val icon: String? = null,
    val isPersonal: Boolean = false
)

data class SavedPhrase(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val category: String = "Essentials"
) {
    val isIncompleteStarter: Boolean
        get() = text.trimEnd().endsWith("...")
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
    val quality: Int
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
    val attentionFlashlight: Boolean = true
)
