package com.voicelyrics.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voicelyrics.domain.AppearanceReducer
import com.voicelyrics.model.AppearanceState
import com.voicelyrics.parser.CommandParser
import com.voicelyrics.parser.DummyCommandParser
import com.voicelyrics.speech.DummySpeechRecognizer
import com.voicelyrics.speech.MicrophoneAudioSource
import com.voicelyrics.speech.SpeechEvent
import com.voicelyrics.speech.SpeechRecognizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One line of the transcript. The id stays the same from partial to final, so the list doesn't jump. */
data class LyricLine(val id: Long, val text: String)

sealed interface Feedback {
    data object Idle : Feedback
    data class Applied(val text: String) : Feedback
    data class NotUnderstood(val transcript: String) : Feedback
    data class Rejected(val reason: String) : Feedback
    data class Error(val message: String) : Feedback
}

data class LyricsUiState(
    val appearance: AppearanceState = AppearanceState(),
    val lines: List<LyricLine> = emptyList(),
    /** The utterance being spoken right now, or null when not listening. */
    val currentLine: LyricLine? = null,
    val isListening: Boolean = false,
    val audioLevel: Float = 0f,
    val feedback: Feedback = Feedback.Idle,
)

class MainViewModel(
    private val recognizer: SpeechRecognizer,
    private val parser: CommandParser,
) : ViewModel() {

    private val _state = MutableStateFlow(LyricsUiState())
    val state: StateFlow<LyricsUiState> = _state.asStateFlow()

    private var listenJob: Job? = null
    private var nextLineId = 0L

    /** Button pressed. The caller must already hold the RECORD_AUDIO permission. */
    fun startListening() {
        if (listenJob?.isActive == true) return
        val lineId = nextLineId++
        val session = recognizer.transcribe()
        _state.update { it.copy(isListening = true, currentLine = LyricLine(lineId, "")) }

        listenJob = viewModelScope.launch {
            try {
                session.collect { event ->
                    when (event) {
                        is SpeechEvent.Partial ->
                            _state.update { it.copy(currentLine = LyricLine(lineId, event.text)) }
                        is SpeechEvent.AudioLevel ->
                            _state.update { it.copy(audioLevel = event.level) }
                        is SpeechEvent.Final -> onFinalTranscript(lineId, event.text)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(feedback = Feedback.Error(e.message ?: e::class.simpleName.orEmpty())) }
            } finally {
                _state.update { it.copy(isListening = false, audioLevel = 0f, currentLine = null) }
            }
        }
    }

    /** Button released. */
    fun stopListening() = recognizer.stop()

    private suspend fun onFinalTranscript(lineId: Long, transcript: String) {
        val text = transcript.trim()
        _state.update {
            it.copy(
                lines = if (text.isEmpty()) it.lines else it.lines + LyricLine(lineId, text),
                currentLine = null,
                isListening = false,
                audioLevel = 0f,
            )
        }
        if (text.isEmpty()) return

        val commands = try {
            parser.parse(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList() // a broken parser must never crash the UI
        }
        if (commands.isEmpty()) {
            _state.update { it.copy(feedback = Feedback.NotUnderstood(text)) }
            return
        }

        _state.update { current ->
            val result = AppearanceReducer.applyAll(current.appearance, commands)
            val feedback = when {
                result.applied.isNotEmpty() ->
                    Feedback.Applied((result.applied + result.rejected).joinToString("  ·  "))
                result.rejected.isNotEmpty() -> Feedback.Rejected(result.rejected.joinToString("  ·  "))
                else -> Feedback.NotUnderstood(text)
            }
            current.copy(appearance = result.state, feedback = feedback)
        }
    }

    override fun onCleared() {
        recognizer.stop()
    }

    companion object {
        /** Swap the dummy engines for real ones here. */
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                MainViewModel(
                    recognizer = DummySpeechRecognizer(audioSource = MicrophoneAudioSource(app)),
                    parser = DummyCommandParser(),
                )
            }
        }
    }
}
