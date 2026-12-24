package app.muteaid.aac.data

import android.content.Context
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.AppSettings
import app.muteaid.aac.model.AttentionSound
import app.muteaid.aac.model.CommunicationProfile
import app.muteaid.aac.model.HarvestSource
import app.muteaid.aac.model.HarvestedPhrase
import app.muteaid.aac.model.HistoryEntry
import app.muteaid.aac.model.PronunciationRule
import app.muteaid.aac.model.SavedPhrase
import app.muteaid.aac.model.SpeakMode
import app.muteaid.aac.model.ThemeMode
import app.muteaid.aac.model.TtsEngineMode
import app.muteaid.aac.model.VoiceStyleTag
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class StorageRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun detectedDeviceLanguage(): AppLanguage {
        val loc = Locale.getDefault()
        if (loc.language.equals("nl", ignoreCase = true) && loc.country.equals("BE", ignoreCase = true)) {
            return AppLanguage.FLEMISH
        }
        return AppLanguage.fromCode(loc.language)
    }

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

        val ttsEngineMode = runCatching {
            TtsEngineMode.valueOf(prefs.getString(KEY_TTS_ENGINE_MODE, TtsEngineMode.AUTO.name)!!)
        }.getOrDefault(TtsEngineMode.AUTO)

        val styleTag = runCatching {
            VoiceStyleTag.valueOf(prefs.getString(KEY_VOICE_STYLE, VoiceStyleTag.NORMAL.name)!!)
        }.getOrDefault(VoiceStyleTag.NORMAL)

        // Immediately reflect the user's Android device language on first launch!
        val deviceLang = detectedDeviceLanguage()
        val spokenLang = AppLanguage.fromCode(prefs.getString(KEY_SPOKEN_LANG, deviceLang.code))
        val homeLang = AppLanguage.fromCode(prefs.getString(KEY_HOME_LANG, spokenLang.code))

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
            attentionFlashlight = prefs.getBoolean(KEY_ATTENTION_FLASH, true),
            spokenLanguage = spokenLang,
            homeLanguage = homeLang,
            bilingualBridgeMode = prefs.getBoolean(KEY_BILINGUAL_BRIDGE, false),
            showTransliterationBar = prefs.getBoolean(KEY_TRANSLITERATION_BAR, true),
            ttsEngineMode = ttsEngineMode,
            selectedNeuralPackId = prefs.getString(KEY_NEURAL_PACK_ID, null),
            selectedAsrPackId = prefs.getString(KEY_ASR_PACK_ID, null),
            voiceStyleTag = styleTag,
            messageBankingInListeningMode = prefs.getBoolean(KEY_LISTENING_BANKING, false),
            activeProfileId = prefs.getString(KEY_ACTIVE_PROFILE_ID, "profile_en_default") ?: "profile_en_default",
            voiceByLanguage = parseStringMap(prefs.getString(KEY_VOICE_BY_LANG, null)),
            neuralPackByLanguage = parseStringMap(prefs.getString(KEY_NEURAL_BY_LANG, null)),
            enabledLanguages = parseStringSet(prefs.getString(KEY_ENABLED_LANGUAGES, null))
                ?: AppLanguage.entries.map { it.code }.toSet(),
            pronunciationRules = parsePronunciationRules(prefs.getString(KEY_PRONUNCIATION_RULES, null))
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
            .putString(KEY_SPOKEN_LANG, settings.spokenLanguage.code)
            .putString(KEY_HOME_LANG, settings.homeLanguage.code)
            .putBoolean(KEY_BILINGUAL_BRIDGE, settings.bilingualBridgeMode)
            .putBoolean(KEY_TRANSLITERATION_BAR, settings.showTransliterationBar)
            .putString(KEY_TTS_ENGINE_MODE, settings.ttsEngineMode.name)
            .putString(KEY_NEURAL_PACK_ID, settings.selectedNeuralPackId)
            .putString(KEY_ASR_PACK_ID, settings.selectedAsrPackId)
            .putString(KEY_VOICE_STYLE, settings.voiceStyleTag.name)
            .putBoolean(KEY_LISTENING_BANKING, settings.messageBankingInListeningMode)
            .putString(KEY_ACTIVE_PROFILE_ID, settings.activeProfileId)
            .putString(KEY_VOICE_BY_LANG, serializeStringMap(settings.voiceByLanguage))
            .putString(KEY_NEURAL_BY_LANG, serializeStringMap(settings.neuralPackByLanguage))
            .putString(KEY_ENABLED_LANGUAGES, settings.enabledLanguages.joinToString(","))
            .putString(KEY_PRONUNCIATION_RULES, serializePronunciationRules(settings.pronunciationRules))
            .apply()
    }

    fun loadProfiles(): List<CommunicationProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return defaultProfiles()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CommunicationProfile(
                    id = o.optString("id"),
                    name = o.optString("name", "Profile"),
                    spokenLanguage = AppLanguage.fromCode(o.optString("spokenLang", "en")),
                    homeLanguage = AppLanguage.fromCode(o.optString("homeLang", "en")),
                    bilingualBridgeMode = o.optBoolean("bridge", false),
                    systemVoiceName = o.optString("voice").takeIf { it.isNotBlank() },
                    neuralPackId = o.optString("neuralPack").takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(defaultProfiles()).ifEmpty { defaultProfiles() }
    }

    fun saveProfiles(profiles: List<CommunicationProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("spokenLang", p.spokenLanguage.code)
                    put("homeLang", p.homeLanguage.code)
                    put("bridge", p.bilingualBridgeMode)
                    put("voice", p.systemVoiceName ?: "")
                    put("neuralPack", p.neuralPackId ?: "")
                }
            )
        }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    fun loadSavedPhrases(): List<SavedPhrase> {
        val raw = prefs.getString(KEY_SAVED_PHRASES, null)
        if (raw == null) {
            prefs.edit().putBoolean(KEY_FAITH_PACK_ADDED, true).apply()
            val deviceLang = detectedDeviceLanguage()
            return if (deviceLang == AppLanguage.ENGLISH) {
                defaultSavedPhrases()
            } else {
                MultilingualData.defaultPhrasesFor(deviceLang)
            }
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
                        category = obj.optString("category", "Essentials"),
                        languageCode = obj.optString("lang", "en"),
                        voiceClipPath = obj.optString("voiceClip").takeIf { it.isNotBlank() },
                        secondaryLabel = obj.optString("secondaryLabel").takeIf { it.isNotBlank() }
                    )
                )
            }
            parsed
        } catch (_: Exception) {
            defaultSavedPhrases().toMutableList()
        }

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
            obj.put("lang", p.languageCode)
            obj.put("voiceClip", p.voiceClipPath ?: "")
            obj.put("secondaryLabel", p.secondaryLabel ?: "")
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_PHRASES, arr.toString()).apply()
    }

    fun loadHarvestQueue(): List<HarvestedPhrase> {
        val raw = prefs.getString(KEY_HARVEST_QUEUE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HarvestedPhrase(
                    id = o.optString("id"),
                    text = o.optString("text"),
                    count = o.optInt("count", 1),
                    source = runCatching { HarvestSource.valueOf(o.optString("source")) }
                        .getOrDefault(HarvestSource.CHAT_IMPORT),
                    suggestedCategory = o.optString("category", "Everyday"),
                    audioClipPath = o.optString("audioClip").takeIf { it.isNotBlank() },
                    selected = o.optBoolean("selected", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveHarvestQueue(items: List<HarvestedPhrase>) {
        val arr = JSONArray()
        items.take(100).forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("text", h.text)
                    put("count", h.count)
                    put("source", h.source.name)
                    put("category", h.suggestedCategory)
                    put("audioClip", h.audioClipPath ?: "")
                    put("selected", h.selected)
                }
            )
        }
        prefs.edit().putString(KEY_HARVEST_QUEUE, arr.toString()).apply()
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

    private fun parsePronunciationRules(raw: String?): List<PronunciationRule> {
        if (raw == null) return AppSettings.defaultPronunciationRules()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PronunciationRule(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    written = o.optString("written"),
                    spoken = o.optString("spoken"),
                    slowEmphasis = o.optBoolean("slow", true),
                    speedFactor = o.optDouble("speed", 0.78).toFloat().coerceIn(0.50f, 1.0f)
                )
            }.filter { it.written.isNotBlank() }
        }.getOrDefault(AppSettings.defaultPronunciationRules())
    }

    private fun serializePronunciationRules(rules: List<PronunciationRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("written", r.written)
                    put("spoken", r.spoken)
                    put("slow", r.slowEmphasis)
                    put("speed", r.speedFactor.toDouble())
                }
            )
        }
        return arr.toString()
    }

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            obj.keys().forEach { k -> map[k] = obj.optString(k) }
            map
        }.getOrDefault(emptyMap())
    }

    private fun parseStringSet(raw: String?): Set<String>? {
        if (raw.isNullOrBlank()) return null
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet().takeIf { it.isNotEmpty() }
    }

    private fun serializeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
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
        private const val KEY_SPOKEN_LANG = "spoken_lang"
        private const val KEY_HOME_LANG = "home_lang"
        private const val KEY_BILINGUAL_BRIDGE = "bilingual_bridge"
        private const val KEY_TRANSLITERATION_BAR = "transliteration_bar"
        private const val KEY_TTS_ENGINE_MODE = "tts_engine_mode"
        private const val KEY_NEURAL_PACK_ID = "neural_pack_id"
        private const val KEY_ASR_PACK_ID = "asr_pack_id"
        private const val KEY_VOICE_STYLE = "voice_style"
        private const val KEY_LISTENING_BANKING = "listening_banking"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_VOICE_BY_LANG = "voice_by_lang"
        private const val KEY_NEURAL_BY_LANG = "neural_by_lang"
        private const val KEY_ENABLED_LANGUAGES = "enabled_languages"
        private const val KEY_PRONUNCIATION_RULES = "pronunciation_rules"
        private const val KEY_PROFILES = "comm_profiles"
        private const val KEY_SAVED_PHRASES = "saved_phrases"
        private const val KEY_FAITH_PACK_ADDED = "faith_pack_v1_added"
        private const val KEY_HARVEST_QUEUE = "harvest_queue"
        private const val KEY_HISTORY = "history"
        private const val KEY_PREDICTION_MODEL = "prediction_model"
        private const val MAX_HISTORY_ITEMS = 80

        fun defaultProfiles(): List<CommunicationProfile> = listOf(
            CommunicationProfile(
                id = "profile_en_default",
                name = "English Everyday",
                spokenLanguage = AppLanguage.ENGLISH,
                homeLanguage = AppLanguage.ENGLISH,
                bilingualBridgeMode = false,
                neuralPackId = "vits-piper-en_US-lessac-medium-int8"
            ),
            CommunicationProfile(
                id = "profile_nl_home",
                name = "Flemish Home (Belgium)",
                spokenLanguage = AppLanguage.FLEMISH,
                homeLanguage = AppLanguage.FLEMISH,
                bilingualBridgeMode = false,
                neuralPackId = "vits-piper-nl_BE-nathalie-medium-int8"
            ),
            CommunicationProfile(
                id = "profile_bridge_en_nl",
                name = "Bridge: Flemish → English",
                spokenLanguage = AppLanguage.ENGLISH,
                homeLanguage = AppLanguage.FLEMISH,
                bilingualBridgeMode = true,
                neuralPackId = "vits-piper-en_US-lessac-medium-int8"
            )
        )

        fun defaultSavedPhrases(): List<SavedPhrase> = listOf(
            SavedPhrase(text = "I have lost my voice, so I'm using this app to speak.", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "Hold on a second, I'm typing my reply.", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "Yes", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "No", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "Thank you so much!", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "Excuse me.", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "Could you please repeat that?", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "No thank you, I'm all set.", category = "Essentials", languageCode = "en"),
            SavedPhrase(text = "I would like...", category = "Starters", languageCode = "en"),
            SavedPhrase(text = "Could I please have...", category = "Starters", languageCode = "en"),
            SavedPhrase(text = "Can you help me with...", category = "Starters", languageCode = "en"),
            SavedPhrase(text = "I am looking for...", category = "Starters", languageCode = "en"),
            SavedPhrase(text = "Where is the...", category = "Starters", languageCode = "en"),
            SavedPhrase(text = "I have lost my voice and have a sore throat.", category = "Medical", languageCode = "en"),
            SavedPhrase(text = "I am here for an appointment.", category = "Medical", languageCode = "en"),
            SavedPhrase(text = "I need to pick up a prescription.", category = "Medical", languageCode = "en"),
            SavedPhrase(text = "I need a few minutes to rest.", category = "Medical", languageCode = "en"),
            SavedPhrase(text = "Warm water, please.", category = "Food & Drink", languageCode = "en"),
            SavedPhrase(text = "Hot tea with honey, please.", category = "Food & Drink", languageCode = "en"),
            SavedPhrase(text = "Could I get the check, please?", category = "Food & Drink", languageCode = "en")
        ) + defaultFaithPhrases()

        fun defaultFaithPhrases(): List<SavedPhrase> = listOf(
            SavedPhrase(text = "Praise God!", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Thank God!", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Amen!", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "God bless you!", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Let's pray about that.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "I will pray for you.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "I'm praying for you and your family.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Would you pray with me?", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Thank you for praying for me.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Read your Bible.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Let's read Scripture together.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Go to church.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "See you at church!", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "The Lord is good.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "God is faithful.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Trust in the Lord.", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Have a blessed day!", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "Let's pray for...", category = "Faith", languageCode = "en"),
            SavedPhrase(text = "I'm thankful to God for...", category = "Faith", languageCode = "en")
        )
    }
}
