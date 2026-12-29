package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.ChangeQuestions
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A call that is not the change asked is told so, by the reading of the request and no list of verbs. */
class AskedOtherwiseTest {
    private fun toldOf(kind: ActionKind, vararg asked: AskedChange): Boolean = AskedOtherwise.of(
        kind = kind,
        asked = asked.toSet()
    ) != null

    @Test
    fun `a task is what a reminder asked for is given, and loose text is not`() {
        assertEquals(
            listOf(false, true),
            listOf(ActionKind.ADD_TASK, ActionKind.APPEND_TEXT).map { toldOf(it, AskedChange.REMINDER) }
        )
    }

    @Test
    fun `a change that answers none of those asked is told so`() {
        assertEquals(
            List(5) { true },
            listOf(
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
            List(6) { false },
            listOf(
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
            listOf(true, true, false, false, false),
            listOf(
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
        val told = listOf(emptyList(), listOf(ActionStep(ActionKind.APPEND_TEXT))).map { waiting ->
            val context = ToolContext(
                VAULT,
                listOf(entry("Trip.md")),
                TurnTask("add pack the bags to Trip").goingOn("and tag it travel"),
                null,
                waiting = waiting,
                reading = Asked("", setOf(AskedChange.TAG))
            )

            "does not ask for that" in
                replyOf(ChangeTools.append, context, "note" to "Trip", "text" to "Pack the bags")
        }

        assertEquals(
            listOf(true, false),
            told
        )
    }

    // The review of 2026-12-16: what was asked before and never done was refused each time.
    @Test
    fun `a change of an earlier message never done is asked still`() = runTest {
        val told = listOf(setOf(AskedChange.ADD_TASK), emptySet()).map { earlier ->
            AskedOtherwise.heldOf(
                step = PlannedStep(ActionKind.ADD_TASK, emptyMap()),
                context = ToolContext(
                    VAULT,
                    emptyList(),
                    TurnTask("and tag it travel"),
                    null,
                    reading = Asked("", setOf(AskedChange.TAG), earlier = earlier),
                    words = SaidWords()
                )
            ) != null
        }

        assertEquals(
            listOf(false, true),
            told
        )
    }

    // "Tag Trip travel, and I have to pack the bags" read as a tag alone: the task was refused each time, unasked.
    @Test
    fun `a task the reading left out is added when the words ask for it, and refused when they do not`() = runTest {
        val task = requireNotNull(ChangeQuestions.of(ActionKind.ADD_TASK))

        val added = listOf("I have to pack the bags", "").map { words ->
            val context = ToolContext(
                VAULT,
                listOf(entry("Trip.md")),
                TurnTask("tag Trip travel, and I have to pack the bags"),
                null,
                reading = Asked("", setOf(AskedChange.TAG)),
                words = SaidWords(task to listOf(words))
            )

            List(2) {
                AskedOtherwise.heldOf(PlannedStep(ActionKind.ADD_TASK, emptyMap()), context) == null
            }
        }

        assertEquals(
            listOf(listOf(true, true), listOf(false, false)),
            added
        )
    }

    // "Move it and tag it" with only the move made was told to propose.
    @Test
    fun `a change beside part of what is asked is refused without calling it whole`() {
        val told = listOf(setOf(ActionKind.MOVE), setOf(ActionKind.MOVE, ActionKind.ADD_TAG)).map {
            val said = AskedOtherwise.besideOf(
                ActionKind.LINK_NOTES,
                setOf(AskedChange.MOVE, AskedChange.TAG),
                it
            )

            "holds what the task asks" in said.orEmpty()
        }

        assertEquals(
            listOf(false, true),
            told
        )
    }

    // "Pasa lo de A a B y borra A", read as a text to add alone: the words are asked before it is refused for good.
    @Test
    fun `a change the reading left out is made when the words ask for it`() = runTest {
        val trash = requireNotNull(ChangeQuestions.of(ActionKind.TRASH))

        val told = listOf("borra A", "").map { words ->
            val context = ToolContext(
                VAULT,
                emptyList(),
                TurnTask("pasa lo de A a B y borra A"),
                null,
                reading = Asked("", setOf(AskedChange.ADD_TEXT)),
                words = SaidWords(trash to listOf(words))
            )

            context.work.change(
                PlannedStep(ActionKind.APPEND_TEXT, emptyMap())
            )

            AskedOtherwise.heldOf(
                step = PlannedStep(ActionKind.TRASH, emptyMap()),
                context = context
            ) != null
        }

        assertEquals(
            listOf(false, true),
            told
        )
    }
}
