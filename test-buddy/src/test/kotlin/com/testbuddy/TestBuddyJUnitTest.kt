package com.testbuddy

import org.opentest4j.TestAbortedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TestBuddyJUnitTest {
    private val suite = sampleSuite {
        automated("1.1-01", "Shows the button") { expectText("Save later") }
        automated("1.1-02", "Shows a ghost") { expectText("Ghost") }
    }

    @Test
    fun `each automated case becomes a test named after its ID, which fails as the case does`() {
        val tests = object : TestBuddyJUnit(suite) {}.automatedCases()

        assertEquals(listOf("1.1-01 Shows the button", "1.1-02 Shows a ghost"), tests.map { it.displayName })

        tests[0].executable.execute()

        val failure = assertFailsWith<AssertionError> { tests[1].executable.execute() }

        assertTrue(
            failure
                .message
                .orEmpty()
                .startsWith("expected to see \"Ghost\", it did not appear (screenshot: ")
        )
    }

    @Test
    fun `a case that an exception ends keeps it, with where it was thrown`() {
        val broken = sampleSuite {
            automated("1.1-03", "Breaks") { throw ConcurrentModificationException() }
        }

        val test = object : TestBuddyJUnit(broken) {}.automatedCases().single()
        val failure = assertFailsWith<AssertionError> { test.executable.execute() }

        assertTrue(failure.cause is ConcurrentModificationException)
    }

    @Test
    fun `a case whose precondition is not met is aborted, which JUnit reports as skipped`() {
        val needy = sampleSuite {
            automated(
                "3.3-02",
                "Answers",
                precondition = Precondition("a chat model") { false }
            ) { error("must not run") }
        }

        val test = object : TestBuddyJUnit(needy) {}.automatedCases().single()

        val skipped = assertFailsWith<TestAbortedException> { test.executable.execute() }
        assertEquals("Assumption failed: Skipped: it needs a chat model", skipped.message)
    }
}
