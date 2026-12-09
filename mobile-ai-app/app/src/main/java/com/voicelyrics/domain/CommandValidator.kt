package com.voicelyrics.domain

import com.voicelyrics.model.AppearanceState
import com.voicelyrics.model.Command

sealed interface Validation {
    data object Valid : Validation
    data class Invalid(val reason: String) : Validation
}

/**
 * Checks commands before they reach the state. Most fields are enums, so the type system and
 * JSON decoding already reject bad values. What's left is free-form data (hex codes) and rules
 * that depend on the whole resulting state (readability).
 */
object CommandValidator {

    /** Below this WCAG contrast ratio the lyrics would be practically invisible. */
    const val MIN_TEXT_CONTRAST = 1.5

    fun validate(command: Command): Validation = when (command) {
        is Command.SetColor ->
            if (ColorMath.isValidHex(command.hex)) {
                Validation.Valid
            } else {
                Validation.Invalid("Ungültiger Farbcode „${command.hex}“")
            }
        is Command.ChangeSize,
        is Command.SetSize,
        is Command.SetFont,
        is Command.SetShape -> Validation.Valid
    }

    /** Rules about the state as a whole, checked after all of a sentence's commands are applied. */
    fun validateResult(state: AppearanceState): Validation =
        if (ColorMath.contrastRatio(state.textColor, state.backgroundColor) < MIN_TEXT_CONTRAST) {
            Validation.Invalid("Die Schrift wäre auf diesem Hintergrund unlesbar")
        } else {
            Validation.Valid
        }
}
