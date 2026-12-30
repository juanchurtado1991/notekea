package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class NotesFromTextTurnTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        Toolsets(mapOf(WorkKind.WRITE to listOf(ChangeTools.notesFromText, ProposeTool())))
    )

    @Test
    fun `a pasted text is proposed as notes written from it, in the folder the call names`() = runTest {
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("write")
                asked.startsWith("You split a text into notes") -> NOTES
                asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> """{"tool":"notes_from_text","folder":"Garden"}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"propose","summary":"Two notes in Garden."}"""
                else -> ""
            }
        }

        val last = runTurn(
            TurnTask("make notes of this in a Garden folder:\n\n$PASTED"),
            VAULT,
            listOf(entry("Home.md")),
            ActionContext("2026-11-27", notes = listOf("Home")),
            null
        ).toList()
            .last()

        val step = (last as AgentStep.Proposed).steps.single()

        assertEquals(
            listOf<Any?>(
                ActionKind.NOTES_FROM_TEXT,
                listOf("garden/garden.md", "garden/Tomatoes.md", "garden/Compost.md")
            ),
            listOf(step.kind, step.content.map { it.path.value })
        )
    }

    private companion object {
        const val PASTED = "Tomatoes want six hours of sun and deep watering twice a week.\n\n" +
            "Compost needs greens and browns in equal parts, turned every two weeks."

        const val NOTES = """{"notes":[{"title":"Tomatoes","text":"Six hours of sun, deep watering twice a week."},""" +
            """{"title":"Compost","text":"Greens and browns in equal parts, turned every two weeks."}]}"""
    }
}
