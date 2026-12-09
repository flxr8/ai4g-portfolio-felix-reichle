package com.voicelyrics

import com.voicelyrics.model.ButtonShape
import com.voicelyrics.model.ColorTarget
import com.voicelyrics.model.Command
import com.voicelyrics.model.CommandJson
import com.voicelyrics.model.FontOption
import com.voicelyrics.model.SizeDirection
import com.voicelyrics.model.SizePreset
import com.voicelyrics.model.SizeTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandJsonTest {

    private val all = listOf(
        Command.SetColor(ColorTarget.BACKGROUND, "#1E3A8A"),
        Command.ChangeSize(SizeTarget.BUTTON, SizeDirection.SMALLER),
        Command.SetSize(SizeTarget.TEXT, SizePreset.LARGE),
        Command.SetFont(FontOption.MONOSPACE),
        Command.SetShape(ButtonShape.ROUNDED_SQUARE),
    )

    @Test fun roundTrip() = assertEquals(all, CommandJson.decode(CommandJson.encode(all)).getOrThrow())

    @Test fun wireFormat() = assertEquals(
        """[{"type":"set_color","target":"background","hex":"#1E3A8A"}]""",
        CommandJson.encode(listOf(Command.SetColor(ColorTarget.BACKGROUND, "#1E3A8A"))),
    )

    @Test fun acceptsTypicalLlmOutput() {
        val llm = """
            Sure! Here are the commands:
            ```json
            {"commands": [
              {"type": "set_color", "target": "button", "hex": "#E22134", "confidence": 0.9},
              {"type": "change_size", "target": "button", "direction": "smaller"}
            ]}
            ```
        """.trimIndent()
        assertEquals(
            listOf(
                Command.SetColor(ColorTarget.BUTTON, "#E22134"),
                Command.ChangeSize(SizeTarget.BUTTON, SizeDirection.SMALLER),
            ),
            CommandJson.decode(llm).getOrThrow(),
        )
    }

    @Test fun singleObject() = assertEquals(
        listOf(Command.SetShape(ButtonShape.TRIANGLE)),
        CommandJson.decode("""{"type":"set_shape","shape":"triangle"}""").getOrThrow(),
    )

    @Test fun rejectsUnknownValues() {
        assertTrue(CommandJson.decode("""[{"type":"set_shape","shape":"hexagon"}]""").isFailure)
        assertTrue(CommandJson.decode("""[{"type":"explode"}]""").isFailure)
        assertTrue(CommandJson.decode("no json here").isFailure)
    }
}
