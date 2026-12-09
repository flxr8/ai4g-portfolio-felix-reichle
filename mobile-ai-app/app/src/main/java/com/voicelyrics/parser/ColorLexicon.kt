package com.voicelyrics.parser

import com.voicelyrics.domain.ColorMath

/**
 * Small German colour lookup for the dummy parser. The language model will replace it later.
 *
 * Words are matched after [GermanText.normalize] (lowercase, umlauts → ae/oe/ue, ß → ss), with
 * common inflection endings ("rote", "roten", "rotes", …), with brightness prefixes
 * ("hellblau", "dunkelgrün", or "helles Blau") and with arbitrary compounds that end in a base
 * colour ("königsblau", "signalrot").
 */
object ColorLexicon {

    /** Base colours. Some are Spotify-flavoured (e.g. its green and black). */
    private val BASE = mapOf(
        "schwarz" to "#121212",
        "weiss" to "#FFFFFF",
        "grau" to "#808080",
        "silber" to "#C0C0C0",
        "rot" to "#E22134",
        "gruen" to "#1DB954",
        "blau" to "#2D46B9",
        "gelb" to "#F5D60A",
        "orange" to "#FF8C1A",
        "lila" to "#8E44AD",
        "violett" to "#7F3FBF",
        "rosa" to "#F7A1C4",
        "pink" to "#E91E8C",
        "braun" to "#8B5A2B",
        "beige" to "#E8D8B8",
        "tuerkis" to "#1ABC9C",
        "gold" to "#D4AF37",
        "magenta" to "#D6249F",
        "cyan" to "#00BCD4",
        "mint" to "#98E3C9",
        "oliv" to "#708238",
        "petrol" to "#136F7A",
        "bordeaux" to "#6D1A36",
    )

    /** Things with a typical colour ("wie der Himmel", "Farbe von Lavendel"). */
    private val THINGS = mapOf(
        "sonnenuntergang" to "#FF7E5F",
        "sonnenaufgang" to "#FFB56B",
        "himmel" to "#87CEEB",
        "lavendel" to "#B57EDC",
        "meer" to "#1E6091",
        "ozean" to "#1E6091",
        "wald" to "#2E6B30",
        "nacht" to "#0B1D3A",
        "sonne" to "#FFC83D",
        "gras" to "#5DBB63",
        "schnee" to "#FAFAFA",
        "kirsche" to "#9B1B30",
        "zitrone" to "#FFF44F",
        "erdbeere" to "#FC5A8D",
        "schokolade" to "#5C3317",
        "kaffee" to "#6F4E37",
        "feuer" to "#E25822",
        "flamingo" to "#FC8EAC",
        "marineblau" to "#1B2A49",
    )

    private val ALL = BASE + THINGS
    private val ENDINGS = listOf("", "e", "en", "er", "es", "em", "n", "s")

    private val LIGHTER = listOf("hell", "pastell")
    private val DARKER = listOf("dunkel", "tief")
    private val VIVID = listOf("knall", "neon", "signal", "leucht", "kraeftig")

    data class Match(val hex: String, val strength: Int)

    /**
     * Finds the most specific colour in [tokens] (normalised words). Longer matches win, so
     * "himmel bei sonnenuntergang" picks the sunset colour, not the sky.
     */
    fun find(tokens: List<String>): String? {
        var best: Match? = null
        tokens.forEachIndexed { i, token ->
            val match = matchToken(token, tokens.getOrNull(i - 1)) ?: return@forEachIndexed
            if (best == null || match.strength > best!!.strength) best = match
        }
        return best?.hex
    }

    private fun matchToken(token: String, previous: String?): Match? {
        if (token.startsWith("#")) return Match(token, Int.MAX_VALUE) // spoken/typed hex; validated later
        lookup(token)?.let { (key, hex) -> return Match(applyModifier(hex, previous), key.length) }

        // Compounds: "hellblau", "dunkelgruen", "koenigsblau", "signalrot" …
        for ((key, hex) in BASE) {
            for (ending in ENDINGS) {
                val suffix = key + ending
                // Prefix must have at least 3 letters, so "Brot" is not read as "rot".
                if (token.length >= suffix.length + 3 && token.endsWith(suffix)) {
                    val prefix = token.removeSuffix(suffix)
                    return Match(applyModifier(hex, prefix, compound = true), key.length)
                }
            }
        }
        return null
    }

    private fun lookup(token: String): Pair<String, String>? {
        for ((key, hex) in ALL) {
            if (ENDINGS.any { token == key + it }) return key to hex
        }
        return null
    }

    /** Applies "hell"/"dunkel"/"knall"… from a separate word before the colour or from a compound prefix. */
    private fun applyModifier(hex: String, modifier: String?, compound: Boolean = false): String {
        if (modifier == null) return hex
        return when {
            LIGHTER.any { modifier.startsWith(it) } -> ColorMath.adjust(hex, lightness = +0.2f, saturation = -0.05f)
            DARKER.any { modifier.startsWith(it) } -> ColorMath.adjust(hex, lightness = -0.2f)
            VIVID.any { modifier.startsWith(it) } -> ColorMath.adjust(hex, saturation = +0.25f)
            // Unknown compound prefix ("koenigs"blau): small deterministic shift so it differs from the base.
            compound -> ColorMath.adjust(hex, hue = (modifier.hashCode() % 15).toFloat(), lightness = -0.05f)
            else -> hex
        }
    }
}
