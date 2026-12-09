package com.voicelyrics.speech

import kotlinx.coroutines.flow.Flow

/** Events from a running recognition session. */
sealed interface SpeechEvent {
    /** The transcript so far. Each event replaces the previous one; it doesn't add to it. */
    data class Partial(val text: String) : SpeechEvent

    /** The finished transcript of the utterance. Always the last text event of a session. */
    data class Final(val text: String) : SpeechEvent

    /** Input level 0..1 for UI feedback. Optional; engines may never send it. */
    data class AudioLevel(val level: Float) : SpeechEvent
}

/**
 * Push-to-talk speech recogniser.
 *
 * Contract:
 * - [transcribe] starts one session. Collecting the flow starts listening.
 * - [stop] is called when the button is released. The engine then finishes processing the
 *   audio it has, sends exactly one [SpeechEvent.Final] and completes the flow.
 * - Cancelling the collector aborts the session without a final result.
 *
 * A real implementation (e.g. an offline Whisper/Vosk model fed by [AudioSource]) only has to
 * keep this contract. Nothing in the UI or ViewModel changes.
 */
interface SpeechRecognizer {
    fun transcribe(): Flow<SpeechEvent>
    fun stop()
}
