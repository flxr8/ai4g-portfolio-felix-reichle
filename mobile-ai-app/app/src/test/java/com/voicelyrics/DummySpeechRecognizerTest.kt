package com.voicelyrics

import com.voicelyrics.speech.DummySpeechRecognizer
import com.voicelyrics.speech.SpeechEvent
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DummySpeechRecognizerTest {

    @Test fun emitsWordByWordThenFinal() = runBlocking {
        val recognizer = DummySpeechRecognizer(script = listOf("Mache den Hintergrund blau"), wordDelayMillis = 5, flushDelayMillis = 1)
        val events = async { recognizer.transcribe().toList() }
        delay(200)
        recognizer.stop()
        val result = events.await()
        assertEquals(
            listOf("Mache", "Mache den", "Mache den Hintergrund", "Mache den Hintergrund blau"),
            result.filterIsInstance<SpeechEvent.Partial>().map { it.text },
        )
        assertEquals(SpeechEvent.Final("Mache den Hintergrund blau"), result.last())
    }

    @Test fun quickTapStillProducesFullSentence() = runBlocking {
        val recognizer = DummySpeechRecognizer(script = listOf("Mache die Schrift größer"), wordDelayMillis = 10_000, flushDelayMillis = 1)
        val flow = recognizer.transcribe()
        recognizer.stop() // released before collection even started
        assertEquals(SpeechEvent.Final("Mache die Schrift größer"), flow.toList().last())
    }
}
