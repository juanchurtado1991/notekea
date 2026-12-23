package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note written again beside other changes of it, before or after: the rewrite is the one the card showed, the others'
 * text is in it, and only a change by the person since the card refuses the plan.
 */
class RewriteInPlanTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    private suspend fun run(vararg steps: ActionStep, held: String = BODY) = fixture.run(
        listOf(IDEAS, HOME).map { entry(it.value) }.also { fixture.holding(mapOf(IDEAS to held, HOME to "Home.")) },
        *steps
    )

    @Test
    fun `what the steps before the rewrite write is kept in the note written again`() = runTest {
        run(
            ActionStep(ActionKind.ADD_TASK, listOf(IDEAS), text = "Buy seeds"),
            ActionStep(ActionKind.CHANGE_LINE, listOf(IDEAS), line = "Plant basil.", text = "Plant mint."),
            ActionStep(ActionKind.REMOVE_LINE, listOf(IDEAS), line = "Old idea."),
            ActionStep(ActionKind.COMPLETE_TASK, listOf(IDEAS), text = "Call Ana"),
            ActionStep(ActionKind.LINK_NOTES, listOf(IDEAS), target = HOME),
            ActionStep(ActionKind.MAKE_CARDS, listOf(IDEAS), text = "Herb::Mint"),
            rewrite()
        )

        assertEquals(
            "# Ideas\n\n- Plant mint.\n- [x] Call Ana\n- [ ] Buy seeds\n\n[[Home]]\n\nHerb::Mint\n",
            store.texts[IDEAS]?.replace(DONE_DAY, "")
        )
    }

    @Test
    fun `a note renamed, and whose link a rename updates, is written again under its new name`() = runTest {
        run(
            ActionStep(ActionKind.RENAME, listOf(HOME), title = "Start"),
            ActionStep(ActionKind.RENAME, listOf(IDEAS), title = "Garden"),
            rewrite(GARDEN, "See [[Home]].\n", "- See [[Home]].\n"),
            held = "See [[Home]].\n"
        )

        assertEquals("- See [[Start]].\n", store.texts[GARDEN])
    }

    @Test
    fun `undone, the note is as it was before the plan`() = runTest {
        val done = run(
            ActionStep(ActionKind.MOVE, listOf(IDEAS), target = RelativePath("Archive")),
            rewrite(RelativePath("Archive/Ideas.md"))
        )

        val moved = store.texts[RelativePath("Archive/Ideas.md")]
        fixture.undo(done)
        assertEquals(listOf<String?>(TIDY, BODY), listOf(moved, store.texts[IDEAS]))
    }

    @Test
    fun `a line the person wrote since the card refuses the plan, and nothing of it is done`() = runTest {
        val edited = BODY + "A new line.\n"
        val done = run(ActionStep(ActionKind.ADD_TASK, listOf(IDEAS), text = "Buy seeds"), rewrite(), held = edited)

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.NoteChanged("Ideas")), edited),
            listOf(done, store.texts[IDEAS])
        )
    }

    private fun rewrite(note: RelativePath = IDEAS, from: String = BODY, to: String = TIDY) = ActionStep(
        ActionKind.REWRITE_NOTE,
        listOf(note),
        line = from,
        content = listOf(NoteDraft(note, to))
    )

    private companion object {
        val IDEAS = RelativePath("Ideas.md")
        val HOME = RelativePath("Home.md")
        val GARDEN = RelativePath("Garden.md")
        val DONE_DAY = Regex(" ✅ [\\d-]+")
        const val BODY = "Plant basil.\nOld idea.\n- [ ] Call Ana\n"
        const val TIDY = "# Ideas\n\n- Plant basil.\n- Old idea.\n- [ ] Call Ana\n"
    }
}
