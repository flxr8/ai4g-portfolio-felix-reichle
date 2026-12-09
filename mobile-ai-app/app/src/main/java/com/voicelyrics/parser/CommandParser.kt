package com.voicelyrics.parser

import com.voicelyrics.model.Command

/**
 * Turns a finished transcript into commands. An empty list means "not understood".
 *
 * It is a `suspend` function because the real implementation will run an on-device language
 * model that returns JSON, decoded with [com.voicelyrics.model.CommandJson].
 */
interface CommandParser {
    suspend fun parse(transcript: String): List<Command>
}
