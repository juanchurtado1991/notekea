package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The loop with the chat's memory: its lines are given to the model, the one that settled the note is shown as a step,
 * and a name the memory settles is not asked back.
 */
class MemoryTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val notes = listOf(
        "People/Laura Castro.md",
        "People/Laura Méndez.md",
        VaultGuide.MEMORY.value
    ).map { entry(it) }

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ASK to listOf(
                    ReadTool(cache),
                    AskUserTool(),
                    AnswerTool()
                )
            )
        ),
        FrameSource { _, _, _, memory, _, _, _, _ ->
            if (memory.isEmpty()) open else settled
        }
    )

    private val lauras = notes.take(n = 2).map { it.file.path }

    // What the frame's model says of "Laura's phone": both Lauras fit, unless its memory says which.
    private val open = TaskFrame(
        lauras.map { FrameTarget(it) },
        FrameCount.ONE,
        lauras
    )

    private val settled = TaskFrame(
        listOf(FrameTarget(lauras.first())),
        FrameCount.ONE,
        lauras,
        reason = FrameReason.MEMORY
    )

    private val memory =
        """
        ## People and names
        - "Laura" is [[Laura Castro]] <!-- 2026-11-15, chat: asked back -->
        - "the garden budget" is [[Garden 2026]]

        ## How I like answers
        - Short, in Spanish
        """.trimIndent()

    // The model answers at once with Laura Castro's phone.
    private fun script() {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("ask")
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    """{"tool":"answer","text":"8712-6650"}"""
                }

                else -> {
                    "Laura's phone is 8712-6650."
                }
            }
        }
    }

    private suspend fun run(): List<AgentStep> = runTurn(
        task = TurnTask("what is Laura's phone?"),
        vaultPath = VAULT,
        notes = notes,
        context = ActionContext(
            "2026-11-15",
            notes = listOf("People/Laura Castro", "People/Laura Méndez")
        ),
        openNote = null
    ).toList().filterNot {
        it is AgentStep.Routed
    }

    @Test
    fun `a name the memory settles is answered, its line alone a step, every line given to the model`() = runTest {
        store.texts[VaultGuide.MEMORY] = memory
        script()

        val steps = run()

        val system = engine
            .generated
            .first { it.isLoopCall() }
            .first()
            .text

        assertEquals(
            listOf(
                AgentStep.Moving(
                    0,
                    MemoryLines.MOVE,
                    "\"Laura\" is [[Laura Castro]]"
                ),
                1,
                true,
                listOf(true, true, true, false)
            ),
            listOf(
                steps.first(),
                steps.count { it is AgentStep.Moving && it.move == MemoryLines.MOVE },
                steps.last() is AgentStep.Finished,
                listOf(
                    "\"Laura\" is [[Laura Castro]]" in system,
                    "\"the garden budget\" is [[Garden 2026]]" in system,
                    "Short, in Spanish" in system,
                    "2026-11-15" in system
                )
            )
        )
    }

    @Test
    fun `without the memory the same task is of each note its name fits`() = runTest {
        script()
        run()

        val system = engine
            .generated
            .first { it.isLoopCall() }
            .first()
            .text

        assertEquals(
            listOf(true, true, true),
            listOf("fit each of:", "People/Laura Castro", "People/Laura Méndez").map { it in system }
        )
    }

    // The loop's eighth run: "my goals" asked back with "Goals 2027 (personal)" and "Goals 2027 (work)".
    @Test
    fun `a name the memory settles is no question the model is offered to ask`() = runTest {
        store.texts[VaultGuide.MEMORY] = memory
        script()

        run()

        assertEquals(
            false,
            engine.options.any { "\"ask_user\"" in it.jsonSchema.orEmpty() }
        )
    }
}
