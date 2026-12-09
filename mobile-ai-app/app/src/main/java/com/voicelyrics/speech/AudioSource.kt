package com.voicelyrics.speech

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/** Raw microphone audio: 16 kHz, mono, 16-bit PCM. This is what offline ASR models expect. */
interface AudioSource {
    /** Records while collected and stops when collection is cancelled. Chunks are about 100 ms long. */
    fun stream(): Flow<ShortArray>

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        const val CHUNK_SAMPLES = SAMPLE_RATE_HZ / 10
    }
}

class MicrophoneAudioSource(private val context: Context) : AudioSource {

    @SuppressLint("MissingPermission") // checked explicitly below
    override fun stream(): Flow<ShortArray> = flow {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("RECORD_AUDIO permission not granted")
        }

        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuffer = AudioRecord.getMinBufferSize(AudioSource.SAMPLE_RATE_HZ, channel, encoding)
        check(minBuffer > 0) { "16 kHz mono PCM is not supported on this device" }

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            AudioSource.SAMPLE_RATE_HZ,
            channel,
            encoding,
            max(minBuffer, AudioSource.CHUNK_SAMPLES * 2 * Short.SIZE_BYTES),
        )
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "AudioRecord could not be initialised" }
            recorder.startRecording()
            val buffer = ShortArray(AudioSource.CHUNK_SAMPLES)
            while (currentCoroutineContext().isActive) {
                val read = recorder.read(buffer, 0, buffer.size)
                when {
                    read > 0 -> emit(buffer.copyOf(read))
                    read < 0 -> error("AudioRecord.read failed with code $read")
                }
            }
        } finally {
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
            recorder.release()
        }
    }.flowOn(Dispatchers.IO)
}

/** Maps a PCM chunk to a 0..1 level: -60 dBFS (silence) to 0 dBFS (full scale). */
fun ShortArray.audioLevel(): Float {
    if (isEmpty()) return 0f
    var sum = 0.0
    for (s in this) sum += s.toDouble() * s
    val rms = sqrt(sum / size) / Short.MAX_VALUE
    if (rms <= 0.0) return 0f
    val db = 20 * log10(rms)
    return ((db + 60) / 60).toFloat().coerceIn(0f, 1f)
}
