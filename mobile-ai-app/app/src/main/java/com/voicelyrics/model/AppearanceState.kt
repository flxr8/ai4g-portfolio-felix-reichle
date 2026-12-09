package com.voicelyrics.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Everything the user can change by voice. Colours are always `#RRGGBB` strings so that
 * a language model can produce any colour, not just values from a fixed list.
 *
 * The defaults imitate Spotify's lyrics view: a solid saturated background, big bold white text
 * and a round white button.
 */
data class AppearanceState(
    val backgroundColor: String = "#2D46B9",
    val textColor: String = "#FFFFFF",
    val textSizeSp: Float = SizeLimits.TEXT.default,
    val font: FontOption = FontOption.SANS_SERIF,
    val buttonColor: String = "#FFFFFF",
    val buttonSizeDp: Float = SizeLimits.BUTTON.default,
    val buttonShape: ButtonShape = ButtonShape.CIRCLE,
)

@Serializable
enum class FontOption(val label: String) {
    @SerialName("sans_serif") SANS_SERIF("Sans Serif"),
    @SerialName("serif") SERIF("Serif"),
    @SerialName("monospace") MONOSPACE("Monospace"),
    @SerialName("cursive") CURSIVE("Schreibschrift"),
}

@Serializable
enum class ButtonShape(val label: String) {
    @SerialName("circle") CIRCLE("Kreis"),
    @SerialName("square") SQUARE("Quadrat"),
    @SerialName("rounded_square") ROUNDED_SQUARE("abgerundetes Quadrat"),
    @SerialName("triangle") TRIANGLE("Dreieck"),
}

/** Min/max/preset values for each size-controllable element. */
enum class SizeLimits(
    val min: Float,
    val max: Float,
    val small: Float,
    val default: Float,
    val large: Float,
    /** Multiplier for one "größer" step; "kleiner" divides by it. */
    val stepFactor: Float,
) {
    TEXT(min = 18f, max = 60f, small = 22f, default = 30f, large = 44f, stepFactor = 1.2f),
    BUTTON(min = 52f, max = 136f, small = 60f, default = 76f, large = 108f, stepFactor = 1.2f);

    fun preset(preset: SizePreset): Float = when (preset) {
        SizePreset.SMALL -> small
        SizePreset.MEDIUM -> default
        SizePreset.LARGE -> large
    }

    fun step(current: Float, direction: SizeDirection): Float = when (direction) {
        SizeDirection.LARGER -> current * stepFactor
        SizeDirection.SMALLER -> current / stepFactor
    }.coerceIn(min, max)

    companion object {
        fun of(target: SizeTarget): SizeLimits = when (target) {
            SizeTarget.TEXT -> TEXT
            SizeTarget.BUTTON -> BUTTON
        }
    }
}
