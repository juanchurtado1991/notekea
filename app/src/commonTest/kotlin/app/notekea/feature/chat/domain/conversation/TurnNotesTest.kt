package app.notekea.feature.chat.domain.conversation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.answer.AnswerSource
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnNotesTest {
    private val cited = AnswerSource(
        1,
        RelativePath("Recipes/Arepas.md"),
        emptyList(),
        0..10,
        "Arepas"
    )

    private fun turn(outcome: ProposalOutcome) = ChatTurn(
        "write a weekly menu",
        ChatScope.VAULT,
        TurnOutcome.ACTED,
        listOf(
            TurnItem.Text("Here it is [1].", listOf(cited)),
            TurnItem.Proposal(
                listOf(
                    ProposedChange(
                        ActionKind.CREATE_NOTE,
                        emptyList(),
                        "",
                        "Menu"
                    ),
                    ProposedChange(
                        ActionKind.CREATE_CHART,
                        listOf(RelativePath("Menu flow.canvas")),
                        "",
                        "Menu flow"
                    ),
                    ProposedChange(
                        ActionKind.REWRITE_NOTE,
                        listOf(RelativePath("Home/Shopping.md")),
                        "",
                        null
                    )
                ),
                outcome,
                null
            )
        ),
        null
    )

    private fun pathsOf(turn: ChatTurn): List<String> = TurnNotes.of(turn, emptyList()).map { it.path }

    @Test
    fun `changed notes, a chart by its file, and cited ones only when nothing was changed`() {
        assertEquals(
            listOf("Menu", "Menu flow.canvas", "Home/Shopping") to listOf("Recipes/Arepas"),
            pathsOf(turn(ProposalOutcome.DONE)) to pathsOf(turn(ProposalOutcome.CANCELLED))
        )
    }

    @Test
    fun `a note written from another is the new one, never the one it was written from`() {
        val summary = ChatTurn(
            "summarize my Dune note in a new note",
            ChatScope.VAULT,
            TurnOutcome.ACTED,
            listOf(
                TurnItem.Text("Done [1].", listOf(cited.copy(note = RelativePath("Books/Dune.md")))),
                TurnItem.Proposal(
                    listOf(
                        ProposedChange(
                            ActionKind.WRITE_FROM_NOTES,
                            listOf(RelativePath("Books/Dune.md")),
                            "",
                            "Summary of Dune"
                        )
                    ),
                    ProposalOutcome.DONE,
                    null
                )
            ),
            null
        )

        assertEquals(listOf("Summary of Dune"), pathsOf(summary))
    }

    @Test
    fun `a chart keeps the cited note meant, and a new note is named by its file`() {
        fun proposed(change: ProposedChange) = ChatTurn(
            "draw it",
            ChatScope.VAULT,
            TurnOutcome.ACTED,
            listOf(
                TurnItem.Text("Done [1].", listOf(cited)),
                TurnItem.Proposal(
                    listOf(change),
                    ProposalOutcome.DONE,
                    null
                )
            ),
            null
        )

        val chart = ProposedChange(
            ActionKind.CREATE_CHART,
            listOf(RelativePath("Arepas flow.canvas")),
            "",
            "Arepas flow"
        )

        val note = ProposedChange(
            ActionKind.CREATE_NOTE,
            emptyList(),
            "",
            "Dune: summary"
        )

        assertEquals(
            listOf("Arepas flow.canvas", "Recipes/Arepas") to listOf("Dune summary"),
            pathsOf(proposed(chart)) to pathsOf(proposed(note))
        )
    }

    private fun kept(change: ProposedChange, outcome: ProposalOutcome = ProposalOutcome.DONE) = ChatTurn(
        "save the meeting",
        ChatScope.VAULT,
        TurnOutcome.ACTED,
        listOf(TurnItem.Text("Done [1].", listOf(cited)), TurnItem.Proposal(listOf(change), outcome, null)),
        null
    )

    @Test
    fun `a new note is known by the file it was made in, or by its name when it was moved since`() {
        val made = RelativePath("Work/Plan.md")
        val twin = RelativePath("Home/Plan.md")
        val moved = RelativePath("Old/Plan.md")
        val plan = ProposedChange(ActionKind.CREATE_NOTE, emptyList(), "", "Plan", made = listOf(made))
        val waiting = kept(plan, ProposalOutcome.PROPOSED)

        assertEquals(
            listOf("Work/Plan", "Old/Plan", "Work/Plan", "Old/Plan").map { listOf(TurnNote(it, true)) },
            listOf(
                TurnNotes.of(kept(plan), listOf(twin, made)),
                TurnNotes.of(kept(plan), listOf(moved)),
                TurnNotes.of(waiting, listOf(twin)),
                TurnNotes.of(kept(plan.copy(made = emptyList())), listOf(moved))
            )
        )
    }

    @Test
    fun `pages clipped, which are no note of a title, leave the notes cited meant`() {
        val page = RelativePath("Web/Basil.md")
        val clip = ProposedChange(ActionKind.CLIP_URL, emptyList(), "", null, made = listOf(page))
        assertEquals(listOf(TurnNote("Recipes/Arepas")), TurnNotes.of(kept(clip), emptyList()))
    }

    @Test
    fun `the properties a proposal sets, its card replaced or not`() {
        val rated = ChatTurn(
            "ponle rating 5 a dune",
            ChatScope.VAULT,
            TurnOutcome.ACTED,
            listOf(
                TurnItem.Proposal(
                    listOf(
                        ProposedChange(
                            ActionKind.SET_PROPERTY,
                            listOf(RelativePath("Books/Dune.md")),
                            "",
                            null,
                            "rating"
                        )
                    ),
                    ProposalOutcome.CANCELLED,
                    null
                )
            ),
            null
        )

        assertEquals(listOf("rating"), TurnNotes.propertiesOf(rated))
    }
}
