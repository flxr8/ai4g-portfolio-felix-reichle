package com.voicelyrics.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Hex colour helpers in plain Kotlin (no Android types), so they can be unit-tested on the JVM. */
object ColorMath {

    private val HEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun isValidHex(hex: String): Boolean = HEX.matches(hex)

    /** Uppercase `#RRGGBB`. The input must be valid. */
    fun normalize(hex: String): String = hex.uppercase()

    fun toRgb(hex: String): Triple<Int, Int, Int> {
        require(isValidHex(hex)) { "Invalid hex colour: $hex" }
        val v = hex.substring(1).toInt(16)
        return Triple((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
    }

    fun fromRgb(r: Int, g: Int, b: Int): String =
        "#%02X%02X%02X".format(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    /** Returns hue (0..360), saturation (0..1), lightness (0..1). */
    fun toHsl(hex: String): FloatArray {
        val (r8, g8, b8) = toRgb(hex)
        val r = r8 / 255f
        val g = g8 / 255f
        val b = b8 / 255f
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) / 2f
        val d = mx - mn
        if (d == 0f) return floatArrayOf(0f, 0f, l)
        val s = d / (1f - abs(2f * l - 1f))
        val h = when (mx) {
            r -> 60f * (((g - b) / d) % 6f)
            g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }
        return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l)
    }

    fun fromHsl(h: Float, s: Float, l: Float): String {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val lig = l.coerceIn(0f, 1f)
        val c = (1f - abs(2f * lig - 1f)) * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = lig - c / 2f
        val (r, g, b) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return fromRgb(((r + m) * 255f).roundToInt(), ((g + m) * 255f).roundToInt(), ((b + m) * 255f).roundToInt())
    }

    fun adjust(hex: String, lightness: Float = 0f, saturation: Float = 0f, hue: Float = 0f): String {
        val (h, s, l) = toHsl(hex).let { Triple(it[0], it[1], it[2]) }
        return fromHsl(h + hue, s + saturation, l + lightness)
    }

    /** WCAG relative luminance (0 = black, 1 = white). */
    fun luminance(hex: String): Double {
        val (r, g, b) = toRgb(hex)
        fun channel(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    /** WCAG contrast ratio between 1 (identical) and 21 (black on white). */
    fun contrastRatio(a: String, b: String): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /**
     * Deterministic placeholder colour for a description the dummy parser doesn't know.
     * The same words always give the same colour, so the demo is reproducible.
     */
    fun fromDescription(description: String): String {
        val hash = description.trim().lowercase().hashCode()
        val hue = (hash and 0x7FFFFFFF) % 360
        val lightness = 0.40f + ((hash ushr 9) and 0xFF) / 255f * 0.25f
        return fromHsl(hue.toFloat(), 0.60f, lightness)
    }
}
