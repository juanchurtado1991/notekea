package app.notekea.editor.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import kotlin.test.Test
import kotlin.test.assertEquals

class GetNoteStatsUseCaseTest {
    private val getNoteStats = GetNoteStatsUseCase(JetBrainsMarkdownLinkFinder())

    @Test
    fun `words, links, tags and tasks are counted from the text, Markdown marks and code links left out`() {
        val body = "# Arepas\n\nMix the [[Flour]] and [salt](Salt.md) #recipe #Recipe.\n\n" +
            "- [x] Knead\n- [ ] Rest #weekend\n\n```\n[[Not a link]]\n```\n"

        assertEquals(
            NoteStats(14, 2, 3, 2, 1),
            getNoteStats(
                body,
                listOf("breakfast", "weekend")
            )
        )
    }

    @Test
    fun `reading time rounds up to whole minutes, and an empty note takes none`() {
        assertEquals(
            listOf(0, 1, 1, 2),
            listOf(0, 1, 200, 201).map {
                NoteStats(it, 0, 0, 0, 0).readingMinutes
            }
        )
    }
}
