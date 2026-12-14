package io.github.devriesl.raptormark.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.devriesl.raptormark.Constants
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class BenchmarkTest(
    val testCase: TestCase,
    private val settingSharedPrefs: SettingSharedPrefs
) {
    var testResult: TestResult? by mutableStateOf(null)
        private set

    var nativeResult: String? = null

    private var tempTestFilePath: String? = null

    val nativeListener: NativeListener = object : NativeListener {
        override fun onTestResult(result: String) {
            nativeResult = listOfNotNull(nativeResult, result)
                .joinToString(System.lineSeparator())
            testResult = parseResult(nativeResult!!)
        }
    }

    fun nativeTest(jsonCommand: String): Int = NativeHandler.native_FIOTest(jsonCommand)

    fun runTest(): String? {
        nativeResult = null
        testResult = null
        tempTestFilePath = null
        return withFioCleanup(
            unregister = { NativeHandler.unregisterListener(nativeListener) },
            deleteFile = {
                val path = tempTestFilePath
                tempTestFilePath = null
                if (path != null) {
                    val file = File(path)
                    if (file.exists() && !file.delete() && file.exists()) {
                        throw java.io.IOException("Unable to delete FIO test file: $path")
                    }
                }
            }
        ) {
            NativeHandler.registerListener(nativeListener)
            nativeTest(testOptionsBuilder())
            nativeResult
        }
    }

    fun createOption(name: String, value: String? = null): JSONObject {
        return JSONObject().apply {
            put("name", name)
            if (value != null) {
                put("value", value)
            }
        }
    }

    fun testOptionsBuilder(): String {
        val options = JSONArray()

        val filePath = getRandomFilePath()
        tempTestFilePath = filePath

        options.put(createOption(Constants.NEW_JOB_OPT_NAME, testCase.name))
        options.put(createOption(Constants.FILE_PATH_OPT_NAME, filePath))
        options.put(createOption(Constants.IO_TYPE_OPT_NAME, testCase.type))
        options.put(createOption(Constants.IO_DEPTH_OPT_NAME, testCase.ioDepth.toString()))
        options.put(
            createOption(
                Constants.RUNTIME_OPT_NAME,
                SettingOptions.RUNTIME_LIMIT.dataImpl.getValue(settingSharedPrefs)
            )
        )
        val blockSizeOption =
            if (testCase.isSeqRw()) SettingOptions.SEQ_BLOCK_SIZE else SettingOptions.RAND_BLOCK_SIZE
        options.put(
            createOption(
                Constants.BLOCK_SIZE_OPT_NAME,
                blockSizeOption.dataImpl.getValue(settingSharedPrefs)
            )
        )
        options.put(
            createOption(
                Constants.IO_SIZE_OPT_NAME,
                SettingOptions.IO_SIZE.dataImpl.getValue(settingSharedPrefs)
            )
        )
        options.put(createOption(Constants.DIRECT_IO_OPT_NAME, Constants.CONSTANT_DIRECT_IO_VALUE))
        options.put(
            createOption(
                Constants.IO_ENGINE_OPT_NAME,
                SettingOptions.IO_ENGINE.dataImpl.getValue(settingSharedPrefs)
            )
        )
        options.put(createOption(Constants.NUM_THREADS_OPT_NAME, testCase.numJobs.toString()))
        testCase.rwMixWrite?.let { rwMixWrite ->
            options.put(createOption(Constants.RW_MIX_WRITE_OPT_NAME, rwMixWrite.toString()))
        }
        options.put(
            createOption(
                Constants.ETA_PRINT_OPT_NAME,
                Constants.CONSTANT_ETA_PRINT_VALUE
            )
        )
        options.put(
            createOption(
                Constants.OUTPUT_FORMAT_OPT_NAME,
                Constants.CONSTANT_OUTPUT_FORMAT_VALUE
            )
        )

        val root = JSONObject()
        root.put("shortopts", false)
        root.put("options", options)
        return root.toString()
    }

    private fun getRandomFilePath(): String {
        val suffix = buildString {
            repeat(FILE_SUFFIX_LENGTH) {
                append(RANDOM_SUFFIX_CHARS.random())
            }
        }
        return settingSharedPrefs.getTestDirPath() + "/" + testCase.name + suffix
    }

    companion object {
        const val FILE_SUFFIX_LENGTH = 8

        private val RANDOM_SUFFIX_CHARS = ('a'..'z') + ('A'..'Z') + ('0'..'9')

        @JvmStatic
        fun parseResult(result: String): TestResult? {
            val root = JSONObject(result)
            val jobs = root.getJSONArray("jobs")
            if (jobs.length() == 0) {
                return null
            }

            var jobName = ""
            var sumBwBytes = 0L
            var sumRdIops = 0.0
            var sumWrIops = 0.0
            var sumRdClat = 0.0
            var sumWrClat = 0.0

            for (i in 0 until jobs.length()) {
                val job = jobs.getJSONObject(i)
                if (jobName.isEmpty()) {
                    jobName = job.getString("jobname")
                }

                val read = job.getJSONObject("read")
                val write = job.getJSONObject("write")

                sumBwBytes += read.getLong("bw_bytes")
                sumBwBytes += write.getLong("bw_bytes")
                sumRdIops += read.getDouble("iops")
                sumWrIops += write.getDouble("iops")
                sumRdClat += read.getJSONObject("clat_ns").getDouble("mean")
                sumWrClat += write.getJSONObject("clat_ns").getDouble("mean")
            }

            val sumOfBw = (sumBwBytes / 1000 / 1000).toInt()
            val rdAvg = (sumRdClat / jobs.length() / 1000).toInt()
            val wrAvg = (sumWrClat / jobs.length() / 1000).toInt()

            return when {
                jobName.contains("SEQ") -> TestResult.SEQUENCE(sumOfBw)
                jobName.contains("RAND") -> TestResult.RANDOM(
                    (sumRdIops + sumWrIops).toInt(),
                    rdAvg + wrAvg
                )
                jobName.contains("MIX") -> TestResult.MIX(
                    sumRdIops.toInt(),
                    sumWrIops.toInt(),
                    rdAvg,
                    wrAvg
                )
                else -> null
            }
        }
    }
}
