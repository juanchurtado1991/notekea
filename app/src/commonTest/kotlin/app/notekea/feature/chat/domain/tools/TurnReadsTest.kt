package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnReadsTest {
    @Test
    fun `a note only outlined is not read, yet a note written may be written from it`() {
        val dune = RelativePath("Books/Dune.md")
        val reads = TurnReads().apply { glance(dune) }

        assertEquals(listOf(emptyList(), listOf(dune)), listOf(reads.read, reads.sources))
    }

    @Test
    fun `a note with no text, once read, is opened, and nothing is written from it`() {
        val plan = RelativePath("Plans/Plan 2.md")
        val reads = TurnReads().apply { addBlank(plan) }

        assertEquals(listOf(setOf(plan), emptyList<RelativePath>()), listOf(reads.opened, reads.sources))
    }
}
