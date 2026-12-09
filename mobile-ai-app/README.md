# Voice Lyrics – voice-controlled Android demo

An Android app in the style of Spotify's lyrics view that you control by speaking German.
What you say appears as large "lyrics". Spoken commands change the colours, sizes, font and
button shape.

**Current state:** setup with **dummy engines**. Speech recognition and command parsing are
simulated, so the UI and app logic can be tested end-to-end. Offline ASR and a small on-device LLM
will replace the dummies later without changes to the UI or ViewModel.

## Stack

| | Version |
|---|---|
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| Gradle | 9.6.0 (wrapper) |
| Kotlin | 2.5.0 |
| Compose BOM | 2026.12.00 |
| activity-compose / lifecycle | 1.13.0 / 2.11.1 |
| kotlinx-serialization-json | 1.13.0 |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / 26 |

JDK 17 is required.

## Build & run

```bash
./gradlew testDebugUnitTest   # JVM unit tests
./gradlew installDebug        # install on a device or emulator
```

Or open the `mobile-ai-app` folder in Android Studio.

**Usage:** hold the button and release it. On each press the dummy recogniser "hears" the next
sentence from a fixed list (see `DummySpeechRecognizer.DEFAULT_SCRIPT`), one word at a time. If
you release early, it finishes the rest of the sentence quickly. The microphone still records at
16 kHz and drives the pulsing halo around the button.

## Architecture

```
PushToTalkButton ──press/release──▶ MainViewModel ──▶ SpeechRecognizer  (Flow<SpeechEvent>)
                                         │                 └─ uses AudioSource (16 kHz PCM)
                                         │ final transcript
                                         ▼
                                    CommandParser ──▶ List<Command>
                                         │
                                         ▼
                         AppearanceReducer (+ CommandValidator) ──▶ AppearanceState
                                         │
                       StateFlow<LyricsUiState> ──▶ LyricsScreen (Compose)
```

| Package | Contents |
|---|---|
| `model` | `AppearanceState`, `Command` (sealed, `@Serializable`), `CommandJson` |
| `domain` | `CommandValidator`, `AppearanceReducer` (pure functions), `ColorMath` |
| `speech` | `SpeechRecognizer` interface, `DummySpeechRecognizer`, `AudioSource` / `MicrophoneAudioSource` |
| `parser` | `CommandParser` interface, `DummyCommandParser`, `ColorLexicon` |
| `ui` | `MainViewModel`, `LyricsScreen`, `PushToTalkButton`, `MorphShape` |

### Command JSON (the format the LLM will output)

```json
[
  {"type": "set_color",   "target": "button", "hex": "#E22134"},
  {"type": "change_size", "target": "button", "direction": "smaller"},
  {"type": "set_size",    "target": "text",   "size": "large"},
  {"type": "set_font",    "font": "serif"},
  {"type": "set_shape",   "shape": "triangle"}
]
```

Values: `target` = `background|text|button` (sizes: `text|button` only), `font` =
`sans_serif|serif|monospace|cursive`, `shape` = `circle|square|rounded_square|triangle`.
`CommandJson.decode` also accepts `{"commands": [...]}`, single objects, and JSON wrapped in prose
or code fences. Unknown fields are ignored. Unknown types or values fail, and the app then shows
"nicht verstanden".

### Validation

- Each command is checked separately (e.g. hex must match `#RRGGBB`). Invalid commands are
  skipped and the rest of the sentence still applies.
- The whole result is checked as well: if the text becomes unreadable (contrast < 1.5 against the
  background), the whole sentence is rolled back. So "Hintergrund weiß und Schrift schwarz" works,
  but "Hintergrund weiß" alone on white text is rejected with a hint.
- Sizes are limited to min/max values (`SizeLimits`).

### Dummy parser

Keyword matching per clause. Sentences are split at "und", "dann" and commas. A clause without its
own target inherits the previous one ("Knopf rot **und** kleiner"). Colours come from a small
lexicon with inflections, *hell-/dunkel-* modifiers, compounds ("königsblau") and a few objects
("Lavendel", "Sonnenuntergang"). For an unknown description with a clear colour cue ("wie …",
"Farbe …"), the parser makes a deterministic placeholder colour.

## Plugging in real engines

1. **ASR:** implement `SpeechRecognizer` (e.g. Vosk or whisper.cpp). Consume
   `MicrophoneAudioSource.stream()` (16 kHz mono PCM16, 100 ms chunks), emit `Partial` while
   listening, and after `stop()` emit exactly one `Final`.
2. **LLM:** implement `CommandParser`. Prompt the model with the JSON format above and decode its
   answer with `CommandJson.decode(...)`. Return an empty list on failure.
3. Swap them in `MainViewModel.Factory`.
