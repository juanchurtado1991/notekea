package app.notekea.chat.domain.tools

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnReadsTest {
    // Review, 2026-12-12: a note outlined is no reading of it, yet a note written from it reads it whole, so it stays
    // a source ("make a note with the key points of Dune", Dune only outlined).
    @Test
    fun `a note only outlined is not read, yet a note written may be written from it`() {
        val dune = RelativePath("Books/Dune.md")
        val reads = TurnReads().apply { glance(dune) }

        assertEquals(
            listOf(emptyList(), listOf(dune)),
            listOf(reads.read, reads.sources)
        )
    }

    // A note with no text stayed unread however often it was read.
    @Test
    fun `a note with no text, once read, is opened, and nothing is written from it`() {
        val plan = RelativePath("Plans/Plan 2.md")
        val reads = TurnReads().apply { addBlank(plan) }

        assertEquals(
            listOf(setOf(plan), emptyList<RelativePath>()),
            listOf(reads.opened, reads.sources)
        )
    }
}
