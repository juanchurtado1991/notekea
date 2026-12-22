package com.testbuddy.app

import com.testbuddy.CaseResult
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class ResultStoreTest {
    private val file = Files.createTempDirectory("results").resolve("work/results.txt")

    @Test
    fun `results survive with line breaks and tabs in a message and its steps`() {
        val results = listOf(
            CaseResult.Passed("1", 1_200.milliseconds),
            CaseResult.Failed(
                "2",
                "expected:\n\"a\tb\"",
                300.milliseconds,
                Path.of("2.png"),
                listOf("Type “a\tb”", "Press Enter")
            ),
            CaseResult.Skipped("3")
        )

        resultStore(file).save(results)
        assertEquals(results.associateBy { it.id }, resultStore(file).load())
    }
}
