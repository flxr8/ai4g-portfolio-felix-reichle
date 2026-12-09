package com.voicelyrics.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One change to the [AppearanceState]. A spoken sentence becomes a list of these.
 *
 * Commands are designed to be emitted as JSON by a language model later, using `type` as
 * the discriminator, e.g.
 *
 * ```json
 * [
 *   {"type": "set_color",   "target": "button", "hex": "#E22134"},
 *   {"type": "change_size", "target": "button", "direction": "smaller"},
 *   {"type": "set_size",    "target": "text",   "size": "large"},
 *   {"type": "set_font",    "font": "serif"},
 *   {"type": "set_shape",   "shape": "triangle"}
 * ]
 * ```
 *
 * See [CommandJson] for encoding and decoding.
 */
@Serializable
sealed class Command {

    /** Sets a colour. [hex] is always `#RRGGBB`; it is checked before the command is applied. */
    @Serializable
    @SerialName("set_color")
    data class SetColor(val target: ColorTarget, val hex: String) : Command()

    /** Relative size change ("größer" / "kleiner"), limited by [SizeLimits]. */
    @Serializable
    @SerialName("change_size")
    data class ChangeSize(val target: SizeTarget, val direction: SizeDirection) : Command()

    /** Absolute size preset ("klein" / "mittel" / "groß"). */
    @Serializable
    @SerialName("set_size")
    data class SetSize(val target: SizeTarget, val size: SizePreset) : Command()

    /** Changes the lyrics font. */
    @Serializable
    @SerialName("set_font")
    data class SetFont(val font: FontOption) : Command()

    /** Changes the push-to-talk button shape. */
    @Serializable
    @SerialName("set_shape")
    data class SetShape(val shape: ButtonShape) : Command()
}

@Serializable
enum class ColorTarget(val label: String) {
    @SerialName("background") BACKGROUND("Hintergrund"),
    @SerialName("text") TEXT("Schrift"),
    @SerialName("button") BUTTON("Knopf"),
}

@Serializable
enum class SizeTarget(val label: String) {
    @SerialName("text") TEXT("Schrift"),
    @SerialName("button") BUTTON("Knopf"),
}

@Serializable
enum class SizeDirection(val label: String) {
    @SerialName("larger") LARGER("größer"),
    @SerialName("smaller") SMALLER("kleiner"),
}

@Serializable
enum class SizePreset(val label: String) {
    @SerialName("small") SMALL("klein"),
    @SerialName("medium") MEDIUM("mittel"),
    @SerialName("large") LARGE("groß"),
}
