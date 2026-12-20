package app.muteaid.aac.speech

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import app.muteaid.aac.MainActivity
import app.muteaid.aac.R
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.NeuralPackKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

data class CapturedUtterance(
    val text: String,
    val audioClipPath: String? = null
)

/**
 * Shared in-process state bus between [ListeningModeService] and ViewModel/UI.
 */
object ListeningModeBus {
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _engineStatus = MutableStateFlow("Off")
    val engineStatus: StateFlow<String> = _engineStatus.asStateFlow()

    private val _lastTranscript = MutableStateFlow("")
    val lastTranscript: StateFlow<String> = _lastTranscript.asStateFlow()

    private val _capturedUtterances = MutableSharedFlow<CapturedUtterance>(extraBufferCapacity = 64)
    val capturedUtterances: SharedFlow<CapturedUtterance> = _capturedUtterances.asSharedFlow()

    internal fun setState(listening: Boolean, status: String) {
        _isListening.value = listening
        _engineStatus.value = status
    }

    internal fun emitCapture(text: String, audioClipPath: String? = null) {
        val cleaned = text.trim()
        if (cleaned.length < 2) return
        _lastTranscript.value = cleaned
        _capturedUtterances.tryEmit(CapturedUtterance(cleaned, audioClipPath))
    }
}

/**
 * Opt-in Foreground Service for Pre-Muteness Phrase Prep ("Listening Mode").
 * Displays a clear persistent notification whenever the microphone is active.
 * Uses 100% on-device Sherpa-ONNX (Whisper/SenseVoice) when installed, or falls back
 * to Android's offline SpeechRecognizer so Listening Mode works immediately out of the box.
 * Raw audio is immediately discarded in memory unless the user explicitly enables Message Banking.
 */
class ListeningModeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var captureJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var sherpaAsr: SherpaAsrEngine? = null
    private var voiceBank: VoiceBankController? = null

    private var saveVoiceClips = false
    private var languageBcp47 = "en-US"
    private var languageCode = "en"
    @Volatile private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        saveVoiceClips = intent?.getBooleanExtra(EXTRA_MESSAGE_BANKING, false) ?: false
        languageCode = intent?.getStringExtra(EXTRA_LANGUAGE_CODE) ?: AppLanguage.ENGLISH.code
        languageBcp47 = intent?.getStringExtra(EXTRA_LANGUAGE_BCP47) ?: AppLanguage.ENGLISH.bcp47
        val preferredAsrPackId = intent?.getStringExtra(EXTRA_ASR_PACK_ID)

        startForegroundWithNotification()
        startListeningPipeline(preferredAsrPackId)
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "MuteAid Listening Mode",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Visible while opt-in on-device Listening Mode is capturing your personal phrases"
        }
        nm.createNotificationChannel(channel)

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ListeningModeService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val subtitle = if (saveVoiceClips) {
            "On-device mic active • Phrase prep + Message Banking"
        } else {
            "On-device mic active • Text only (raw audio discarded immediately)"
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("MuteAid Listening Mode is ON")
            .setContentText(subtitle)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop Listening", stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startListeningPipeline(preferredAsrPackId: String?) {
        running = true
        val modelManager = NeuralModelManager(applicationContext)
        voiceBank = VoiceBankController(applicationContext)

        val asrPack = modelManager.findPack(preferredAsrPackId)?.takeIf { modelManager.isInstalled(it.id) }
            ?: modelManager.allCatalogItems().firstOrNull {
                (it.kind == NeuralPackKind.WHISPER_ASR || it.kind == NeuralPackKind.SENSE_VOICE_ASR) &&
                    modelManager.isInstalled(it.id)
            }

        if (asrPack != null) {
            val engine = SherpaAsrEngine(modelManager)
            sherpaAsr = engine
            ListeningModeBus.setState(true, "Loading ${asrPack.displayName}...")
            captureJob = scope.launch {
                val loaded = engine.ensureLoaded(asrPack, languageCode)
                if (loaded) {
                    ListeningModeBus.setState(true, "Listening locally (${asrPack.displayName})")
                    runSherpaVadLoop(engine)
                } else {
                    mainHandler.post { startAndroidOfflineFallback() }
                }
            }
        } else {
            mainHandler.post { startAndroidOfflineFallback() }
        }
    }

    /**
     * Energy-based Voice Activity Detection (VAD) + local Sherpa-ONNX transcription.
     * Raw audio buffer is cleared immediately after each utterance unless Message Banking is enabled.
     */
    @SuppressLint("MissingPermission")
    private fun runSherpaVadLoop(engine: SherpaAsrEngine) {
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            ListeningModeBus.setState(false, "Microphone unavailable")
            stopSelf()
            return
        }

        val chunk = ShortArray(1600) // 100 ms chunks at 16 kHz
        val utterance = ArrayList<Float>(sampleRate * 8)
        var inSpeech = false
        var silentChunks = 0

        try {
            recorder.startRecording()
            while (running && scope.isActive) {
                val read = recorder.read(chunk, 0, chunk.size)
                if (read <= 0) continue

                var sumSq = 0.0
                for (i in 0 until read) {
                    val f = chunk[i] / 32768.0
                    sumSq += f * f
                }
                val rms = sqrt(sumSq / read)

                if (rms > 0.018) {
                    inSpeech = true
                    silentChunks = 0
                } else if (inSpeech) {
                    silentChunks++
                }

                if (inSpeech) {
                    for (i in 0 until read) {
                        utterance.add(chunk[i] / 32768f)
                    }
                    // Finalize after ~1.1s silence or 9s max utterance length
                    if (silentChunks >= 11 || utterance.size >= sampleRate * 9) {
                        if (utterance.size >= sampleRate / 2) {
                            val samples = utterance.toFloatArray()
                            val text = engine.transcribe(samples, sampleRate)
                            if (text.isNotBlank()) {
                                val savedPath = if (saveVoiceClips) {
                                    voiceBank?.saveFloatPcmAsBankClip(samples, sampleRate)
                                } else {
                                    null
                                }
                                ListeningModeBus.emitCapture(text, savedPath)
                            }
                            // Immediately discard raw audio from RAM
                            samples.fill(0f)
                        }
                        utterance.clear()
                        inSpeech = false
                        silentChunks = 0
                    }
                }
            }
        } finally {
            utterance.clear()
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
    }

    /**
     * Offline Android SpeechRecognizer fallback when no Sherpa ASR pack is downloaded yet.
     */
    private fun startAndroidOfflineFallback() {
        if (!SpeechRecognizer.isRecognitionAvailable(applicationContext)) {
            ListeningModeBus.setState(false, "Download Whisper ASR pack in Voice Packs for offline listening")
            stopSelf()
            return
        }
        ListeningModeBus.setState(true, "Listening locally (Android Offline Speech)")
        val recognizer = SpeechRecognizer.createSpeechRecognizer(applicationContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                if (best.isNotBlank()) {
                    ListeningModeBus.emitCapture(best, null)
                }
                if (running) scheduleAndroidRestart()
            }

            override fun onError(error: Int) {
                if (running) scheduleAndroidRestart(delayMs = 800L)
            }
        })
        triggerAndroidListen()
    }

    private fun triggerAndroidListen() {
        if (!running) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageBcp47)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { speechRecognizer?.startListening(intent) }
    }

    private fun scheduleAndroidRestart(delayMs: Long = 250L) {
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (running) triggerAndroidListen()
        }, delayMs)
    }

    override fun onDestroy() {
        running = false
        captureJob?.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { speechRecognizer?.cancel() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        sherpaAsr?.release()
        sherpaAsr = null
        voiceBank?.release()
        voiceBank = null
        scope.cancel()
        ListeningModeBus.setState(false, "Off")
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "muteaid_listening_mode"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_START = "app.muteaid.aac.action.START_LISTENING"
        const val ACTION_STOP = "app.muteaid.aac.action.STOP_LISTENING"
        const val EXTRA_MESSAGE_BANKING = "extra_message_banking"
        const val EXTRA_LANGUAGE_CODE = "extra_lang_code"
        const val EXTRA_LANGUAGE_BCP47 = "extra_lang_bcp47"
        const val EXTRA_ASR_PACK_ID = "extra_asr_pack_id"

        fun start(
            context: Context,
            language: AppLanguage,
            messageBanking: Boolean,
            asrPackId: String?
        ) {
            val intent = Intent(context, ListeningModeService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LANGUAGE_CODE, language.code)
                putExtra(EXTRA_LANGUAGE_BCP47, language.bcp47)
                putExtra(EXTRA_MESSAGE_BANKING, messageBanking)
                putExtra(EXTRA_ASR_PACK_ID, asrPackId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ListeningModeService::class.java))
        }
    }
}
