package app.muteaid.aac.speech

import app.muteaid.aac.model.NeuralPackCatalogItem
import app.muteaid.aac.model.NeuralPackKind
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig

/**
 * 100% offline Speech-to-Text engine powered by Sherpa-ONNX (Whisper Tiny or SenseVoice).
 * Used by opt-in Listening Mode to transcribe spoken utterances locally with zero cloud upload.
 */
class SherpaAsrEngine(private val modelManager: NeuralModelManager) {

    private var recognizer: OfflineRecognizer? = null
    private var loadedPackId: String? = null

    @Synchronized
    fun ensureLoaded(pack: NeuralPackCatalogItem, languageHint: String = ""): Boolean {
        if (loadedPackId == pack.id && recognizer != null) return true
        release()

        val dir = modelManager.packDir(pack.id)
        if (!dir.exists()) return false

        return runCatching {
            val files = dir.walkTopDown().filter { it.isFile }.toList()
            val tokens = files.firstOrNull { it.name.equals("tokens.txt", ignoreCase = true) }
                ?: error("Missing tokens.txt")
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

            val modelConfig = when (pack.kind) {
                NeuralPackKind.SENSE_VOICE_ASR -> {
                    val modelFile = files.firstOrNull { it.name.endsWith(".onnx", ignoreCase = true) }
                        ?: error("Missing SenseVoice .onnx")
                    OfflineModelConfig(
                        senseVoice = OfflineSenseVoiceModelConfig(
                            model = modelFile.absolutePath,
                            language = languageHint.ifBlank { "auto" },
                            useInverseTextNormalization = true
                        ),
                        tokens = tokens.absolutePath,
                        numThreads = threads,
                        debug = false,
                        provider = "cpu"
                    )
                }
                else -> {
                    val encoder = files.firstOrNull {
                        it.name.contains("encoder", ignoreCase = true) && it.name.endsWith(".onnx", ignoreCase = true)
                    } ?: error("Missing Whisper encoder .onnx")
                    val decoder = files.firstOrNull {
                        it.name.contains("decoder", ignoreCase = true) && it.name.endsWith(".onnx", ignoreCase = true)
                    } ?: error("Missing Whisper decoder .onnx")
                    OfflineModelConfig(
                        whisper = OfflineWhisperModelConfig(
                            encoder = encoder.absolutePath,
                            decoder = decoder.absolutePath,
                            language = languageHint,
                            task = "transcribe"
                        ),
                        tokens = tokens.absolutePath,
                        numThreads = threads,
                        debug = false,
                        provider = "cpu"
                    )
                }
            }

            val config = OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = modelConfig
            )
            recognizer = OfflineRecognizer(assetManager = null, config = config)
            loadedPackId = pack.id
            true
        }.getOrElse {
            release()
            false
        }
    }

    @Synchronized
    fun transcribe(samples: FloatArray, sampleRate: Int = 16000): String {
        val rec = recognizer ?: return ""
        if (samples.isEmpty()) return ""
        return runCatching {
            val stream = rec.createStream()
            try {
                stream.acceptWaveform(samples, sampleRate)
                rec.decode(stream)
                rec.getResult(stream).text.trim()
            } finally {
                stream.release()
            }
        }.getOrDefault("")
    }

    @Synchronized
    fun release() {
        runCatching { recognizer?.release() }
        recognizer = null
        loadedPackId = null
    }
}
