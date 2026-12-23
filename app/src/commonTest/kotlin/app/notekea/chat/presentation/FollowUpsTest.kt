package app.notekea.chat.presentation

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.FollowUps
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the chat suggests asking next: the headings of the notes it read. */
class FollowUpsTest {
    private fun source(
        number: Int,
        heading: String,
        note: String = "Web sources/Themes.md"
    ) = AnswerSource(
        number,
        RelativePath(note),
        listOf("Themes", heading),
        0..1,
        "Text."
    )

    @Test
    fun `the headings it did not cite come first, a clip's own sections and repeats are left out, three at most`() {
        val answered = ChatPreviewData.answered.copy(
            answer = "A theme sets the look [1].",
            sources = listOf(
                source(1, "What is a theme?"),
                source(2, "Original text"),
                source(3, "Block themes"),
                source(4, "block themes"),
                source(5, "Classic themes"),
                source(6, "Child themes")
            )
        )

        assertEquals(
            listOf(
                listOf("Block themes", "Classic themes", "Child themes"),
                emptyList()
            ),
            listOf(
                FollowUps.of(answered),
                FollowUps.of(answered.copy(outcome = TurnOutcome.NOT_FOUND))
            )
        )
    }

    // "Videos", "Summary" and "Notas" were left out by name, whoever wrote them.
    @Test
    fun `a heading is left out for being the app's own in a clip, never for its word`() {
        val answered = ChatPreviewData.answered.copy(
            answer = "Two talks.",
            sources = listOf(
                source(1, "Videos"),
                source(2, "Pages"),
                source(3, "Zusammenfassung"),
                source(4, "Resumen"),
                source(5, "Videos", "Work/Talks.md")
            )
        )

        assertEquals(listOf("Zusammenfassung", "Resumen", "Videos"), FollowUps.of(answered))
    }
}
