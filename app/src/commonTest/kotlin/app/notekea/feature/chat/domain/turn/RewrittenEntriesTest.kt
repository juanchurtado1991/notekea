package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FramePrompts
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.TaskFramer
import app.notekea.feature.chat.domain.frame.candidate
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class RewrittenEntriesTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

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
                prompt == FramePrompts.LANGUAGES -> """{"note":"German","request":"German"}"""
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
            listOf((renamed as? AgentStep.Proposed)?.steps?.map { it.kind }, (reworded as? AgentStep.Asked)?.options)
        )
    }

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
            listOf((ends[0] as? AgentStep.Asked)?.options, (ends[1] as? AgentStep.Proposed)?.steps?.map { it.kind })
        )
    }

    private companion object {
        const val REWRITES = "You write a note's text again"
        val UMZUG = RelativePath("Haus/Umzug.md")
        val TASKS = listOf("- [ ] Kisten vom Dachboden holen", "- [ ] Strom ummelden", "- [ ] Schlüssel abgeben")
        val BODY = "# Ziele\n\n${TASKS.joinToString("\n")}"
    }
}
