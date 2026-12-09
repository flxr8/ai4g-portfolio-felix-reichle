package com.voicelyrics.speech

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pretends to recognise speech: each press "hears" the next sentence from [script], word by word.
 *
 * If an [AudioSource] is given, the microphone really records at 16 kHz while the button is held.
 * The audio is only used for the level meter, which shows the capture pipeline works before a
 * real model exists. If recording fails (no permission, emulator without a mic), the dummy keeps
 * going without audio.
 *
 * If the button is released before the sentence is finished, the remaining words are sent
 * quickly, the way a real recogniser finishes decoding audio it has already buffered. This way
 * a short tap still produces a complete command for testing.
 */
class DummySpeechRecognizer(
    private val audioSource: AudioSource? = null,
    private val script: List<String> = DEFAULT_SCRIPT,
    private val wordDelayMillis: Long = 380,
    private val flushDelayMillis: Long = 60,
) : SpeechRecognizer {

    private var nextIndex = 0
    @Volatile private var stopSignal: CompletableDeferred<Unit>? = null

    override fun transcribe(): Flow<SpeechEvent> {
        // Created here, not when collection starts, so that a very quick tap
        // (stop() before the collector runs) is never lost.
        val stopped = CompletableDeferred<Unit>().also { stopSignal = it }
        val sentence = script[nextIndex % script.size]
        nextIndex++
        val words = sentence.split(' ').filter { it.isNotBlank() }

        return channelFlow {
            val audioJob = audioSource?.let { source ->
                launch {
                    source.stream()
                        .catch { /* no mic available: the dummy works without audio */ }
                        .collect { chunk -> send(SpeechEvent.AudioLevel(chunk.audioLevel())) }
                }
            }

            var spoken = 0
            while (spoken < words.size) {
                withTimeoutOrNull(wordDelayMillis) { stopped.await() }
                if (stopped.isCompleted) break
                spoken++
                send(SpeechEvent.Partial(words.take(spoken).joinToString(" ")))
            }

            // Keep "listening" while the button is held, like a real push-to-talk engine.
            stopped.await()
            audioJob?.cancel()

            while (spoken < words.size) {
                delay(flushDelayMillis)
                spoken++
                send(SpeechEvent.Partial(words.take(spoken).joinToString(" ")))
            }
            send(SpeechEvent.Final(words.joinToString(" ")))
        }
    }

    override fun stop() {
        stopSignal?.complete(Unit)
    }

    companion object {
        val DEFAULT_SCRIPT = listOf(
            "Mache den Hintergrund blau",
            "Mache die Schrift größer",
            "Mache den Knopf dreieckig",
            "Ändere die Schriftart zu Serif",
            "Mache den Knopf rot und kleiner",
            "Mach den Hintergrund wie den Himmel bei Sonnenuntergang",
            "Mache die Schrift dunkelblau und den Knopf abgerundet",
            "Spiel mir das Lied vom Tod",
            "Mache den Hintergrund in der Farbe von Lavendel",
            "Mache die Schrift weiß und klein",
            "Mache den Knopf rund und groß",
            "Ändere die Schriftart zu Monospace",
            "Mache den Hintergrund schwarz und den Knopf grün",
            "Ändere die Schriftart zu sans serif und die Schrift mittel",
        )
    }
}
