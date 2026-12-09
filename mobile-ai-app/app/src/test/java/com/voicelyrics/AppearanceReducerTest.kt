package com.voicelyrics

import com.voicelyrics.domain.AppearanceReducer
import com.voicelyrics.model.AppearanceState
import com.voicelyrics.model.ColorTarget
import com.voicelyrics.model.Command
import com.voicelyrics.model.SizeDirection
import com.voicelyrics.model.SizeLimits
import com.voicelyrics.model.SizeTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceReducerTest {

    private val initial = AppearanceState()

    @Test fun appliesAndNormalisesHex() {
        val r = AppearanceReducer.applyAll(initial, listOf(Command.SetColor(ColorTarget.BACKGROUND, "#1e3a8a")))
        assertEquals("#1E3A8A", r.state.backgroundColor)
        assertEquals(listOf("Hintergrund → #1E3A8A"), r.applied)
    }

    @Test fun rejectsInvalidHexButKeepsOtherCommands() {
        val r = AppearanceReducer.applyAll(
            initial,
            listOf(
                Command.SetColor(ColorTarget.BUTTON, "#12345G"),
                Command.ChangeSize(SizeTarget.BUTTON, SizeDirection.LARGER),
            ),
        )
        assertEquals(initial.buttonColor, r.state.buttonColor)
        assertTrue(r.state.buttonSizeDp > initial.buttonSizeDp)
        assertEquals(1, r.rejected.size)
    }

    @Test fun sizeIsClamped() {
        var state = initial
        repeat(20) {
            state = AppearanceReducer.applyAll(state, listOf(Command.ChangeSize(SizeTarget.TEXT, SizeDirection.LARGER))).state
        }
        assertEquals(SizeLimits.TEXT.max, state.textSizeSp)
        val r = AppearanceReducer.applyAll(state, listOf(Command.ChangeSize(SizeTarget.TEXT, SizeDirection.LARGER)))
        assertTrue(r.applied.single().contains("Limit"))
    }

    @Test fun unreadableResultIsRolledBack() {
        // White background with the default white text would make the lyrics invisible.
        val r = AppearanceReducer.applyAll(initial, listOf(Command.SetColor(ColorTarget.BACKGROUND, "#FFFFFF")))
        assertEquals(initial, r.state)
        assertTrue(r.rejected.isNotEmpty())
    }

    @Test fun readableCombinationIsAllowed() {
        val r = AppearanceReducer.applyAll(
            initial,
            listOf(
                Command.SetColor(ColorTarget.BACKGROUND, "#FFFFFF"),
                Command.SetColor(ColorTarget.TEXT, "#121212"),
            ),
        )
        assertEquals("#FFFFFF", r.state.backgroundColor)
        assertEquals("#121212", r.state.textColor)
    }
}
