package com.voicelyrics.domain

import com.voicelyrics.model.AppearanceState
import com.voicelyrics.model.ColorTarget
import com.voicelyrics.model.Command
import com.voicelyrics.model.SizeLimits
import com.voicelyrics.model.SizeTarget

/** Result of applying all commands from one sentence. */
data class ApplyResult(
    val state: AppearanceState,
    /** Short German descriptions of applied changes, e.g. "Hintergrund → #1E3A8A". */
    val applied: List<String>,
    /** Reasons why commands were skipped. */
    val rejected: List<String>,
)

/** Pure functions that turn commands into a new [AppearanceState]. */
object AppearanceReducer {

    /**
     * Validates and applies [commands] in order. Invalid commands are skipped (the others still
     * apply). If the final state breaks a whole-state rule (unreadable text), the entire
     * sentence is rolled back, so "Hintergrund weiß und Schrift schwarz" works but
     * "Hintergrund weiß" alone on white text doesn't.
     */
    fun applyAll(state: AppearanceState, commands: List<Command>): ApplyResult {
        var next = state
        val applied = mutableListOf<String>()
        val rejected = mutableListOf<String>()
        for (command in commands) {
            when (val v = CommandValidator.validate(command)) {
                is Validation.Invalid -> rejected += v.reason
                Validation.Valid -> {
                    val before = next
                    next = apply(next, command)
                    applied += describe(command, before, next)
                }
            }
        }
        val whole = CommandValidator.validateResult(next)
        if (whole is Validation.Invalid && next != state) {
            return ApplyResult(state, applied = emptyList(), rejected = rejected + whole.reason)
        }
        return ApplyResult(next, applied, rejected)
    }

    /** Applies one command that has already been validated. */
    fun apply(state: AppearanceState, command: Command): AppearanceState = when (command) {
        is Command.SetColor -> {
            val hex = ColorMath.normalize(command.hex)
            when (command.target) {
                ColorTarget.BACKGROUND -> state.copy(backgroundColor = hex)
                ColorTarget.TEXT -> state.copy(textColor = hex)
                ColorTarget.BUTTON -> state.copy(buttonColor = hex)
            }
        }
        is Command.ChangeSize -> {
            val limits = SizeLimits.of(command.target)
            when (command.target) {
                SizeTarget.TEXT -> state.copy(textSizeSp = limits.step(state.textSizeSp, command.direction))
                SizeTarget.BUTTON -> state.copy(buttonSizeDp = limits.step(state.buttonSizeDp, command.direction))
            }
        }
        is Command.SetSize -> {
            val value = SizeLimits.of(command.target).preset(command.size)
            when (command.target) {
                SizeTarget.TEXT -> state.copy(textSizeSp = value)
                SizeTarget.BUTTON -> state.copy(buttonSizeDp = value)
            }
        }
        is Command.SetFont -> state.copy(font = command.font)
        is Command.SetShape -> state.copy(buttonShape = command.shape)
    }

    private fun describe(command: Command, before: AppearanceState, after: AppearanceState): String =
        when (command) {
            is Command.SetColor -> "${command.target.label} → ${ColorMath.normalize(command.hex)}"
            is Command.ChangeSize -> {
                val unchanged = when (command.target) {
                    SizeTarget.TEXT -> before.textSizeSp == after.textSizeSp
                    SizeTarget.BUTTON -> before.buttonSizeDp == after.buttonSizeDp
                }
                val limit = if (unchanged) " (Limit erreicht)" else ""
                "${command.target.label} → ${command.direction.label}$limit"
            }
            is Command.SetSize -> "${command.target.label} → ${command.size.label}"
            is Command.SetFont -> "Schriftart → ${command.font.label}"
            is Command.SetShape -> "Knopf → ${command.shape.label}"
        }
}
