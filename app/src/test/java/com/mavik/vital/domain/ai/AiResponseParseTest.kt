package com.mavik.vital.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseParseTest {

    @Test
    fun openAi_normalContent() {
        val body = """{"choices":[{"message":{"content":"{\"headline\":\"Hi\"}"},"finish_reason":"stop"}]}"""
        val r = parseOpenAiContent(body)
        assertTrue(r is AiResult.Ok)
        assertTrue((r as AiResult.Ok).value.contains("headline"))
    }

    @Test
    fun openAi_refusal() {
        val body = """{"choices":[{"message":{"content":null,"refusal":"nope"},"finish_reason":"stop"}]}"""
        assertEquals("The model declined", (parseOpenAiContent(body) as AiResult.Err).message)
    }

    @Test
    fun openAi_contentFilter() {
        val body = """{"choices":[{"message":{"content":"x"},"finish_reason":"content_filter"}]}"""
        assertEquals("The model declined", (parseOpenAiContent(body) as AiResult.Err).message)
    }

    @Test
    fun openAi_cutOff() {
        val body = """{"choices":[{"message":{"content":"partial"},"finish_reason":"length"}]}"""
        assertEquals("Reply was cut off", (parseOpenAiContent(body) as AiResult.Err).message)
    }

    @Test
    fun anthropic_joinsTextBlocks_ignoresThinking() {
        val body = """
            {"stop_reason":"end_turn","content":[
              {"type":"thinking","text":"secret"},
              {"type":"text","text":"{\"headline\":\"Ok\"}"}
            ]}
        """.trimIndent()
        val r = parseAnthropicContent(body) as AiResult.Ok
        assertTrue(r.value.contains("headline"))
        assertTrue(!r.value.contains("secret") || r.value.startsWith("{"))
    }

    @Test
    fun anthropic_refusalAndMaxTokens() {
        assertEquals(
            "The model declined",
            (parseAnthropicContent("""{"stop_reason":"refusal","content":[]}""") as AiResult.Err).message,
        )
        assertEquals(
            "Reply was cut off",
            (parseAnthropicContent("""{"stop_reason":"max_tokens","content":[{"type":"text","text":"x"}]}""") as AiResult.Err).message,
        )
    }

    @Test
    fun parseFencedJson() {
        val fenced = """
            ```json
            {"headline":"Done","losing":[{"site":"tummy","changeCm":-1.2,"comment":"down"}],"focusNext":["a","b","c","d"]}
            ```
        """.trimIndent()
        val parsed = parseAnalysisResult(fenced)!!
        assertEquals("Done", parsed.headline)
        assertEquals(1, parsed.losing.size)
        assertEquals("tummy", parsed.losing[0].site)
        assertEquals(3, parsed.focusNext.size)
    }

    @Test
    fun validateDropsUnknownSites() {
        val raw = AnalysisResultJson(
            losing = listOf(
                AnalysisSiteNote("tummy", -1.0, "ok"),
                AnalysisSiteNote("nose", 1.0, "bad"),
            ),
        )
        val v = validateAnalysisResult(raw)
        assertEquals(1, v.losing.size)
        assertEquals("tummy", v.losing[0].site)
    }

    @Test
    fun extractJson_nullWhenMissing() {
        assertNull(extractJsonObject("no braces here"))
    }

    @Test
    fun errorMapping() {
        assertEquals("Key invalid or no access", mapHttpError(401))
        assertEquals("Model or URL not found — check Settings", mapHttpError(404))
        assertEquals("Rate limited or out of credit — try again later", mapHttpError(429))
        assertEquals("The provider had a problem — try again", mapHttpError(503))
        assertTrue(mentionsMaxTokens("Unsupported parameter: max_tokens"))
        assertTrue(mentionsResponseFormat("response_format is not supported"))
        assertTrue(mentionsImageRejection("This model does not support image inputs / vision"))
    }
}
