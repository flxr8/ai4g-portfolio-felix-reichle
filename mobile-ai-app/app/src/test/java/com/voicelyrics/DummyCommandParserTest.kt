package com.voicelyrics

import com.voicelyrics.model.ButtonShape
import com.voicelyrics.model.ColorTarget
import com.voicelyrics.model.Command
import com.voicelyrics.model.FontOption
import com.voicelyrics.model.SizeDirection
import com.voicelyrics.model.SizePreset
import com.voicelyrics.model.SizeTarget
import com.voicelyrics.parser.DummyCommandParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DummyCommandParserTest {

    private val parser = DummyCommandParser()
    private fun parse(text: String) = runBlocking { parser.parse(text) }

    @Test fun backgroundBlue() =
        assertEquals(listOf(Command.SetColor(ColorTarget.BACKGROUND, "#2D46B9")), parse("Mache den Hintergrund blau"))

    @Test fun textLarger() =
        assertEquals(listOf(Command.ChangeSize(SizeTarget.TEXT, SizeDirection.LARGER)), parse("Mache die Schrift größer"))

    @Test fun buttonTriangle() =
        assertEquals(listOf(Command.SetShape(ButtonShape.TRIANGLE)), parse("Mache den Knopf dreieckig"))

    @Test fun fontSerif() =
        assertEquals(listOf(Command.SetFont(FontOption.SERIF)), parse("Ändere die Schriftart zu Serif"))

    @Test fun fontSansSerifIsNotSerif() =
        assertEquals(listOf(Command.SetFont(FontOption.SANS_SERIF)), parse("Ändere die Schriftart zu Sans Serif"))

    @Test fun twoCommandsShareTarget() = assertEquals(
        listOf(
            Command.SetColor(ColorTarget.BUTTON, "#E22134"),
            Command.ChangeSize(SizeTarget.BUTTON, SizeDirection.SMALLER),
        ),
        parse("Mache den Knopf rot und kleiner"),
    )

    @Test fun twoTargetsInOneSentence() = assertEquals(
        listOf(
            Command.SetColor(ColorTarget.BACKGROUND, "#121212"),
            Command.SetColor(ColorTarget.BUTTON, "#1DB954"),
        ),
        parse("Mache den Hintergrund schwarz und den Knopf grün"),
    )

    @Test fun sunsetBeatsSky() = assertEquals(
        listOf(Command.SetColor(ColorTarget.BACKGROUND, "#FF7E5F")),
        parse("Mach den Hintergrund wie den Himmel bei Sonnenuntergang"),
    )

    @Test fun sizePresets() {
        assertEquals(listOf(Command.SetSize(SizeTarget.TEXT, SizePreset.SMALL)), parse("Mache die Schrift klein"))
        assertEquals(listOf(Command.SetSize(SizeTarget.BUTTON, SizePreset.LARGE)), parse("Mache den Knopf groß"))
    }

    @Test fun darkAndLightModifiersChangeTheColour() {
        val blue = (parse("Mache die Schrift blau").single() as Command.SetColor).hex
        val dark = (parse("Mache die Schrift dunkelblau").single() as Command.SetColor).hex
        val light = (parse("Mache die Schrift helles Blau").single() as Command.SetColor).hex
        assertNotEquals(blue, dark)
        assertNotEquals(blue, light)
    }

    @Test fun inflectedColour() =
        assertEquals(listOf(Command.SetColor(ColorTarget.BUTTON, "#FF8C1A")), parse("Mache den Knopf ein warmes Orange"))

    @Test fun unknownColourDescriptionGetsStablePlaceholder() {
        val a = parse("Mache den Hintergrund wie ein Neonschild")
        val b = parse("Mache den Hintergrund wie ein Neonschild")
        assertEquals(a, b)
        val cmd = a.single() as Command.SetColor
        assertEquals(ColorTarget.BACKGROUND, cmd.target)
        assertTrue(cmd.hex.matches(Regex("#[0-9A-F]{6}")))
    }

    @Test fun nonsenseIsNotUnderstood() {
        assertTrue(parse("Spiel mir das Lied vom Tod").isEmpty())
        assertTrue(parse("Mache die Schrift fett").isEmpty())
        assertTrue(parse("").isEmpty())
    }

    @Test fun breadIsNotRed() = assertTrue(parse("Mache den Knopf wie Brot").none { it is Command.SetColor && it.hex == "#E22134" })
}
