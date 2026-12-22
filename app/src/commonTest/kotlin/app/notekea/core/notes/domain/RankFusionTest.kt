package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.index.RankFusion
import kotlin.test.Test
import kotlin.test.assertEquals

/** Two rankings merged by their ranks: high in both beats first in one. */
class RankFusionTest {
    @Test
    fun `an item high in both rankings comes before one first in only one, and ties keep first appearance`() {
        val merged = RankFusion.merge(
            listOf(listOf("a", "b", "c"), listOf("b", "d", "a"))
        )

        assertEquals(
            listOf("b", "a", "d", "c"),
            merged.map { it.first }
        )
    }

    @Test
    fun `one empty ranking leaves the other in its order`() {
        assertEquals(
            listOf("x", "y"),
            RankFusion.merge(rankings = listOf(listOf("x", "y"), emptyList())).map {
                it.first
            }
        )
    }
}
