package com.moonlit.dreams.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OpenAI-compatible HTTP client used by every MoonlitAI provider.
 *
 * All four documented providers speak the Chat Completions shape, so one client
 * with a per-provider base URL, auth header style and model catalogue path covers
 * all of them without inventing per-provider protocols.
 */
class AiClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    // ---------------------------------------------------------------- models

    suspend fun fetchModels(provider: AiProvider, apiKey: String?): List<AiModel> =
        withContext(Dispatchers.IO) {
            val path = provider.modelsPath
                ?: throw AiException(
                    "${provider.displayName} does not document a model catalogue endpoint, " +
                        "so MoonlitAI cannot list models for it.",
                )
            val url = provider.apiBaseUrl + path + chatModelQuery(provider)
            val request = Request.Builder()
                .url(url)
                .get()
                .applyHeaders(provider, apiKey, streaming = false)
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw httpError(provider, response.code, body)
                val models = parseModelCatalogue(provider, body)
                if (models.isEmpty()) {
                    throw AiException(
                        "The ${provider.displayName} catalogue returned no chat models. " +
                            "Check the response format or try refreshing.",
                        statusCode = response.code,
                        retryable = true,
                    )
                }
                models
            }
        }

    /** xKiro documents `?modality=chat` as the default, but sending it is explicit and safe. */
    private fun chatModelQuery(provider: AiProvider): String =
        if (provider == AiProvider.XKIRO) "?modality=chat" else ""

    // ------------------------------------------------------------------ chat

    suspend fun chat(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        messages: List<ChatTurn>,
        temperature: Double = 0.8,
    ): ChatResult = withContext(Dispatchers.IO) {
        val body = buildChatBody(modelId, messages, temperature, stream = false, provider = provider)
        val request = Request.Builder()
            .url(provider.apiBaseUrl + provider.chatPath)
            .post(body.toString().toRequestBody(jsonMedia))
            .applyHeaders(provider, apiKey, streaming = false)
            .build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw httpError(provider, response.code, raw)
            val text = extractAssistantText(provider, raw)
                ?: throw AiException(
                    "${provider.displayName} returned a response MoonlitAI could not read.",
                    statusCode = response.code,
                )
            ChatResult(text = text, modelId = modelId)
        }
    }

    /**
     * Streams an assistant reply as incremental text chunks. The flow completes
     * normally at the end of the stream, and throws [AiException] on API errors.
     * Cancelling collection stops the HTTP call.
     */
    fun streamChat(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        messages: List<ChatTurn>,
        temperature: Double = 0.8,
    ): Flow<String> = callbackFlow {
        val body = buildChatBody(modelId, messages, temperature, stream = true, provider = provider)
        val request = Request.Builder()
            .url(provider.apiBaseUrl + provider.chatPath)
            .post(body.toString().toRequestBody(jsonMedia))
            .applyHeaders(provider, apiKey, streaming = true)
            .build()
        val call: Call = http.newCall(request)
        val thread = Thread {
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        val raw = response.body?.string().orEmpty()
                        close(httpError(provider, response.code, raw))
                        return@Thread
                    }
                    val source = response.body?.source()
                    if (source == null) {
                        close(AiException("${provider.displayName} returned an empty stream."))
                        return@Thread
                    }
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        if (line.isBlank()) continue
                        if (!line.startsWith("data:")) {
                            // Some gateways emit a leading JSON error object instead of SSE.
                            if (line.trimStart().startsWith("{") && line.contains("\"error\"")) {
                                val message = runCatching {
                                    moonlitJson.parseToJsonElement(line).jsonObject
                                        .let { obj -> (obj["error"]?.jsonObject?.string("message")) }
                                }.getOrNull()
                                close(
                                    AiException(
                                        message ?: "${provider.displayName} reported a stream error.",
                                    ),
                                )
                                return@Thread
                            }
                            continue
                        }
                        val payload = line.removePrefix("data:").trim()
                        if (payload == "[DONE]") break
                        val delta = parseStreamDelta(provider, payload)
                        if (!delta.isNullOrEmpty()) trySend(delta)
                    }
                    close()
                }
            } catch (io: IOException) {
                close(AiException("Network error: ${io.message ?: "connection failed"}", retryable = true))
            } catch (t: Throwable) {
                close(t)
            }
        }.apply { isDaemon = true; name = "moonlit-stream" }
        thread.start()

        awaitClose {
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private fun parseStreamDelta(provider: AiProvider, payload: String): String? {
        val element = runCatching { moonlitJson.parseToJsonElement(payload) }.getOrNull() ?: return null
        val obj = runCatching { element.jsonObject }.getOrNull() ?: return null
        // Anthropic-shaped streams (xKiro /v1/messages style) are not used here, but
        // tolerate content_block_delta if a gateway switches dialect.
        obj["delta"]?.let { delta ->
            val deltaObj = runCatching { delta.jsonObject }.getOrNull()
            deltaObj?.string("text")?.let { return it }
        }
        val choices = obj["choices"] as? JsonArray ?: return null
        val first = choices.firstOrNull()?.let { runCatching { it.jsonObject }.getOrNull() } ?: return null
        val delta = first["delta"]?.let { runCatching { it.jsonObject }.getOrNull() }
        delta?.string("content")?.let { return it }
        first["message"]?.let { message ->
            runCatching { message.jsonObject }.getOrNull()?.string("content")?.let { return it }
        }
        first["text"]?.jsonPrimitive?.let { return it.contentOrNull }
        return null
    }

    private fun extractAssistantText(provider: AiProvider, raw: String): String? {
        val root = runCatching { moonlitJson.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        // A 200 response can still carry an error object on xKiro when a request times out mid-flight.
        root["error"]?.let { error ->
            val message = runCatching {
                error.jsonObject.string("message")
            }.getOrNull() ?: error.toString()
            throw AiException("${provider.displayName}: $message")
        }
        (root["choices"] as? JsonArray)?.firstOrNull()?.let { choice ->
            val choiceObj = runCatching { choice.jsonObject }.getOrNull()
            choiceObj?.get("message")?.let { message ->
                val messageObj = runCatching { message.jsonObject }.getOrNull()
                messageObj?.string("content")?.let { if (it.isNotBlank()) return it }
            }
            choiceObj?.string("text")?.let { return it }
        }
        root["content"]?.let { content ->
            if (content is JsonArray) {
                content.forEach { part ->
                    runCatching { part.jsonObject }.getOrNull()?.string("text")?.let { return it }
                }
            } else {
                runCatching { content.jsonPrimitive.contentOrNull }.getOrNull()?.let { return it }
            }
        }
        return null
    }

    // --------------------------------------------------------------- helpers

    private fun buildChatBody(
        modelId: String,
        messages: List<ChatTurn>,
        temperature: Double,
        stream: Boolean,
        provider: AiProvider,
    ): JsonObject = buildJsonObject {
        put("model", modelId)
        put(
            "messages",
            buildJsonArray {
                messages.forEach { turn ->
                    add(
                        buildJsonObject {
                            put("role", turn.role)
                            put("content", turn.content)
                        },
                    )
                }
            },
        )
        put("temperature", JsonPrimitive(temperature))
        put("stream", stream)
        // Only providers that document the safety toggle get it; unknown fields are
        // ignored by most gateways but we keep the request minimal and honest.
        if (provider == AiProvider.OPENROUTER) {
            put("usage", buildJsonObject { put("include", true) })
        }
    }

    private fun Request.Builder.applyHeaders(
        provider: AiProvider,
        apiKey: String?,
        streaming: Boolean,
    ): Request.Builder = apply {
        header("Content-Type", "application/json")
        header("Accept", if (streaming) "text/event-stream" else "application/json")
        if (!apiKey.isNullOrBlank()) {
            when (provider.authStyle) {
                AiProvider.AuthStyle.BEARER -> header("Authorization", "Bearer $apiKey")
                AiProvider.AuthStyle.X_API_KEY -> header("x-api-key", apiKey)
            }
        }
        if (provider == AiProvider.OPENROUTER) {
            // Documented app-attribution headers for OpenRouter.
            header("HTTP-Referer", "https://moonlit.dreams")
            header("X-Title", "Moonlit Dreams")
        }
        header("User-Agent", "MoonlitDreams/1.0 (Android)")
    }

    private fun httpError(provider: AiProvider, code: Int, body: String): AiException {
        val parsed = runCatching {
            val obj = moonlitJson.parseToJsonElement(body).jsonObject
            (obj["error"]?.let { e ->
                runCatching { e.jsonObject.string("message") }.getOrNull()
            }) ?: obj.string("message") ?: obj.string("error")
        }.getOrNull()
        val friendly = when (code) {
            401, 403 -> "Authentication failed for ${provider.displayName}. Check your API key."
            404 -> "${provider.displayName} did not recognise that request or model (404)."
            402 -> "${provider.displayName} reports insufficient balance for this key."
            429 -> "${provider.displayName} is rate limiting right now. Try again shortly."
            in 500..599 -> "${provider.displayName} had a server error ($code). Try again shortly."
            else -> "${provider.displayName} returned HTTP $code."
        }
        val detail = parsed?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
        return AiException(
            friendly + detail,
            statusCode = code,
            retryable = code == 429 || code in 500..599,
        )
    }
}
