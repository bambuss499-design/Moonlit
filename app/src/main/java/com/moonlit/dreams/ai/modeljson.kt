package com.moonlit.dreams.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal val moonlitJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

/**
 * Parses a provider model catalogue.
 *
 * Handles the documented OpenAI-style shape `{ "data": [ { "id": …, "name"/"display_name": … } ] }`
 * and tolerates a bare array or an Anthropic-style `{ "data": [...] }` with `display_name`.
 * Entries without a usable string `id` are skipped, never invented.
 */
internal fun parseModelCatalogue(provider: AiProvider, body: String): List<AiModel> {
    val root = runCatching { moonlitJson.parseToJsonElement(body) }.getOrNull() ?: return emptyList()
    val array: JsonArray = when (root) {
        is JsonArray -> root
        is JsonObject -> root["data"]?.let { runCatching { it.jsonArray }.getOrNull() }
            ?: root["models"]?.let { runCatching { it.jsonArray }.getOrNull() }
            ?: return emptyList()
        else -> return emptyList()
    }
    val models = array.mapNotNull { element ->
        val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
        val id = obj.string("id") ?: obj.string("model") ?: return@mapNotNull null
        if (id.isBlank()) return@mapNotNull null
        val name = obj.string("display_name")
            ?: obj.string("name")
            ?: obj.string("title")
            ?: id
        val context = obj["context_length"]?.jsonPrimitive?.intOrNull
            ?: obj["context_length"]?.jsonPrimitive?.longOrNull?.toInt()
            ?: obj["context_window"]?.jsonPrimitive?.intOrNull
            ?: obj["max_context_length"]?.jsonPrimitive?.intOrNull
        AiModel(
            id = id,
            displayName = if (name.isBlank()) id else name,
            contextLength = context,
            providerId = provider.id,
        )
    }
    // Chat endpoint compatibility filter: endpoints that publish a chat modality marker
    // (xKiro's `modality`) are filtered to chat models; everything else is kept as reported.
    val modalityFiltered = models.filter { model ->
        val element = array.firstOrNull {
            (runCatching { it.jsonObject }.getOrNull()?.string("id")) == model.id
        }
        val modality = runCatching { element?.jsonObject?.string("modality") }.getOrNull()
        modality == null || modality == "chat" || modality == "text"
    }
    return modalityFiltered
        .distinctBy { it.id }
        .sortedBy { it.displayName.lowercase() }
}

internal fun JsonObject.string(key: String): String? {
    val primitive = this[key]?.let { runCatching { it.jsonPrimitive }.getOrNull() } ?: return null
    if (primitive is kotlinx.serialization.json.JsonNull) return null
    return primitive.contentOrNull ?: primitive.booleanOrNull?.toString()
}
