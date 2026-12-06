package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.PassageSnippet
import app.notekea.core.notes.domain.index.RelatedNote
import app.notekea.core.notes.domain.index.RelatedNotes
import kotlin.test.Test
import kotlin.test.assertEquals

/** The folder a root note belongs in: where most of its closest notes are, or none when they do not agree. */
class FolderVoteTest {
    private fun relatedIn(vararg folders: String): RelatedNotes = RelatedNotes(
        related = folders.mapIndexed { index, folder ->
            RelatedNote(
                path = RelativePath(value = "$folder/Note $index.md"),
                score = 1f - index / 10f,
                snippet = PassageSnippet(
                    text = "",
                    highlight = 0..0
                )
            )
        },
        linked = emptyList()
    )

    @Test
    fun `most of the closest notes in one folder say it, and a split vote says none`() {
        val vote = FolderVote()

        assertEquals(
            expected = listOf(RelativePath(value = "Recipes"), null),
            actual = listOf(
                vote.of(
                    related = relatedIn("Recipes", "Recipes", "Recipes", "Work", "Recipes"),
                    isLeftOut = NONE
                ),
                vote.of(
                    related = relatedIn("Recipes", "Work", "Recipes", "Work", "Home"),
                    isLeftOut = NONE
                )
            )
        )
    }

    private companion object {
        val NONE: (RelativePath) -> Boolean = { false }
    }
}
