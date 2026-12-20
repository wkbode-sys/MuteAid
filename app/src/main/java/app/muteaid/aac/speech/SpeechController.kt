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
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.TtsEngineMode
import app.muteaid.aac.model.VoiceOption
import app.muteaid.aac.model.VoiceStyleTag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import java.util.UUID

/**
 * Unified offline speech coordinator:
 * 1) Plays real-voice Message Banking clips when attached to a phrase
 * 2) Synthesizes with Sherpa-ONNX Offline Neural TTS (Piper/VITS & Kokoro) when installed & selected
 * 3) Falls back seamlessly to Android's built-in TextToSpeech with per-language locale/voice pairing
 */
class SpeechController(
    private val context: Context,
    val modelManager: NeuralModelManager,
    val voiceBank: VoiceBankController
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val sherpaTts = SherpaTtsEngine(modelManager)
    private var tts: TextToSpeech? = null
    private var voiceMap: Map<String, Voice> = emptyMap()
    private var audioFocusRequest: AudioFocusRequest? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _systemSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = combine(
        _systemSpeaking,
        sherpaTts.isSpeaking,
        voiceBank.isPlayingClip
    ) { sys, neural, clip -> sys || neural || clip }
        .stateIn(scope, SharingStarted.Eagerly, false)

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val loadedNeuralPackName: StateFlow<String?> = sherpaTts.loadedPackName

    private var pendingVoiceName: String? = null
    private var pendingRate: Float = 1.0f
    private var pendingPitch: Float = 1.0f
    private var pendingLanguage: AppLanguage = AppLanguage.ENGLISH
    private var pendingEngineMode: TtsEngineMode = TtsEngineMode.AUTO
    private var pendingNeuralPack: NeuralPackCatalogItem? = null
    private var pendingStyleTag: VoiceStyleTag = VoiceStyleTag.NORMAL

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
                        _systemSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _systemSpeaking.value = false
                        abandonAudioFocus()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _systemSpeaking.value = false
                        abandonAudioFocus()
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _systemSpeaking.value = false
                        abandonAudioFocus()
                    }
                })

                loadVoices(engine)
                applySystemVoiceAndLocale(engine)
                _errorMessage.value = null
                _isReady.value = true
            } else {
                _errorMessage.value = "Android TTS unavailable — you can still use downloaded Offline Neural voices."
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
        val activeLang = pendingLanguage.code

        val usable = voices.filter { v ->
            val features = v.features ?: emptySet()
            !features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }

        voiceMap = usable.associateBy { it.name }

        val sorted = usable.sortedWith(
            compareByDescending<Voice> { it.locale.language.equals(activeLang, ignoreCase = true) }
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
                quality = v.quality,
                languageCode = v.locale.language.lowercase()
            )
        }

        _availableVoices.value = options
    }

    private fun formatLocale(locale: Locale): String {
        val lang = locale.displayLanguage.ifBlank { locale.language }
        val country = locale.displayCountry
        return if (country.isNotBlank()) "$lang ($country)" else lang
    }

    fun applySettings(
        voiceName: String?,
        rate: Float,
        pitch: Float,
        language: AppLanguage,
        engineMode: TtsEngineMode,
        neuralPack: NeuralPackCatalogItem?,
        styleTag: VoiceStyleTag
    ) {
        pendingVoiceName = voiceName
        pendingRate = rate.coerceIn(0.4f, 2.2f)
        pendingPitch = pitch.coerceIn(0.5f, 1.8f)
        pendingLanguage = language
        pendingEngineMode = engineMode
        pendingNeuralPack = neuralPack
        pendingStyleTag = styleTag

        val engine = tts ?: return
        applySystemVoiceAndLocale(engine)
    }

    private fun applySystemVoiceAndLocale(engine: TextToSpeech) {
        val effRate = (pendingRate * pendingStyleTag.rateMult).coerceIn(0.45f, 2.2f)
        val effPitch = (pendingPitch * pendingStyleTag.pitchMult).coerceIn(0.55f, 1.8f)
        engine.setSpeechRate(effRate)
        engine.setPitch(effPitch)

        if (!pendingVoiceName.isNullOrBlank()) {
            voiceMap[pendingVoiceName]?.let { voice ->
                runCatching { engine.voice = voice }
                return
            }
        }

        // Otherwise automatically select the best installed system voice matching the active language
        val bestForLang = voiceMap.values
            .filter { it.locale.language.equals(pendingLanguage.code, ignoreCase = true) }
            .sortedWith(
                compareByDescending<Voice> { it.locale.toLanguageTag().equals(pendingLanguage.bcp47, ignoreCase = true) }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
            )
            .firstOrNull()

        if (bestForLang != null) {
            runCatching { engine.voice = bestForLang }
        } else {
            val locale = Locale.forLanguageTag(pendingLanguage.bcp47)
            val res = engine.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale(pendingLanguage.code))
            }
        }
    }

    fun speak(
        text: String,
        interrupt: Boolean = true,
        voiceClipPath: String? = null
    ) {
        // 1. If the phrase has a real-voice Message Banking clip, play it directly!
        if (!voiceClipPath.isNullOrBlank()) {
            stop()
            requestAudioFocus()
            voiceBank.playClip(voiceClipPath) {
                abandonAudioFocus()
            }
            return
        }

        val raw = text.trim()
        if (raw.isEmpty()) return

        // Detect optional inline emotion tags like [whisper] or [happy]
        var inlineStyle = pendingStyleTag
        var cleaned = raw
        if (cleaned.startsWith("[whisper]", ignoreCase = true)) {
            inlineStyle = VoiceStyleTag.WHISPER
            cleaned = cleaned.substring(9).trim()
        } else if (cleaned.startsWith("[happy]", ignoreCase = true)) {
            inlineStyle = VoiceStyleTag.HAPPY
            cleaned = cleaned.substring(7).trim()
        }
        if (cleaned.isEmpty()) return
        val spokenText = prepareForSpeech(cleaned)

        val effRate = (pendingRate * inlineStyle.rateMult).coerceIn(0.45f, 2.2f)
        val effPitch = (pendingPitch * inlineStyle.pitchMult).coerceIn(0.55f, 1.8f)
        val volumeGain = if (inlineStyle == VoiceStyleTag.WHISPER) 0.55f else 1.0f

        // 2. Try Sherpa-ONNX Offline Neural TTS when enabled and a matching neural pack is installed
        val neuralCandidate = pendingNeuralPack
        val shouldUseNeural = neuralCandidate != null &&
            modelManager.isInstalled(neuralCandidate.id) &&
            (pendingEngineMode == TtsEngineMode.SHERPA_NEURAL || pendingEngineMode == TtsEngineMode.AUTO)

        if (shouldUseNeural && neuralCandidate != null) {
            if (interrupt) stop()
            requestAudioFocus()
            sherpaTts.speak(
                text = spokenText,
                pack = neuralCandidate,
                speed = effRate,
                pitch = effPitch,
                volumeGain = volumeGain,
                onComplete = { abandonAudioFocus() }
            )
            return
        }

        // 3. Fallback to Android System TTS
        val engine = tts ?: return
        if (!_isReady.value) return
        if (interrupt) {
            sherpaTts.stop()
            voiceBank.stopPlayback()
        }

        engine.setSpeechRate(effRate)
        engine.setPitch(effPitch)
        requestAudioFocus()
        val queueMode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volumeGain)
        }
        engine.speak(spokenText, queueMode, params, utteranceId)
    }

    private fun prepareForSpeech(text: String): String {
        // Insert a brief pause between "Mute" and "Aid" so TTS articulates both the "t" and final "d" clearly
        return text.replace(Regex("\\bmute\\s*[-]?\\s*aid\\b", RegexOption.IGNORE_CASE), "Mute, Aid")
    }

    fun stop() {
        tts?.stop()
        sherpaTts.stop()
        voiceBank.stopPlayback()
        _systemSpeaking.value = false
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
        sherpaTts.release()
        tts?.shutdown()
        tts = null
        scope.cancel()
    }
}
