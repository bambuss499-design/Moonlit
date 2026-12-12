package com.moonlit.dreams

import com.moonlit.dreams.ai.AiProvider
import com.moonlit.dreams.ai.MoonlitPersona
import com.moonlit.dreams.ai.parseModelCatalogue
import com.moonlit.dreams.alarm.Days
import com.moonlit.dreams.data.repo.DreamRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These tests cover the parts of Moonlit Dreams that can be verified without a
 * device: the local dream-matching logic, the provider catalogue parser, the
 * persona's link extraction, and reminder-day formatting.
 *
 * They run in CI with `./gradlew :app:testReleaseUnitTest`.
 */
class LocalIntelligenceTest {

    @Test
    fun tokenizer_dropsStopWordsAndShortWords() {
        val terms = DreamRepository.tokenize("I saw a dream with a fox running, but I don't remember the rest")
        assertTrue(terms.contains("fox"))
        assertTrue(terms.contains("running"))
        assertFalse(terms.contains("dream"))
        assertFalse(terms.contains("the"))
        // distinct terms only
        assertEquals(terms.distinct(), terms)
    }

    @Test
    fun catalogParser_readsOpenAiStyleCatalogue() {
        val body = """
            {"object":"list","data":[
              {"id":"openai/gpt-5.6-sol","object":"model","display_name":"GPT-5.6 Sol","context_length":1000000},
              {"id":"anthropic/claude-fable-5","object":"model","display_name":"Fable 5"},
              {"object":"model"}
            ]}
        """.trimIndent()
        val models = parseModelCatalogue(AiProvider.XKIRO, body)
        assertEquals(2, models.size)
        assertEquals("Fable 5", models.first { it.id == "anthropic/claude-fable-5" }.displayName)
        assertEquals(1000000, models.first { it.id == "openai/gpt-5.6-sol" }.contextLength)
    }

    @Test
    fun catalogParser_readsOpenRouterStyleCatalogue() {
        val body = """
            {"data":[{"id":"deepseek/deepseek-chat","name":"DeepSeek V3","context_length":64000}]}
        """.trimIndent()
        val models = parseModelCatalogue(AiProvider.OPENROUTER, body)
        assertEquals(1, models.size)
        assertEquals("DeepSeek V3", models[0].displayName)
        assertEquals(64000, models[0].contextLength)
    }

    @Test
    fun catalogParser_filtersNonChatModalities() {
        val body = """
            {"data":[
              {"id":"openai/gpt-5.6-sol","display_name":"GPT","modality":"chat"},
              {"id":"openai/tts-1","display_name":"TTS","modality":"tts"}
            ]}
        """.trimIndent()
        val models = parseModelCatalogue(AiProvider.XKIRO, body)
        assertEquals(listOf("openai/gpt-5.6-sol"), models.map { it.id })
    }

    @Test
    fun catalogParser_neverInventsModelsFromGarbage() {
        assertTrue(parseModelCatalogue(AiProvider.OPENROUTER, "<html>not json</html>").isEmpty())
        assertTrue(parseModelCatalogue(AiProvider.OPENROUTER, """{"data":[]}""").isEmpty())
    }

    @Test
    fun persona_extractsDreamLinksAndCleansThemForDisplay() {
        val reply = "Yep! Found a possible match \uD83C\uDF19\n[[dream:42]]\nIt had a fox running through a gate."
        assertEquals(listOf(42L), MoonlitPersona.extractDreamLinks(reply))
        val display = MoonlitPersona.cleanForDisplay(reply)
        assertFalse(display.contains("[[dream:"))
        assertTrue(display.contains("fox"))
    }

    @Test
    fun persona_promptTellsModelNotToInventDreams() {
        val prompt = MoonlitPersona.systemPrompt(
            dreams = emptyList(),
            contextBlock = "",
            dreamSharingEnabled = false,
            shortlist = "",
        )
        assertTrue(prompt.contains("never claim to remember dreams"))
        assertTrue(prompt.contains("no access to the user's journal entries"))
    }

    @Test
    fun daysDescribe_readsNaturally() {
        assertEquals("Every day", Days.describe((1..7).toList()))
        assertEquals("Weekdays", Days.describe(listOf(1, 2, 3, 4, 5)))
        assertEquals("Weekends", Days.describe(listOf(6, 7)))
        assertEquals("Never", Days.describe(emptyList()))
    }

    @Test
    fun providerDefaults_matchDocumentedEndpoints() {
        assertEquals("https://api.xkiro.com/v1", AiProvider.XKIRO.apiBaseUrl)
        assertEquals("https://openrouter.ai/api/v1", AiProvider.OPENROUTER.apiBaseUrl)
        assertEquals("https://api.arena.ai/v1", AiProvider.ARENA.apiBaseUrl)
        assertEquals("https://gpt.crax.lol/v1", AiProvider.CRAXGPT.apiBaseUrl)
        assertTrue(AiProvider.entries.all { it.modelsPath != null })
    }
}
