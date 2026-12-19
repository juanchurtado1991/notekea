package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.ChangeQuestions
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A call that is not the change asked is told so, by the reading of the request and no list of verbs: both models set
 * status to tracked on every project for "tag the notes that have a status property with tracked" (the fifth run).
 */
class AskedOtherwiseTest {
    private fun toldOf(kind: ActionKind, vararg asked: AskedChange): Boolean = AskedOtherwise.of(
        kind = kind,
        asked = asked.toSet()
    ) != null

    @Test
    fun `a change that answers none of those asked is told so`() {
        assertEquals(
            expected = List(size = 5) { true },
            actual = listOf(
                toldOf(ActionKind.ADD_TASK, AskedChange.TAG),
                toldOf(ActionKind.ADD_TASK, AskedChange.RENAME),
                toldOf(ActionKind.APPEND_TEXT, AskedChange.ADD_TASK),
                toldOf(ActionKind.SET_PROPERTY, AskedChange.TAG),
                toldOf(ActionKind.COMPLETE_TASK, AskedChange.PROPERTY)
            )
        )
    }

    @Test
    fun `one that answers a change asked, or a request read with none, is left alone`() {
        assertEquals(
            expected = List(size = 6) { false },
            actual = listOf(
                toldOf(ActionKind.ADD_TASK, AskedChange.TAG, AskedChange.ADD_TASK),
                toldOf(ActionKind.ADD_TASK, AskedChange.ADD_TEXT),
                toldOf(ActionKind.ADD_TASK),
                toldOf(ActionKind.SET_PROPERTY, AskedChange.PROPERTY, AskedChange.TAG),
                toldOf(ActionKind.APPEND_TEXT, AskedChange.MOVE),
                toldOf(ActionKind.ADD_TAG, AskedChange.MOVE)
            )
        )
    }

    // Practice 9 (2026-12-18): a task added as asked, then a tag no one asked for was tried on its note.
    @Test
    fun `once the change asked is made, one of another kind is refused, and the rest of those asked are not`() {
        fun besideOf(
            kind: ActionKind,
            made: Set<ActionKind>,
            vararg asked: AskedChange
        ) = AskedOtherwise.besideOf(
            kind = kind,
            asked = asked.toSet(),
            made = made
        ) != null

        val tasked = setOf(ActionKind.ADD_TASK)

        assertEquals(
            expected = listOf(true, true, false, false, false),
            actual = listOf(
                besideOf(ActionKind.ADD_TAG, tasked, AskedChange.ADD_TASK),
                besideOf(ActionKind.SET_PROPERTY, setOf(ActionKind.MOVE), AskedChange.MOVE),
                besideOf(ActionKind.ADD_TAG, tasked, AskedChange.ADD_TASK, AskedChange.TAG),
                besideOf(ActionKind.ADD_TAG, emptySet(), AskedChange.ADD_TASK),
                besideOf(ActionKind.ADD_TAG, tasked)
            )
        )
    }

    // Review of the second batch (2026-12-16): a later message's change brought back those of a card already done.
    @Test
    fun `a change of an earlier message goes on only while its card waits`() = runTest {
        val told = listOf(emptySet(), setOf(ActionKind.APPEND_TEXT)).map { waiting ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(entry(path = "Trip.md")),
                task = "add pack the bags to Trip${PastedText.GOES_ON}and tag it travel",
                openNote = null,
                waiting = waiting,
                reading = Asked(web = "", changes = setOf(AskedChange.TAG))
            )

            val call = ToolCall(
                name = ChangeTools.append.name,
                arguments = mapOf("note" to "Trip", "text" to "Pack the bags")
            )

            "does not ask for that" in ChangeTools
                .append
                .run(call = call, context = context)
                .forModel
        }

        assertEquals(
            expected = listOf(true, false),
            actual = told
        )
    }

    // The review of 2026-12-16: what was asked before and never done was refused each time.
    @Test
    fun `a change of an earlier message never done is asked still`() = runTest {
        val told = listOf(setOf(AskedChange.ADD_TASK), emptySet()).map { earlier ->
            AskedOtherwise.heldOf(
                step = PlannedStep(kind = ActionKind.ADD_TASK, fields = emptyMap()),
                context = ToolContext(
                    vaultPath = VAULT,
                    notes = emptyList(),
                    task = "and tag it travel",
                    openNote = null,
                    reading = Asked(web = "", changes = setOf(AskedChange.TAG), earlier = earlier)
                )
            ) != null
        }

        assertEquals(
            expected = listOf(false, true),
            actual = told
        )
    }

    // "Move it and tag it" with only the move made was told to propose.
    @Test
    fun `a change beside part of what is asked is refused without calling it whole`() {
        val told = listOf(setOf(ActionKind.MOVE), setOf(ActionKind.MOVE, ActionKind.ADD_TAG)).map {
            val said = AskedOtherwise.besideOf(
                kind = ActionKind.LINK_NOTES,
                asked = setOf(AskedChange.MOVE, AskedChange.TAG),
                made = it
            )

            "holds what the task asks" in said.orEmpty()
        }

        assertEquals(
            expected = listOf(false, true),
            actual = told
        )
    }

    // "Pasa lo de A a B y borra A", read as a text to add alone: the words are asked before it is refused for good.
    @Test
    fun `a change the reading left out is made when the words ask for it`() = runTest {
        val trash = requireNotNull(ChangeQuestions.of(kind = ActionKind.TRASH))

        val told = listOf("borra A", "").map { words ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = emptyList(),
                task = "pasa lo de A a B y borra A",
                openNote = null,
                reading = Asked(web = "", changes = setOf(AskedChange.ADD_TEXT)),
                words = SaidWords(trash to listOf(words))
            )

            context.work.change(
                step = PlannedStep(kind = ActionKind.APPEND_TEXT, fields = emptyMap())
            )

            AskedOtherwise.heldOf(
                step = PlannedStep(kind = ActionKind.TRASH, fields = emptyMap()),
                context = context
            ) != null
        }

        assertEquals(
            expected = listOf(false, true),
            actual = told
        )
    }
}
