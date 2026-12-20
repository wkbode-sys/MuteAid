package app.muteaid.aac.speech

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * On-device Message Banking controller: lets users record short clips of their real voice
 * while they still have it and play those clips back whenever they tap a saved phrase.
 * Stored 100% locally in app-private storage (16 kHz mono 16-bit WAV).
 */
class VoiceBankController(private val context: Context) {

    private val voiceBankDir: File = File(context.filesDir, "voice_bank").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var recordJob: Job? = null
    private var playJob: Job? = null
    private var activeTrack: AudioTrack? = null
    @Volatile private var recordingFlag = false

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlayingClip = MutableStateFlow(false)
    val isPlayingClip: StateFlow<Boolean> = _isPlayingClip.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(onSaved: (String?) -> Unit) {
        stopPlayback()
        if (_isRecording.value) return
        recordingFlag = true
        _isRecording.value = true

        recordJob = scope.launch {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recordingFlag = false
                _isRecording.value = false
                onSaved(null)
                return@launch
            }

            val pcmOut = ByteArrayOutputStream()
            val buf = ByteArray(minBuf)
            val maxBytes = sampleRate * 2 * 12 // Cap single banked phrase clip at 12 seconds

            try {
                recorder.startRecording()
                while (recordingFlag && pcmOut.size() < maxBytes) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        pcmOut.write(buf, 0, read)
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                recordingFlag = false
                _isRecording.value = false
            }

            val pcmBytes = pcmOut.toByteArray()
            if (pcmBytes.size < sampleRate / 2) {
                onSaved(null)
                return@launch
            }

            val outFile = File(voiceBankDir, "bank_${UUID.randomUUID()}.wav")
            writeWav(outFile, pcmBytes, sampleRate)
            onSaved(outFile.absolutePath)
        }
    }

    fun stopRecording() {
        recordingFlag = false
    }

    fun saveFloatPcmAsBankClip(samples: FloatArray, sampleRate: Int = 16000): String {
        val pcm = ByteArray(samples.size * 2)
        val bb = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            bb.putShort((s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort())
        }
        val outFile = File(voiceBankDir, "bank_${UUID.randomUUID()}.wav")
        writeWav(outFile, pcm, sampleRate)
        return outFile.absolutePath
    }

    fun playClip(path: String, onDone: () -> Unit = {}) {
        stopPlayback()
        val file = File(path)
        if (!file.exists() || file.length() <= 44) {
            onDone()
            return
        }

        playJob = scope.launch {
            _isPlayingClip.value = true
            try {
                val allBytes = FileInputStream(file).use { it.readBytes() }
                if (allBytes.size <= 44) return@launch
                val sampleRate = ByteBuffer.wrap(allBytes, 24, 4)
                    .order(ByteOrder.LITTLE_ENDIAN).int.coerceIn(8000, 48000)
                val pcmData = allBytes.copyOfRange(44, allBytes.size)

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcmData.size))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(pcmData, 0, pcmData.size)
                track.play()

                val durationMs = ((pcmData.size / 2.0) / sampleRate * 1000.0).toLong() + 120L
                val deadline = System.currentTimeMillis() + durationMs
                while (System.currentTimeMillis() < deadline && activeTrack === track) {
                    Thread.sleep(40)
                }
            } finally {
                stopTrackOnly()
                _isPlayingClip.value = false
                onDone()
            }
        }
    }

    fun deleteClip(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    fun stopPlayback() {
        playJob?.cancel()
        playJob = null
        stopTrackOnly()
        _isPlayingClip.value = false
    }

    private fun stopTrackOnly() {
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
    }

    private fun writeWav(outFile: File, pcmData: ByteArray, sampleRate: Int) {
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcmData)
        }
    }

    fun release() {
        recordingFlag = false
        stopPlayback()
        scope.cancel()
    }
}
