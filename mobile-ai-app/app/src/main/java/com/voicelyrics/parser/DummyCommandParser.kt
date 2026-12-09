package com.voicelyrics.parser

import com.voicelyrics.domain.ColorMath
import com.voicelyrics.model.ButtonShape
import com.voicelyrics.model.ColorTarget
import com.voicelyrics.model.Command
import com.voicelyrics.model.FontOption
import com.voicelyrics.model.SizeDirection
import com.voicelyrics.model.SizePreset
import com.voicelyrics.model.SizeTarget

internal object GermanText {
    /** Lowercase, umlauts → ae/oe/ue, ß → ss, punctuation removed (except `#`, `-` and clause separators). */
    fun normalize(text: String): String = text.lowercase()
        .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        .replace(Regex("[^a-z0-9#\\-,;. ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * Keyword-matching stand-in for the language model.
 *
 * The sentence is split into clauses at "und", "dann", commas, …. Each clause is searched for a
 * target (Hintergrund / Schrift / Knopf) and for properties (colour, size, font, shape). A clause
 * without its own target uses the previous clause's target, so "Mache den Knopf rot und kleiner"
 * gives two commands for the button.
 *
 * If a colour isn't in [ColorLexicon], the clause names a target and clearly asks for a colour
 * ("wie …", "Farbe …"), the parser makes a deterministic placeholder colour from the description.
 * The LLM will later pick a fitting colour instead.
 */
class DummyCommandParser : CommandParser {

    override suspend fun parse(transcript: String): List<Command> {
        val commands = mutableListOf<Command>()
        var currentTarget: Target? = null
        for (clause in splitClauses(GermanText.normalize(transcript))) {
            val tokens = clause.split(' ', '-').filter { it.isNotBlank() }
            if (tokens.isEmpty()) continue
            val explicitTarget = findTarget(tokens)
            if (explicitTarget != null) currentTarget = explicitTarget
            commands += parseClause(clause, tokens, currentTarget, explicitTarget != null)
        }
        return commands
    }

    private enum class Target { BACKGROUND, TEXT, BUTTON }

    private fun splitClauses(text: String): List<String> =
        text.split(Regex("\\s*(?:[,;.]|\\bund\\b|\\bdann\\b|\\bsowie\\b|\\bausserdem\\b)\\s*"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun findTarget(tokens: List<String>): Target? {
        for (t in tokens) {
            when {
                t.startsWith("hintergrund") -> return Target.BACKGROUND
                t.startsWith("schrift") || t.startsWith("text") || t.startsWith("buchstabe") ||
                    t == "lyrics" -> return Target.TEXT
                t.startsWith("knopf") || t.startsWith("button") || t.startsWith("taste") ||
                    t.startsWith("schalter") -> return Target.BUTTON
            }
        }
        return null
    }

    private fun parseClause(
        clause: String,
        tokens: List<String>,
        target: Target?,
        hasExplicitTarget: Boolean,
    ): List<Command> {
        val out = mutableListOf<Command>()

        findFont(clause, tokens)?.let { out += Command.SetFont(it) }
        findShape(tokens)?.let { out += Command.SetShape(it) } // only the button has a shape

        val sizeTarget = when (target) {
            Target.TEXT -> SizeTarget.TEXT
            Target.BUTTON -> SizeTarget.BUTTON
            else -> null
        }
        if (sizeTarget != null) {
            findSizeDirection(tokens)?.let { out += Command.ChangeSize(sizeTarget, it) }
                ?: findSizePreset(tokens)?.let { out += Command.SetSize(sizeTarget, it) }
        }

        val colorTarget = when (target) {
            Target.BACKGROUND -> ColorTarget.BACKGROUND
            Target.TEXT -> ColorTarget.TEXT
            Target.BUTTON -> ColorTarget.BUTTON
            null -> null
        }
        if (colorTarget != null) {
            val hex = ColorLexicon.find(tokens)
                ?: if (out.isEmpty() && hasExplicitTarget) fallbackColor(tokens) else null
            if (hex != null) out += Command.SetColor(colorTarget, hex)
        }
        return out
    }

    private fun findFont(clause: String, tokens: List<String>): FontOption? = when {
        listOf("sans serif", "sans-serif", "sansserif", "serifenlos", "ohne serifen", "grotesk")
            .any { it in clause } -> FontOption.SANS_SERIF
        tokens.any { it.startsWith("serif") } -> FontOption.SERIF
        tokens.any { it.startsWith("mono") || it.startsWith("schreibmaschine") } -> FontOption.MONOSPACE
        tokens.any {
            it.startsWith("kursiv") || it.startsWith("handschrift") || it.startsWith("schreibschrift") ||
                it == "cursive" || it.startsWith("verschnoerkelt")
        } -> FontOption.CURSIVE
        else -> null
    }

    private fun findShape(tokens: List<String>): ButtonShape? = when {
        tokens.any { it.startsWith("dreieck") } -> ButtonShape.TRIANGLE
        tokens.any { it.startsWith("abgerundet") || it.startsWith("rundlich") } -> ButtonShape.ROUNDED_SQUARE
        tokens.any { it.startsWith("rund") || it.startsWith("kreis") } -> ButtonShape.CIRCLE
        tokens.any { it.startsWith("eckig") || it.startsWith("viereck") || it.startsWith("quadrat") } ->
            ButtonShape.SQUARE
        else -> null
    }

    private fun findSizeDirection(tokens: List<String>): SizeDirection? = when {
        tokens.any { it.startsWith("groesser") || it.startsWith("vergroesser") || it.startsWith("grosser") } ->
            SizeDirection.LARGER
        tokens.any { it.startsWith("kleiner") || it.startsWith("verkleiner") } -> SizeDirection.SMALLER
        else -> null
    }

    private fun findSizePreset(tokens: List<String>): SizePreset? = when {
        tokens.any { it in SMALL_WORDS } -> SizePreset.SMALL
        tokens.any { it in MEDIUM_WORDS } -> SizePreset.MEDIUM
        tokens.any { it in LARGE_WORDS } -> SizePreset.LARGE
        else -> null
    }

    /** Placeholder colour for descriptions the lexicon doesn't know, but only if a colour is clearly meant. */
    private fun fallbackColor(tokens: List<String>): String? {
        if (tokens.none { it in COLOR_CUES || it.startsWith("farb") || it.startsWith("faerb") }) return null
        val description = tokens.filterNot { it in STOPWORDS || it in COLOR_CUES || isTargetWord(it) }
        if (description.isEmpty()) return null
        return ColorMath.fromDescription(description.joinToString(" "))
    }

    private fun isTargetWord(token: String) = findTarget(listOf(token)) != null

    private companion object {
        val SMALL_WORDS = setOf("klein", "kleine", "kleinen", "kleines", "winzig", "winzige")
        val MEDIUM_WORDS = setOf("mittel", "mittelgross", "mittlere", "mittleren", "normal", "normale", "normalen")
        val LARGE_WORDS = setOf("gross", "grosse", "grossen", "grosses", "riesig", "riesige")
        val COLOR_CUES = setOf("wie", "farbe", "farben", "farbton", "ton", "toenung", "farbig")
        val STOPWORDS = setOf(
            "mache", "mach", "macht", "aendere", "aender", "setze", "setz", "stelle", "stell", "faerbe", "faerb",
            "den", "die", "das", "der", "dem", "des", "ein", "eine", "einen", "einem", "einer", "eines",
            "zu", "auf", "in", "im", "bei", "von", "vom", "mit", "nach", "bitte", "mal", "jetzt", "doch",
            "so", "etwas", "noch", "bisschen", "ganz", "sehr", "es", "ihn", "sie",
        )
    }
}
