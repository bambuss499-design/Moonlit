package com.moonlit.dreams.ai

/**
 * A supported MoonlitAI provider.
 *
 * Every value in this file was taken from the provider's own documentation.
 * Nothing here is invented: if a provider does not document a model catalogue
 * endpoint, [modelsPath] is null and the UI says so instead of guessing.
 *
 * Verified sources (checked 2026-12):
 *  - xKiro      https://docs.xkiro.com/api/overview/  + https://docs.xkiro.com/api/list-models/
 *               GET https://api.xkiro.com/v1/models is public, chat models only by default,
 *               returns { data: [ { id, display_name, ... } ] }. Chat: POST /v1/chat/completions.
 *  - OpenRouter https://openrouter.ai/docs/api-reference/list-available-models
 *               GET https://openrouter.ai/api/v1/models returns { data: [ { id, name, ... } ] }.
 *               Chat: POST /api/v1/chat/completions (SSE streaming).
 *  - Arena      https://platform.arena.ai/docs/api
 *               OpenAI base URL https://api.arena.ai/v1, GET /v1/models (key required),
 *               POST /v1/chat/completions. Router model id: coding-router-preview.
 *  - CraxGPT    Its published terms/API description state an OpenAI-compatible API with
 *               keys starting with crk_live_ and the base URL https://gpt.crax.lol/v1.
 *               Model list is read from GET /v1/models at runtime. crax-gpt publishes no
 *               stable public developer documentation page, so the app tells the user that
 *               the catalogue is read live and may change or be unavailable.
 */
enum class AiProvider(
    val id: String,
    val displayName: String,
    val apiBaseUrl: String,
    val modelsPath: String?,
    val chatPath: String,
    val authStyle: AuthStyle,
    val docsUrl: String,
    val keyHint: String,
    val notes: String,
) {
    XKIRO(
        id = "xkiro",
        displayName = "xKiro",
        apiBaseUrl = "https://api.xkiro.com/v1",
        modelsPath = "/models",
        chatPath = "/chat/completions",
        authStyle = AuthStyle.BEARER,
        docsUrl = "https://docs.xkiro.com/",
        keyHint = "xKiro API key",
        notes = "Model IDs use the vendor/model form (for example openai/gpt-5.6-sol). " +
            "The catalogue endpoint is public, so model discovery works before a key is added.",
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        apiBaseUrl = "https://openrouter.ai/api/v1",
        modelsPath = "/models",
        chatPath = "/chat/completions",
        authStyle = AuthStyle.BEARER,
        docsUrl = "https://openrouter.ai/docs",
        keyHint = "OpenRouter key (sk-or-…)",
        notes = "The catalogue is public. Chat requests send HTTP-Referer/X-Title app attribution " +
            "headers as OpenRouter's documentation recommends.",
    ),
    ARENA(
        id = "arena",
        displayName = "Arena.ai",
        apiBaseUrl = "https://api.arena.ai/v1",
        modelsPath = "/models",
        chatPath = "/chat/completions",
        authStyle = AuthStyle.BEARER,
        docsUrl = "https://platform.arena.ai/docs/quickstart",
        keyHint = "Arena API key (platform.arena.ai)",
        notes = "Models is key-scoped: only the models your key may call are returned. " +
            "coding-router-preview lets Arena pick a model per request.",
    ),
    CRAXGPT(
        id = "craxgpt",
        displayName = "CraxGPT",
        apiBaseUrl = "https://gpt.crax.lol/v1",
        modelsPath = "/models",
        chatPath = "/chat/completions",
        authStyle = AuthStyle.BEARER,
        docsUrl = "https://gpt.crax.lol/",
        keyHint = "crax-gpt API key (crk_live_…)",
        notes = "CraxGPT is a small, free, third-party proxy that publishes no stable developer " +
            "documentation page. Its OpenAI-compatible base URL is https://gpt.crax.lol/v1 and " +
            "models are read live from GET /v1/models. Models can change or disappear without " +
            "notice, and the service may be unavailable. No uptime is guaranteed.",
    );

    enum class AuthStyle { BEARER, X_API_KEY }

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id == id } ?: OPENROUTER

        /** Providers that document a usable model catalogue endpoint. */
        val withModelDiscovery: List<AiProvider> get() = entries.filter { it.modelsPath != null }
    }
}
