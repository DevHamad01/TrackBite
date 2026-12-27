package com.example

import com.example.data.model.ai.AnalysisIssue
import com.example.data.model.ai.GeminiAiService
import com.example.data.model.ai.MealAnalysis
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiAiServiceTest {
    private val server = MockWebServer()
    private val client = OkHttpClient.Builder().callTimeout(500, TimeUnit.MILLISECONDS).build()
    private val good = """[{"name":"Egg","serving":"2 eggs","calories":150,"carbsGrams":1,"proteinGrams":12,"fatGrams":10}]"""

    @Before fun start() = server.start()
    @After fun stop() = server.shutdown()

    private fun reply(vararg texts: String): String {
        val parts = JSONArray()
        texts.forEach { parts.put(JSONObject().put("text", it)) }
        return JSONObject().put(
            "candidates", JSONArray().put(JSONObject().put("content", JSONObject().put("parts", parts)))
        ).toString()
    }

    private fun analyze(response: MockResponse, key: String = "test-key"): MealAnalysis {
        server.enqueue(response)
        return runBlocking { GeminiAiService(key, server.url("/").toString(), client).analyze("2 eggs") }
    }

    @Test fun `good answer is used and the key stays out of the url`() {
        val analysis = analyze(MockResponse().setBody(reply(good)))
        assertNull(analysis.issue)
        assertEquals(150, analysis.result.totalCalories)
        val request = server.takeRequest()
        assertEquals("test-key", request.getHeader("x-goog-api-key"))
        assertFalse(request.path!!.contains("test-key"))
    }

    @Test fun `fenced, split and decimal answers are understood`() {
        assertNull(analyze(MockResponse().setBody(reply("```json\n$good\n```"))).issue)
        assertNull(analyze(MockResponse().setBody(reply(good.take(30), good.drop(30)))).issue)
        val loose = good.replace("150", "149.6").replace(":12,", ":\"12 g\",")
        assertEquals(150, analyze(MockResponse().setBody(reply(loose))).result.totalCalories)
    }

    @Test fun `malformed answers fall back and say so`() {
        val bad = listOf(
            "", "not json", "{}", """{"candidates":[]}""", reply(""), reply("[]"), reply("I cannot help"),
            reply("""[{"name":"Egg"}]"""), reply(good.replace("150", "null")), reply(good.replace("150", "9999999")),
            reply(good.replace(":12,", ":-12,")), reply(good.dropLast(20))
        )
        bad.forEach {
            val analysis = analyze(MockResponse().setBody(it))
            assertEquals(it, AnalysisIssue.BAD_RESPONSE, analysis.issue)
            assertEquals("offline estimate", 150, analysis.result.totalCalories)
        }
    }

    @Test fun `server errors are explained`() {
        assertEquals(AnalysisIssue.BUSY, analyze(MockResponse().setResponseCode(429)).issue)
        assertEquals(AnalysisIssue.BUSY, analyze(MockResponse().setResponseCode(503)).issue)
        assertEquals(AnalysisIssue.KEY_REJECTED, analyze(MockResponse().setResponseCode(403)).issue)
        assertEquals(
            AnalysisIssue.KEY_REJECTED, analyze(MockResponse().setResponseCode(400).setBody("API_KEY_INVALID")).issue
        )
        assertEquals(AnalysisIssue.BAD_RESPONSE, analyze(MockResponse().setResponseCode(404)).issue)
    }

    @Test fun `no connection and time outs fall back`() {
        assertEquals(
            AnalysisIssue.OFFLINE, analyze(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)).issue
        )
        assertEquals(AnalysisIssue.OFFLINE, analyze(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)).issue)
    }

    @Test fun `without a key nothing is sent`() {
        listOf("", "MY_GEMINI_API_KEY").forEach {
            assertEquals(AnalysisIssue.NO_KEY, analyze(MockResponse(), key = it).issue)
        }
        assertEquals(0, server.requestCount)
    }
}
