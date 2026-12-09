package com.voicelyrics.model

import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * JSON encoding of [Command] lists, in the format a language model will output later.
 *
 * Decoding is lenient about how the commands are wrapped: it accepts a bare array, an object
 * `{"commands": [...]}`, or a single command object, and ignores text around the JSON
 * (e.g. Markdown code fences that LLMs like to add). Unknown fields are ignored, but unknown
 * enum values or command types fail, and the caller then shows the "not understood" hint.
 */
object CommandJson {

    val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    private val listSerializer = ListSerializer(Command.serializer())

    fun encode(commands: List<Command>): String = json.encodeToString(listSerializer, commands)

    fun decode(text: String): Result<List<Command>> = runCatching {
        val element = json.parseToJsonElement(extractJson(text))
        val array = when (element) {
            is JsonArray -> element
            is JsonObject -> element["commands"] as? JsonArray ?: JsonArray(listOf(element))
            else -> throw SerializationException("Expected a JSON array or object")
        }
        json.decodeFromJsonElement(listSerializer, array)
    }

    /** Cuts out the outermost `[...]` or `{...}` so that surrounding prose or code fences don't matter. */
    private fun extractJson(text: String): String {
        val start = text.indexOfFirst { it == '[' || it == '{' }
        if (start < 0) throw SerializationException("No JSON found")
        val close = if (text[start] == '[') ']' else '}'
        val end = text.lastIndexOf(close)
        if (end <= start) throw SerializationException("Unterminated JSON")
        return text.substring(start, end + 1)
    }
}
