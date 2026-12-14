package io.github.devriesl.raptormark.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.github.devriesl.raptormark.Converters
import io.github.devriesl.raptormark.data.network.Contributor
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SerializationRegressionTest {
    @Test fun contributorFieldsAndSorting() {
        val json = """[
            {"login":"userA","id":101,"avatar_url":"https://example.com/a.png","html_url":"https://example.com/a","type":"User","contributions":12},
            {"login":"userB","id":102,"avatar_url":"https://example.com/b.png","html_url":"https://example.com/b","type":"Bot","contributions":37}
        ]"""
        val type = object : TypeToken<List<Contributor>>() {}.type
        val result = Gson().fromJson<List<Contributor>>(json, type)
            .sortedByDescending { it.contributions }
        assertEquals(listOf(
            Contributor("userB", 102, "https://example.com/b.png", "https://example.com/b", "Bot", 37),
            Contributor("userA", 101, "https://example.com/a.png", "https://example.com/a", "User", 12)
        ), result)
    }

    @Test fun historicalRecordCanBeDecoded() {
        val json = """{"Q8T8_SEQ_RD":"seq","Q1T1_RAND_RD":"random","Q4T4_MIX_5R5W":"mixed"}"""
        val expected = mapOf(
            TestCase.Q8T8_SEQ_RD to "seq",
            TestCase.Q1T1_RAND_RD to "random",
            TestCase.Q4T4_MIX_5R5W to "mixed"
        )
        val converters = Converters()
        assertEquals(expected, converters.toResults(json))
        val encoded = JSONObject(converters.fromResults(expected))
        assertEquals("seq", encoded.getString("Q8T8_SEQ_RD"))
        assertEquals("random", encoded.getString("Q1T1_RAND_RD"))
        assertEquals("mixed", encoded.getString("Q4T4_MIX_5R5W"))
    }

    @Test fun all28CasesSurviveSerialization() {
        val original = TestCase.entries.associateWith { """{"jobname":"${it.name}","value":123}""" }
        val converters = Converters()
        val encoded = converters.fromResults(original)
        assertEquals(28, JSONObject(encoded).length())
        assertEquals(original, converters.toResults(encoded))
        original.forEach { (key, value) ->
            assertEquals(value, JSONObject(encoded).getString(key.name))
        }
    }
}
