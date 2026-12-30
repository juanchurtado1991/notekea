package com.testbuddy

import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.nio.file.Files
import java.nio.file.Path

public abstract class TestBuddyJUnit(private val suite: Suite) {
    @TestFactory
    public fun automatedCases(): List<DynamicTest> {
        val runner = SuiteRunner(suite, workFolder())

        return suite.automated.map { case ->
            DynamicTest.dynamicTest("${case.id} ${case.title}") {
                assumeTrue(case.canRun()) { "Skipped: it needs ${case.precondition?.missing}" }
                val result = runner.run(case)

                if (result is CaseResult.Failed) {
                    throw AssertionError(failureMessage(result), result.cause)
                }
            }
        }
    }

    private fun workFolder(): Path = System.getProperty(WORK_FOLDER_PROPERTY)?.let {
        Files.createDirectories(Path.of(it))
    }
        ?: Files.createTempDirectory(WORK_FOLDER_PREFIX)

    private fun failureMessage(result: CaseResult.Failed): String =
        result.message + (result.screenshot?.let { " (screenshot: $it)" } ?: "")

    private companion object {
        const val WORK_FOLDER_PREFIX = "test-buddy"
        const val WORK_FOLDER_PROPERTY = "testbuddy.workFolder"
    }
}
