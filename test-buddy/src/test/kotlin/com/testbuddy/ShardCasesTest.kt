package com.testbuddy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ShardCasesTest {
    private val suite = sampleSuite {
        (1..7).forEach { automated("1.1-0$it", "Case $it") {} }

        manual("1.2-01", ManualReason.EYES) {
            title("T")
            steps("S")
            expected("E")
        }
    }

    @Test
    fun `the parts take turns, cover every case once and keep the manual cases in the first`() {
        val parts = (0 until 3).map { suite.shard(it, 3) }

        assertEquals(
            listOf(
                listOf("1.1-01", "1.1-04", "1.1-07"),
                listOf("1.1-02", "1.1-05"),
                listOf("1.1-03", "1.1-06")
            ),
            parts.map { part ->
                part.automated.map { it.id }
            }
        )

        assertEquals(listOf(1, 0, 0), parts.map { it.manual.size })
    }

    @Test
    fun `the cases kept together all run in the first part, one after another`() {
        val parts = (0 until 3).map { index ->
            suite.shard(
                index,
                3,
                {
                    it.id in setOf("1.1-02", "1.1-05")
                }
            )
        }

        assertEquals(
            listOf(
                listOf("1.1-02", "1.1-05", "1.1-01", "1.1-06"),
                listOf("1.1-03", "1.1-07"),
                listOf("1.1-04")
            ),
            parts.map { part ->
                part.automated.map { it.id }
            }
        )
    }

    @Test
    fun `a part that does not exist is refused`() {
        assertFailsWith<IllegalArgumentException> { suite.shard(3, 3) }
        assertFailsWith<IllegalArgumentException> { suite.shard(0, 0) }
    }
}
