package app.notekea.chat.domain.tools

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnReadsTest {
    // Review, 2026-12-12: a note outlined is no reading of it, yet a note written from it reads it whole, so it stays
    // a source ("make a note with the key points of Dune", Dune only outlined).
    @Test
    fun `a note only outlined is not read, yet a note written may be written from it`() {
        val dune = RelativePath(value = "Books/Dune.md")
        val reads = TurnReads().apply { glance(note = dune) }

        assertEquals(
            expected = listOf(emptyList(), listOf(dune), listOf(dune)),
            actual = listOf(reads.read, reads.glanced, reads.sources)
        )
    }
}
