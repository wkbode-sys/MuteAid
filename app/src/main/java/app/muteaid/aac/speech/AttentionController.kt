package app.muteaid.aac.speech

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.muteaid.aac.model.AttentionSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Spoken-inspired Attention Alert controller:
 * Plays a crisp, pleasant synthesized chime and optionally blinks the device flashlight
 * to get someone's attention in a noisy room or across a table.
 */
class AttentionController(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var activeJob: Job? = null

    private val _isAlerting = MutableStateFlow(false)
    val isAlerting: StateFlow<Boolean> = _isAlerting.asStateFlow()

    fun triggerAttention(sound: AttentionSound, blinkFlashlight: Boolean) {
        activeJob?.cancel()
        activeJob = scope.launch {
            _isAlerting.value = true
            try {
                val soundJob = launch { playChime(sound) }
                val flashJob = if (blinkFlashlight) {
                    launch { blinkTorch() }
                } else null

                soundJob.join()
                flashJob?.join()
            } finally {
                setTorchSafely(false)
                _isAlerting.value = false
            }
        }
    }

    private fun playChime(sound: AttentionSound) {
        val sampleRate = 44100
        val notes: List<Pair<Double, Double>> = when (sound) {
            AttentionSound.GENTLE_CHIME -> listOf(
                523.25 to 0.24, // C5
                659.25 to 0.42  // E5
            )
            AttentionSound.DOUBLE_BELL -> listOf(
                783.99 to 0.20, // G5
                0.0 to 0.08,    // pause
                783.99 to 0.36  // G5
            )
            AttentionSound.CLEAR_ALERT -> listOf(
                783.99 to 0.16, // G5
                1046.50 to 0.18, // C6
                1318.51 to 0.34  // E6
            )
        }

        val totalSamples = notes.sumOf { (it.second * sampleRate).toInt() }
        val pcm = ShortArray(totalSamples)
        var offset = 0

        for ((freq, durationSec) in notes) {
            val count = (durationSec * sampleRate).toInt()
            if (freq > 0.0) {
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    // Smooth attack + natural bell decay
                    val attack = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
                    val decay = exp(-5.5 * t)
                    val fundamental = sin(2.0 * PI * freq * t)
                    val overtone = 0.28 * sin(2.0 * PI * (freq * 2.0) * t)
                    val sample = (fundamental + overtone) * attack * decay * 0.72
                    pcm[offset + i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }
            offset += count
        }

        val bufferSize = pcm.size * 2
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferSize)
                .build()
        }.getOrNull() ?: return

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (notes.sumOf { it.second } * 1000).toLong() + 120L
            Thread.sleep(durationMs)
        } catch (_: Exception) {
            // Ignore playback interruptions
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private suspend fun blinkTorch() {
        repeat(3) {
            setTorchSafely(true)
            delay(170)
            setTorchSafely(false)
            delay(150)
        }
    }

    private fun setTorchSafely(enabled: Boolean) {
        runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: return
            cameraManager.setTorchMode(cameraId, enabled)
        }
    }

    fun release() {
        activeJob?.cancel()
        setTorchSafely(false)
    }
}
