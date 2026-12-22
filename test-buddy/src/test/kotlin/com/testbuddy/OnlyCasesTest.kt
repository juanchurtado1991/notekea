package com.testbuddy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class OnlyCasesTest {
    private val suite = sampleSuite {
        listOf("1.6-01", "1.6-12", "1.16-01", "1.17-02").forEach {
            automated(it, it) {}
        }

        manual("1.6-05", ManualReason.EYES) {
            title("T")
            steps("S")
            expected("E")
        }
    }

    @Test
    fun `a feature keeps its own cases, not those of a feature whose number starts the same`() {
        val only = suite.only(listOf("1.6"))
        assertEquals(listOf("1.6-01", "1.6-12"), only.automated.map { it.id })
        assertEquals(listOf("1.6-05"), only.manual.map { it.id })
    }

    @Test
    fun `a case ID keeps that case, and no prefix keeps the whole suite`() {
        assertEquals(
            listOf("1.17-02"),
            suite
                .only(prefixes = listOf("1.17-02"))
                .automated
                .map { it.id }
        )

        assertSame(suite, suite.only(emptyList()))
    }

    @Test
    fun `a selection that names no case is refused, never a run of nothing that passes`() {
        val refused = runCatching { suite.only(listOf("1.6", "9.99")) }.exceptionOrNull()
        assertEquals("No case is named 9.99", refused?.message)
    }
}
