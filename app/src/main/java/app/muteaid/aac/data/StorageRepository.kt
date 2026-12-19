package app.muteaid.aac.data

import android.content.Context
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.AttentionSound
import app.muteaid.aac.model.HistoryEntry
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.model.SpeakMode
import app.muteaid.aac.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

class StorageRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val speakMode = runCatching {
            SpeakMode.valueOf(prefs.getString(KEY_SPEAK_MODE, SpeakMode.MANUAL.name)!!)
        }.getOrDefault(SpeakMode.MANUAL)

        val themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)

        val attentionSound = runCatching {
            AttentionSound.valueOf(
                prefs.getString(KEY_ATTENTION_SOUND, AttentionSound.GENTLE_CHIME.name)!!
            )
        }.getOrDefault(AttentionSound.GENTLE_CHIME)

        return AppSettings(
            selectedVoiceName = prefs.getString(KEY_VOICE_NAME, null),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f),
            pitch = prefs.getFloat(KEY_PITCH, 1.0f),
            speakMode = speakMode,
            autoClearAfterSpeak = prefs.getBoolean(KEY_AUTO_CLEAR, false),
            largePrint = prefs.getBoolean(KEY_LARGE_PRINT, false),
            wordDividers = prefs.getBoolean(KEY_WORD_DIVIDERS, true),
            showPredictionIcons = prefs.getBoolean(KEY_SHOW_ICONS, true),
            themeMode = themeMode,
            keepSavedPhrasesOpen = prefs.getBoolean(KEY_KEEP_SAVED_OPEN, false),
            savedPhraseTapSpeaks = prefs.getBoolean(KEY_SAVED_TAP_SPEAKS, true),
            attentionSound = attentionSound,
            attentionFlashlight = prefs.getBoolean(KEY_ATTENTION_FLASH, true)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_VOICE_NAME, settings.selectedVoiceName)
            .putFloat(KEY_SPEECH_RATE, settings.speechRate)
            .putFloat(KEY_PITCH, settings.pitch)
            .putString(KEY_SPEAK_MODE, settings.speakMode.name)
            .putBoolean(KEY_AUTO_CLEAR, settings.autoClearAfterSpeak)
            .putBoolean(KEY_LARGE_PRINT, settings.largePrint)
            .putBoolean(KEY_WORD_DIVIDERS, settings.wordDividers)
            .putBoolean(KEY_SHOW_ICONS, settings.showPredictionIcons)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putBoolean(KEY_KEEP_SAVED_OPEN, settings.keepSavedPhrasesOpen)
            .putBoolean(KEY_SAVED_TAP_SPEAKS, settings.savedPhraseTapSpeaks)
            .putString(KEY_ATTENTION_SOUND, settings.attentionSound.name)
            .putBoolean(KEY_ATTENTION_FLASH, settings.attentionFlashlight)
            .apply()
    }

    fun loadSavedPhrases(): List<SavedPhrase> {
        val raw = prefs.getString(KEY_SAVED_PHRASES, null)
        if (raw == null) {
            prefs.edit().putBoolean(KEY_FAITH_PACK_ADDED, true).apply()
            return defaultSavedPhrases()
        }
        val list = try {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<SavedPhrase>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                parsed.add(
                    SavedPhrase(
                        id = obj.optString("id"),
                        text = obj.optString("text"),
                        category = obj.optString("category", "Essentials")
                    )
                )
            }
            parsed
        } catch (_: Exception) {
            defaultSavedPhrases().toMutableList()
        }

        // One-time upgrade migration: add Faith phrases pack for existing users without overwriting their phrases
        if (!prefs.getBoolean(KEY_FAITH_PACK_ADDED, false)) {
            val existingTexts = list.map { it.text.lowercase() }.toSet()
            val toAdd = defaultFaithPhrases().filterNot { it.text.lowercase() in existingTexts }
            val merged = list + toAdd
            saveSavedPhrases(merged)
            prefs.edit().putBoolean(KEY_FAITH_PACK_ADDED, true).apply()
            return merged
        }
        return list
    }

    fun saveSavedPhrases(phrases: List<SavedPhrase>) {
        val arr = JSONArray()
        phrases.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("text", p.text)
            obj.put("category", p.category)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_PHRASES, arr.toString()).apply()
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<HistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    HistoryEntry(
                        id = obj.optString("id"),
                        text = obj.optString("text"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHistory(history: List<HistoryEntry>) {
        val arr = JSONArray()
        history.take(MAX_HISTORY_ITEMS).forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("text", entry.text)
            obj.put("timestamp", entry.timestamp)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun loadPredictionModel(): String = prefs.getString(KEY_PREDICTION_MODEL, "") ?: ""

    fun savePredictionModel(json: String) {
        prefs.edit().putString(KEY_PREDICTION_MODEL, json).apply()
    }

    companion object {
        private const val PREFS_NAME = "muteaid_aac_prefs"
        private const val KEY_VOICE_NAME = "voice_name"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_PITCH = "pitch"
        private const val KEY_SPEAK_MODE = "speak_mode"
        private const val KEY_AUTO_CLEAR = "auto_clear"
        private const val KEY_LARGE_PRINT = "large_print"
        private const val KEY_WORD_DIVIDERS = "word_dividers"
        private const val KEY_SHOW_ICONS = "show_icons"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_KEEP_SAVED_OPEN = "keep_saved_open"
        private const val KEY_SAVED_TAP_SPEAKS = "saved_tap_speaks"
        private const val KEY_ATTENTION_SOUND = "attention_sound"
        private const val KEY_ATTENTION_FLASH = "attention_flash"
        private const val KEY_SAVED_PHRASES = "saved_phrases"
        private const val KEY_FAITH_PACK_ADDED = "faith_pack_v1_added"
        private const val KEY_HISTORY = "history"
        private const val KEY_PREDICTION_MODEL = "prediction_model"
        private const val MAX_HISTORY_ITEMS = 80

        fun defaultSavedPhrases(): List<SavedPhrase> = listOf(
            // Voice Loss & Essentials
            SavedPhrase(text = "I have lost my voice, so I'm using this app to speak.", category = "Essentials"),
            SavedPhrase(text = "Hold on a second, I'm typing my reply.", category = "Essentials"),
            SavedPhrase(text = "Yes", category = "Essentials"),
            SavedPhrase(text = "No", category = "Essentials"),
            SavedPhrase(text = "Thank you so much!", category = "Essentials"),
            SavedPhrase(text = "Excuse me.", category = "Essentials"),
            SavedPhrase(text = "Could you please repeat that?", category = "Essentials"),
            SavedPhrase(text = "No thank you, I'm all set.", category = "Essentials"),

            // Sentence Starters (Spoken-style incomplete phrases)
            SavedPhrase(text = "I would like...", category = "Starters"),
            SavedPhrase(text = "Could I please have...", category = "Starters"),
            SavedPhrase(text = "Can you help me with...", category = "Starters"),
            SavedPhrase(text = "I am looking for...", category = "Starters"),
            SavedPhrase(text = "Where is the...", category = "Starters"),

            // Medical & Pharmacy
            SavedPhrase(text = "I have lost my voice and have a sore throat.", category = "Medical"),
            SavedPhrase(text = "I am here for an appointment.", category = "Medical"),
            SavedPhrase(text = "I need to pick up a prescription.", category = "Medical"),
            SavedPhrase(text = "I need a few minutes to rest.", category = "Medical"),

            // Food & Drink
            SavedPhrase(text = "Warm water, please.", category = "Food & Drink"),
            SavedPhrase(text = "Hot tea with honey, please.", category = "Food & Drink"),
            SavedPhrase(text = "Could I get the check, please?", category = "Food & Drink")
        ) + defaultFaithPhrases()

        fun defaultFaithPhrases(): List<SavedPhrase> = listOf(
            SavedPhrase(text = "Praise God!", category = "Faith"),
            SavedPhrase(text = "Thank God!", category = "Faith"),
            SavedPhrase(text = "Amen!", category = "Faith"),
            SavedPhrase(text = "God bless you!", category = "Faith"),
            SavedPhrase(text = "Let's pray about that.", category = "Faith"),
            SavedPhrase(text = "I will pray for you.", category = "Faith"),
            SavedPhrase(text = "I'm praying for you and your family.", category = "Faith"),
            SavedPhrase(text = "Would you pray with me?", category = "Faith"),
            SavedPhrase(text = "Thank you for praying for me.", category = "Faith"),
            SavedPhrase(text = "Read your Bible.", category = "Faith"),
            SavedPhrase(text = "Let's read Scripture together.", category = "Faith"),
            SavedPhrase(text = "Go to church.", category = "Faith"),
            SavedPhrase(text = "See you at church!", category = "Faith"),
            SavedPhrase(text = "The Lord is good.", category = "Faith"),
            SavedPhrase(text = "God is faithful.", category = "Faith"),
            SavedPhrase(text = "Trust in the Lord.", category = "Faith"),
            SavedPhrase(text = "Have a blessed day!", category = "Faith"),
            SavedPhrase(text = "Let's pray for...", category = "Faith"),
            SavedPhrase(text = "I'm thankful to God for...", category = "Faith")
        )
    }
}
