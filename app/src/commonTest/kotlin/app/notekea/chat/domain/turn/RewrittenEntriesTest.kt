package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.guards.MarkQuestion
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a note written again changes is known once it is written: only then is it asked which entry was meant. */
class RewrittenEntriesTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    // What the model marks of the tasks; nothing it says is read when empty.
    private var marks = ""

    // How the turn on [request], its thing said by [words], ends when the note is written again as [text]; after the
    // person was asked which entry, and clicked the one [chosen].
    private suspend fun endOf(request: String, words: String, text: String, chosen: String? = null): AgentStep {
        store.texts[UMZUG] = BODY
        val calls = ArrayDeque(listOf("""{"tool":"rewrite_note","note":"Haus/Umzug","text":"$request"}"""))

        engine.reply = { messages ->
            val prompt = messages.first().text

            when {
                prompt.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: """{"tool":"propose","summary":"Ok."}"""
                prompt.startsWith(REWRITES) -> text
                prompt == FramePrompts.COUNT -> """{"count":"one","words":"$words","thing":"item"}"""
                prompt == FramePrompts.PICK -> """{"pick":"N1"}"""
                prompt == MarkQuestion.Things.LINES.instructions -> marks
                else -> RouteReply.of("organize")
            }
        }

        val cache = NoteTextCache(store)
        val framer = TaskFramer(engine, GhostModelJson())
        val note = candidate(UMZUG.value, TASKS, TASKS.associateWith { "Ziele" })

        val asked = TurnTask(request)
        val task = chosen?.let { asked.answered("Which one?", it, TASKS, Chosen(UMZUG, FrameEntry(it, "Ziele"))) }

        return loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeTools.rewriteNote, ProposeTool()))),
            FrameSource { asked, _, _, _, _, _, _, _ -> framer.frameOf(asked, listOf(note), emptyList(), true) }
        )(
            task ?: asked,
            VAULT,
            listOf(entry(UMZUG.value)),
            ActionContext("2026-11-17", notes = listOf("Haus/Umzug")),
            null
        ).toList().last()
    }

    @Test
    fun `a section renamed is shown on the card, and a task said otherwise is asked about`() = runTest {
        val renamed = endOf(
            "nenne im Umzug den Abschnitt Ziele in Zwecke um",
            "den Abschnitt Ziele",
            BODY.replace("Ziele", "Zwecke")
        )

        val reworded = endOf(
            "sag im Umzug die Aufgabe anders",
            "die Aufgabe",
            BODY.replace("Kisten", "Kartons")
        )

        assertEquals(
            listOf(listOf(ActionKind.REWRITE_NOTE), TASKS),
            listOf(
                (renamed as? AgentStep.Proposed)?.steps?.map { it.kind },
                (reworded as? AgentStep.Asked)?.options
            )
        )
    }

    @Test
    fun `an entry written again is not asked about when the model marks it alone`() = runTest {
        marks = """{"1":"yes","2":"no","3":"no"}"""
        val end = endOf("sag im Umzug die Aufgabe anders", "die Aufgabe", BODY.replace("Kisten", "Kartons"))
        assertEquals(listOf(ActionKind.REWRITE_NOTE), (end as? AgentStep.Proposed)?.steps?.map { it.kind })
    }

    // The review of 2026-12-27: what a rewrite added to one of three went to the card unasked, and after a click the
    // finished text was thrown away to ask again.
    @Test
    fun `words added to an entry are asked about, and once one is chosen the card shows whatever changes`() = runTest {
        val request = "vermerk im Umzug, dass die Aufgabe bestätigt ist"
        val confirmed = BODY.replace("ummelden", "ummelden (bestätigt)")
        val both = confirmed.replace("abgeben", "abgeben (bestätigt)")

        val ends = listOf(
            endOf(request, "die Aufgabe", confirmed),
            endOf(request, "die Aufgabe", both, chosen = TASKS[1])
        )

        assertEquals(
            listOf(TASKS, listOf(ActionKind.REWRITE_NOTE)),
            listOf(
                (ends[0] as? AgentStep.Asked)?.options,
                (ends[1] as? AgentStep.Proposed)?.steps?.map { it.kind }
            )
        )
    }

    private companion object {
        const val REWRITES = "You write a note's text again"
        val UMZUG = RelativePath("Haus/Umzug.md")
        val TASKS = listOf("- [ ] Kisten vom Dachboden holen", "- [ ] Strom ummelden", "- [ ] Schlüssel abgeben")
        val BODY = "# Ziele\n\n${TASKS.joinToString("\n")}"
    }
}
