package io.github.devriesl.raptormark.data

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONException
import java.io.File

class FioRegressionTest {
    @Test fun matrixMatchesHistory() {
        val expected = mutableListOf<List<Any?>>()
        expected.add(listOf("Q8T8_SEQ_RD", "read", 8, 8, 0.0.toBits(), null))
        expected.add(listOf("Q8T8_SEQ_WR", "write", 8, 8, 0.0.toBits(), null))
        for ((suffix, type) in listOf("RD" to "randread", "WR" to "randwrite")) {
            for ((q, t, w) in listOf(Triple(1,1,0.5), Triple(2,1,0.25),
                Triple(4,1,0.0), Triple(4,4,0.25), Triple(8,1,0.0),
                Triple(8,4,0.0), Triple(8,8,0.0))) {
                expected.add(listOf("Q${q}T${t}_RAND_$suffix", type, q, t, w.toBits(), null))
            }
        }
        for ((q,t,w) in listOf(Triple(1,1,0.3/3), Triple(2,1,0.3/3),
            Triple(4,1,0.2/3), Triple(4,4,0.2/3))) {
            for (write in listOf(10,30,50)) {
                expected.add(listOf("Q${q}T${t}_MIX_${(100-write)/10}R${write/10}W",
                    "randrw", q, t, w.toBits(), write))
            }
        }
        assertEquals(28, TestCase.entries.size)
        assertEquals(expected, TestCase.entries.map {
            listOf(it.name, it.type, it.ioDepth, it.numJobs, it.weight.toBits(), it.rwMixWrite)
        })
    }

    private fun job(name: String) = """{"jobname":"$name","read":{"bw_bytes":1000999,"iops":100.75,"clat_ns":{"mean":1999}},"write":{"bw_bytes":999999,"iops":50.75,"clat_ns":{"mean":2999}}}"""

    @Test fun allCasesParseAndScore() {
        var total = 0.0
        for (case in TestCase.entries) {
            val j = job(case.name)
            val result = BenchmarkTest.parseResult("""{"jobs":[$j,$j]}""")!!
            when {
                case.name.contains("SEQ") -> {
                    assertEquals(4, (result as TestResult.SEQUENCE).bandwidth)
                    assertEquals(0.0, result.calculateScore(), 0.0)
                }
                case.name.contains("RAND") -> {
                    val r = result as TestResult.RANDOM
                    assertEquals(303, r.ioPerSec)
                    assertEquals(3, r.latency)
                    assertEquals(75.75, r.calculateScore(), 0.0)
                }
                else -> {
                    val r = result as TestResult.MIX
                    assertEquals(201, r.rdIoPerSec)
                    assertEquals(101, r.wrIoPerSec)
                    assertEquals(1, r.rdLatency)
                    assertEquals(2, r.wrLatency)
                    assertEquals(151.0, r.calculateScore(), 0.0)
                }
            }
            total += case.weight * result.calculateScore()
        }
        assertEquals(302, total.toInt())
    }

    @Test fun invalidJsonAndMissingName() {
        assertNull(BenchmarkTest.parseResult("""{"jobs":[]}"""))
        assertNull(BenchmarkTest.parseResult("""{"jobs":[${job("UNKNOWN")}]}"""))
        assertThrows(JSONException::class.java) { BenchmarkTest.parseResult("{") }
        assertThrows(JSONException::class.java) {
            BenchmarkTest.parseResult("""{"jobs":[${job("SEQ").replace("\"jobname\":\"SEQ\",", "")}]}""")
        }
    }

    @Test fun cleanupOnSuccessAndFailure() {
        for (fail in listOf(false, true)) {
            val file = File.createTempFile("fio-regression", ".tmp")
            var registered = true
            val original = IllegalStateException("native failure")
            try {
                val result = withFioCleanup(
                    unregister = { registered = false },
                    deleteFile = { check(file.delete()) }
                ) { if (fail) throw original else "ok" }
                assertFalse(fail)
                assertEquals("ok", result)
            } catch (e: IllegalStateException) {
                assertTrue(fail)
                assertSame(original, e)
            } finally {
                assertFalse(registered)
                assertFalse(file.exists())
                file.delete()
            }
        }
    }

    @Test fun cleanupRunsEvenWhenUnregisterThrows() {
        val original = IllegalStateException("native")
        val cleanup = IllegalStateException("unregister")
        var deleted = false
        val actual = assertThrows(IllegalStateException::class.java) {
            withFioCleanup({ throw cleanup }, { deleted = true }) { throw original }
        }
        assertSame(original, actual)
        assertSame(cleanup, actual.suppressed.single())
        assertTrue(deleted)
    }
}
