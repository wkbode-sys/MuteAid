package app.muteaid.aac.speech

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import app.muteaid.aac.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class SpeechController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var voiceMap: Map<String, Voice> = emptyMap()
    private var audioFocusRequest: AudioFocusRequest? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var pendingVoiceName: String? = null
    private var pendingRate: Float = 1.0f
    private var pendingPitch: Float = 1.0f

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        abandonAudioFocus()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        abandonAudioFocus()
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _isSpeaking.value = false
                        abandonAudioFocus()
                    }
                })

                val defaultLang = engine.setLanguage(Locale.getDefault())
                if (defaultLang == TextToSpeech.LANG_MISSING_DATA ||
                    defaultLang == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.setLanguage(Locale.US)
                }

                loadVoices(engine)
                applySettings(pendingVoiceName, pendingRate, pendingPitch)
                _errorMessage.value = null
                _isReady.value = true
            } else {
                _errorMessage.value = "Text-to-speech engine could not be initialized. Check Android Speech settings."
                _isReady.value = false
            }
        }
    }

    fun refreshVoices() {
        val engine = tts ?: return
        if (_isReady.value) {
            loadVoices(engine)
        }
    }

    private fun loadVoices(engine: TextToSpeech) {
        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val deviceLang = Locale.getDefault().language
        val deviceCountry = Locale.getDefault().country

        // Filter out broken/not-installed voices where possible
        val usable = voices.filter { v ->
            val features = v.features ?: emptySet()
            !features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }

        voiceMap = usable.associateBy { it.name }

        // Group and label nicely per locale so users see clean names instead of raw engine IDs
        val sorted = usable.sortedWith(
            compareByDescending<Voice> { it.locale.language == deviceLang && it.locale.country == deviceCountry }
                .thenByDescending { it.locale.language == deviceLang }
                .thenByDescending { it.quality }
                .thenByDescending { !it.isNetworkConnectionRequired }
                .thenBy { it.locale.displayName }
                .thenBy { it.name }
        )

        val counters = mutableMapOf<String, Int>()
        val options = sorted.map { v ->
            val localeTag = formatLocale(v.locale)
            val idx = (counters[localeTag] ?: 0) + 1
            counters[localeTag] = idx
            val qualityTag = when {
                v.quality >= Voice.QUALITY_VERY_HIGH -> "HD"
                v.quality >= Voice.QUALITY_HIGH -> "High"
                else -> "Standard"
            }
            val modeTag = if (v.isNetworkConnectionRequired) "Online" else "Offline"
            VoiceOption(
                name = v.name,
                displayName = "$localeTag • Voice $idx",
                localeDisplay = "$qualityTag • $modeTag",
                isOffline = !v.isNetworkConnectionRequired,
                quality = v.quality
            )
        }

        _availableVoices.value = options
    }

    private fun formatLocale(locale: Locale): String {
        val lang = locale.displayLanguage.ifBlank { locale.language }
        val country = locale.displayCountry
        return if (country.isNotBlank()) "$lang ($country)" else lang
    }

    fun applySettings(voiceName: String?, rate: Float, pitch: Float) {
        pendingVoiceName = voiceName
        pendingRate = rate.coerceIn(0.4f, 2.2f)
        pendingPitch = pitch.coerceIn(0.5f, 1.8f)

        val engine = tts ?: return
        engine.setSpeechRate(pendingRate)
        engine.setPitch(pendingPitch)
        if (!voiceName.isNullOrBlank()) {
            voiceMap[voiceName]?.let { voice ->
                runCatching { engine.voice = voice }
            }
        }
    }

    fun speak(text: String, interrupt: Boolean = true) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val engine = tts ?: return
        if (!_isReady.value) return

        requestAudioFocus()
        val queueMode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        engine.speak(cleaned, queueMode, params, utteranceId)
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        abandonAudioFocus()
    }

    fun isMediaVolumeLow(): Boolean {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return current.toFloat() / max.toFloat() < 0.2f
    }

    fun boostVolumeToComfortableLevel() {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (max * 0.75f).toInt().coerceIn(1, max)
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            target,
            AudioManager.FLAG_SHOW_UI
        )
    }

    fun openSystemVoiceInstaller(activityContext: Context) {
        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
        runCatching {
            activityContext.startActivity(installIntent)
        }.onFailure {
            // Fallback to Android Accessibility / TTS Settings
            runCatching {
                val settingsIntent = Intent("com.android.settings.TTS_SETTINGS")
                activityContext.startActivity(settingsIntent)
            }
        }
    }

    private fun requestAudioFocus() {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .build()
        audioFocusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        audioFocusRequest = null
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}
