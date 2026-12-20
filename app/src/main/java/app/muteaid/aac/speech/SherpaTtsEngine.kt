package app.muteaid.aac.speech

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.NeuralPackKind
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Runs offline neural Text-to-Speech (Piper/VITS and Kokoro-82M) via k2-fsa/sherpa-onnx
 * and plays synthesized PCM audio directly through Android AudioTrack.
 */
class SherpaTtsEngine(private val modelManager: NeuralModelManager) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loadedPackId: String? = null
    private var offlineTts: OfflineTts? = null
    private var activeTrack: AudioTrack? = null
    private var speakJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _loadedPackName = MutableStateFlow<String?>(null)
    val loadedPackName: StateFlow<String?> = _loadedPackName.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    @Synchronized
    fun ensureLoaded(pack: NeuralPackCatalogItem): Boolean {
        if (loadedPackId == pack.id && offlineTts != null) return true
        releaseModel()

        val dir = modelManager.packDir(pack.id)
        if (!dir.exists()) {
            _lastError.value = "Voice pack ${pack.displayName} is not installed."
            return false
        }

        return runCatching {
            val files = dir.walkTopDown().toList()
            val onnxFile = files.firstOrNull { it.isFile && it.name.endsWith(".onnx", ignoreCase = true) }
                ?: error("Missing .onnx model file in ${pack.displayName}")
            val tokensFile = files.firstOrNull { it.isFile && it.name.equals("tokens.txt", ignoreCase = true) }
            val espeakDir = files.firstOrNull { it.isDirectory && it.name.equals("espeak-ng-data", ignoreCase = true) }
            val dictDir = files.firstOrNull { it.isDirectory && it.name.equals("dict", ignoreCase = true) }
            val lexiconFile = files.firstOrNull { it.isFile && it.name.startsWith("lexicon", ignoreCase = true) && it.name.endsWith(".txt") }
            val voicesFile = files.firstOrNull { it.isFile && it.name.endsWith("voices.bin", ignoreCase = true) }

            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

            val modelConfig = if (pack.kind == NeuralPackKind.KOKORO || voicesFile != null) {
                OfflineTtsModelConfig(
                    kokoro = OfflineTtsKokoroModelConfig(
                        model = onnxFile.absolutePath,
                        voices = voicesFile?.absolutePath ?: "",
                        tokens = tokensFile?.absolutePath ?: "",
                        dataDir = espeakDir?.absolutePath ?: "",
                        lexicon = lexiconFile?.absolutePath ?: "",
                        dictDir = dictDir?.absolutePath ?: ""
                    ),
                    numThreads = threads,
                    debug = false,
                    provider = "cpu"
                )
            } else {
                OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = onnxFile.absolutePath,
                        lexicon = lexiconFile?.absolutePath ?: "",
                        tokens = tokensFile?.absolutePath ?: "",
                        dataDir = espeakDir?.absolutePath ?: "",
                        dictDir = dictDir?.absolutePath ?: ""
                    ),
                    numThreads = threads,
                    debug = false,
                    provider = "cpu"
                )
            }

            val config = OfflineTtsConfig(
                model = modelConfig,
                maxNumSentences = 2
            )
            offlineTts = OfflineTts(assetManager = null, config = config)
            loadedPackId = pack.id
            _loadedPackName.value = pack.displayName
            _lastError.value = null
            true
        }.getOrElse { err ->
            _lastError.value = "Could not load offline voice: ${err.message}"
            releaseModel()
            false
        }
    }

    fun speak(
        text: String,
        pack: NeuralPackCatalogItem,
        speed: Float = 1.0f,
        pitch: Float = 1.0f,
        volumeGain: Float = 1.0f,
        onComplete: () -> Unit = {}
    ) {
        stop()
        speakJob = scope.launch {
            _isSpeaking.value = true
            try {
                if (!ensureLoaded(pack)) {
                    _isSpeaking.value = false
                    onComplete()
                    return@launch
                }
                val engine = offlineTts ?: return@launch
                val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
                val audio = engine.generate(
                    text = text,
                    sid = pack.speakerId,
                    speed = clampedSpeed
                )
                val samples = audio.samples
                if (samples.isEmpty()) return@launch

                // Apply subtle pitch adjustment via playback sample rate scaling
                val playbackRate = (audio.sampleRate * pitch.coerceIn(0.7f, 1.35f))
                    .roundToInt()
                    .coerceIn(8000, 48000)

                val pcm16 = ShortArray(samples.size) { i ->
                    (samples[i] * volumeGain).coerceIn(-1f, 1f).let { s ->
                        (s * Short.MAX_VALUE).toInt().toShort()
                    }
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    playbackRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(playbackRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm16.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(pcm16, 0, pcm16.size)
                track.play()

                val durationMs = ((pcm16.size.toDouble() / playbackRate.toDouble()) * 1000.0).toLong() + 120L
                val deadline = System.currentTimeMillis() + durationMs
                while (System.currentTimeMillis() < deadline && activeTrack === track) {
                    Thread.sleep(40)
                }
            } catch (err: Exception) {
                _lastError.value = "Offline voice playback error: ${err.message}"
            } finally {
                stopTrackOnly()
                _isSpeaking.value = false
                onComplete()
            }
        }
    }

    fun stop() {
        speakJob?.cancel()
        speakJob = null
        stopTrackOnly()
        _isSpeaking.value = false
    }

    private fun stopTrackOnly() {
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
    }

    @Synchronized
    private fun releaseModel() {
        runCatching { offlineTts?.release() }
        offlineTts = null
        loadedPackId = null
        _loadedPackName.value = null
    }

    fun release() {
        stop()
        releaseModel()
        scope.cancel()
    }
}
