package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.LoopPrompt
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.reading.OutlineTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.llm.domain.loopTasks
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The one loop with a scripted model, some replies wrong on purpose (an unknown tool, a call cut short, a call made
 * again): the loop feeds the error back and recovers.
 */
class RunTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val lease = RelativePath("Home/Lease.md")
    private val instructions = RelativePath("Notekea/Notekea.md")
    private val office = RelativePath("Work/Lease.md")
    private val notes = listOf(lease, instructions).map { entry(it.value) }

    // The frame a test gives its turn, as the frame's model would say it; none when a test gives none.
    private val frames = mutableListOf<TaskFrame>()

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ASK to listOf(
                    OutlineTool(cache),
                    ReadTool(cache),
                    CalculateTool(),
                    AskUserTool(),
                    AnswerTool()
                ),
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.addTag,
                    ChangeTools.createNote,
                    AskUserTool(),
                    ProposeTool()
                )
            )
        ),
        FrameSource { _, _, _, _, _, _, _, _ -> frames.lastOrNull() }
    )

    private suspend fun run(
        task: String = "how much is the rent a year?",
        notes: List<NoteEntry> = this.notes
    ): List<AgentStep> = runTurn(
        task = TurnTask(task),
        vaultPath = VAULT,
        notes = notes,
        context = ActionContext("2026-11-14", notes = listOf("Home/Lease")),
        openNote = null
    ).toList().filterNot {
        it is AgentStep.Routed
    }

    // The loop's first call, after the router's.
    private fun firstCall(): String = engine
        .generated
        .first { it.isLoopCall() }
        .first()
        .text

    @Test
    fun `it calls a tool, sees what it gave back, and ends on an answer written from what it found`() = runTest {
        store.texts[lease] = "# Lease\n\n## Rent\nThe rent is 950 euros a month."
        store.texts[instructions] = "Answer in one sentence."

        engine.scriptTurn(
            """{"tool":"read","note":"Lease","section":"Rent"}""",
            """{"tool":"calculate","expression":"950 * 12"}""",
            """{"tool":"answer","text":"11,400 euros a year."}"""
        )

        val steps = run()

        assertEquals(
            listOf(
                listOf("read Home/Lease › Rent", "calculate 950 * 12"),
                AgentStep.Finished("The rent is **11,400 euros** a year."),
                true,
                true,
                true
            ),
            listOf(
                steps.filterIsInstance<AgentStep.Moving>().map { "${it.move} ${it.target}" },
                steps.last(),
                "950 euros a month" in engine.loopTasks()[1],
                "calculate: 950 * 12 = 11400" in engine.loopTasks()[2],
                "Answer in one sentence." in firstCall()
            )
        )
    }

    @Test
    fun `an unknown tool and a call cut short are told to the model, which goes on`() = runTest {
        store.texts[lease] = "The rent is 950 euros a month."

        engine.scriptTurn(
            """{"tool":"search_web","query":"rent"}""",
            """{"tool":"read","note":"Lea""",
            """{"tool":"read","note":"Lease"}""",
            """{"tool":"answer","text":"950 euros a month."}"""
        )

        val steps = run()

        assertEquals(
            listOf(true, true, true, 4),
            listOf(
                steps.last() is AgentStep.Finished,
                "No tool \"search_web\"" in engine.loopTasks()[1],
                LoopPrompt.UNREAD in engine.loopTasks()[2],
                engine.loopTasks().size
            )
        )
    }

    @Test
    fun `a call made again is told, and made again twice the next call can only end the turn`() = runTest {
        store.texts[lease] = "The rent is 950 euros a month."
        val read = """{"tool":"read","note":"Lease"}"""
        engine.scriptTurn(read, read, read, """{"tool":"answer","text":"950 euros a month."}""")
        val steps = run()

        // The loop's last call: the question of whether what was found answers comes after it.
        val last = engine
            .options
            .mapNotNull { it.jsonSchema }
            .last { it != FoundAnswerPrompt.HELD_SCHEMA }

        assertEquals(
            listOf(true, true, false, true),
            listOf(
                steps.last() is AgentStep.Finished,
                "again: its result is above" in engine.loopTasks()[2],
                "\"read\"" in last,
                "\"answer\"" in last && "\"ask_user\"" in last
            )
        )
    }

    @Test
    fun `asked back in place of a guess, the turn ends on the question and its answers`() = runTest {
        engine.scriptTurn("""{"tool":"ask_user","question":"Which lease?","options":["The flat's","The office's"]}""")

        assertEquals(
            listOf<AgentStep>(
                AgentStep.Asked(
                    "Which lease?",
                    listOf("The flat's", "The office's")
                )
            ),
            run("summarize the lease")
        )
    }

    @Test
    fun `routed to a kind of work it gets that work's tools and the skill, and its changes end on the card`() =
        runTest {
            engine.scriptTurn(
                """{"tool":"add_tag","notes":["Tacos"],"tag":"home"}""",
                """{"tool":"add_tag","notes":["Lease"],"tag":"home"}""",
                """{"tool":"propose","summary":"$SUMMARY"}""",
                work = "organize",
                skill = "meeting notes"
            )

            val steps = run("tag the lease as home")

            val system = engine
                .generated
                .map { it.first().text }
                .first {
                    "- add_tag" in it
                }

            val proposed = steps.last() as AgentStep.Proposed
            val tagged = listOf(ActionKind.ADD_TAG)

            assertEquals(
                listOf(true, false, true, true, tagged, listOf(lease), SUMMARY),
                listOf(
                    "- add_tag (notes, tag):" in system,
                    "- calculate" in system,
                    "For this kind of work (meeting notes):" in system,
                    "add_tag: not added, no note is named \"Tacos\"" in engine.loopTasks()[1],
                    proposed.steps.map { it.kind },
                    proposed.steps.single().notes,
                    proposed.summary
                )
            )
        }

    @Test
    fun `a tag the task names is used in place of the model's, and the change added shows the proposal so far`() =
        runTest {
            engine.scriptTurn(
                """{"tool":"add_tag","notes":["Lease"],"tag":"home"}""",
                """{"tool":"propose","summary":"$SUMMARY"}""",
                work = "organize"
            )

            val scripted = engine.reply

            engine.reply = { messages ->
                val isTagAsked = "tag: the tag to put" in messages.first().text
                if (isTagAsked) """{"tag":"hogar"}""" else scripted(messages)
            }

            val steps = run("etiqueta el contrato Lease como hogar")

            assertEquals(
                listOf(true, "hogar"),
                listOf(
                    "add_tag: added. The tag is \"hogar\", as the task writes it. The proposal now holds:\n" +
                        "- add_tag, Lease, hogar\n" in engine.loopTasks()[1],
                    (steps.last() as AgentStep.Proposed).steps.single().tag
                )
            )
        }

    @Test
    fun `a change refused twice the same way is not offered next, and a field written none is left out`() = runTest {
        val tacos = """{"tool":"add_tag","notes":["Tacos"],"tag":"home"}"""

        engine.scriptTurn(
            tacos,
            tacos,
            """{"tool":"create_note","title":"Rent","template":"none"}""",
            """{"tool":"propose","summary":"$SUMMARY"}""",
            work = "organize"
        )

        val steps = run("tag Tacos as home and create a note Rent")

        val schemas = engine
            .options
            .mapNotNull { it.jsonSchema }
            .filter {
                "\"propose\"" in it
            }

        assertEquals(
            listOf(true, false, listOf(ActionKind.CREATE_NOTE), null),
            listOf(
                "was refused the same way again" in engine.loopTasks()[2],
                "\"add_tag\"" in schemas[2],
                (steps.last() as AgentStep.Proposed).steps.map { it.kind },
                (steps.last() as AgentStep.Proposed).steps.single().template
            )
        )
    }

    // The final review (2026-12-28): held once, the same call made again went on the card with nothing said of which.
    @Test
    fun `a change to one of two notes of a name is asked about, whatever the count or with no frame`() = runTest {
        val both = listOf(lease, office)
        val open = listOf(FrameCount.ONE, FrameCount.SEVERAL).map { TaskFrame(emptyList(), it, both) }

        val ends = (open + null).map { frame ->
            frames.clear()
            frame?.let { frames += it }

            engine.scriptTurn(
                """{"tool":"add_tag","notes":["Home/Lease"],"tag":"vermietet"}""",
                work = "organize"
            )

            run("markiere Lease mit vermietet", notes + entry(office.value)).last()
        }

        assertEquals(
            List(3) { listOf("Home/Lease", "Work/Lease") },
            ends.map { (it as AgentStep.Asked).options }
        )
    }

    // "All of them" said by the request is proof, and so is the folder of the one it names.
    @Test
    fun `a change to notes of one name the request says goes on with no question`() = runTest {
        val both = listOf(lease, office)

        val cases = listOf(
            "tag both leases as rented" to TaskFrame(both.map { FrameTarget(it) }, FrameCount.SEVERAL, both),
            "tag the home lease as rented" to TaskFrame(emptyList(), FrameCount.ONE, both)
        )

        val ends = cases.map { (task, frame) ->
            frames.clear()
            frames += frame

            engine.scriptTurn(
                """{"tool":"add_tag","notes":["Home/Lease"],"tag":"rented"}""",
                """{"tool":"propose","summary":"$SUMMARY"}""",
                work = "organize"
            )

            run(task, notes + entry(office.value)).last()
        }

        assertEquals(listOf(true, true), ends.map { it is AgentStep.Proposed })
    }

    // Told once that the task means the other, the same call made again was added.
    @Test
    fun `a change to the namesake of the note the request says is never added`() = runTest {
        val other = """{"tool":"add_tag","notes":["Work/Lease"],"tag":"rented"}"""
        val end = """{"tool":"answer","text":"No."}"""
        engine.scriptTurn(other, other, *Array(RunTurnUseCase.MAX_STEPS) { end }, work = "organize")
        val last = run("tag the home lease as rented", notes + entry(office.value)).last()

        assertEquals(
            listOf(false, true),
            listOf(last is AgentStep.Proposed, "The task means Home/Lease" in engine.loopTasks()[1])
        )
    }

    @Test
    fun `a bare name two notes share is told with their paths, to ask the person or to say which`() = runTest {
        store.texts[lease] = "The rent is 950 euros a month."

        val ask = """{"tool":"ask_user","question":"Which lease?","options":["Home/Lease","Work/Lease"]}"""

        engine.scriptTurn("""{"tool":"read","note":"Lease"}""", ask)

        val steps = run(
            "summarize the lease",
            notes + entry(office.value)
        )

        // Reading them would not say which lease "the lease" is: the question is asked at once.
        assertEquals(
            listOf(true, true),
            listOf(
                "(2 notes are named \"Lease\": Home/Lease, Work/Lease." in engine.loopTasks()[1],
                steps.last() is AgentStep.Asked
            )
        )
    }

    @Test
    fun `a bare name of a request of several is told as all of them only when it means each`() = runTest {
        val both = listOf(lease, office)

        val told = listOf(both, listOf(RelativePath("Trip.md"))).map { meant ->
            frames.clear()
            frames += TaskFrame(meant.map { FrameTarget(it) }, FrameCount.SEVERAL, both)
            engine.generated.clear()
            val ends = Array(RunTurnUseCase.MAX_STEPS) { """{"tool":"answer","text":"No."}""" }
            engine.scriptTurn("""{"tool":"read","note":"Lease"}""", *ends)
            run("compare the lease with the trip", notes + entry(office.value))
            "The task means them all" in engine.loopTasks()[1]
        }

        assertEquals(listOf(true, false), told)
    }

    // The web's third run: the 4B appended to "Ideas", which two notes share, 29 times and never ended.
    @Test
    fun `a bare name two notes share asked again counts as made again, and the turn can end`() = runTest {
        val read = """{"tool":"read","note":"Lease"}"""

        val ask = """{"tool":"ask_user","question":"Which lease?","options":["Home/Lease","Work/Lease"]}"""

        engine.scriptTurn(read, read, read, read, ask)

        val steps = run(
            "summarize the lease",
            notes + entry(office.value)
        )

        val last = engine.options
            .filter { it.jsonSchema != null }
            .last()
            .jsonSchema
            .orEmpty()

        assertEquals(
            listOf(true, true, false),
            listOf(
                steps.last() is AgentStep.Asked,
                "again: its result is above. (2 notes are named" in engine.loopTasks()[2],
                "\"read\"" in last
            )
        )
    }

    // The path of a note at the root is its bare name: offered it, the model called it and was told the choice again.
    @Test
    fun `a note at the root that shares its name is named by the path it was offered by`() = runTest {
        val root = RelativePath("Lease.md")
        store.texts[root] = "The rent is 700 euros a month."

        val read = """{"tool":"read","note":"Lease"}"""
        val answer = """{"tool":"answer","text":"The rent is 700 euros a month."}"""

        engine.scriptTurn(read, read, answer)

        run(
            "how much is the lease that is in no folder?",
            notes + entry(root.value)
        )

        val tasks = engine.loopTasks()

        assertEquals(
            listOf(true, false, true, false),
            listOf(
                "(2 notes are named \"Lease\"" in tasks[1],
                "700 euros" in tasks[1],
                "700 euros" in tasks[2],
                "again: its result is above" in tasks[2]
            )
        )
    }

    @Test
    fun `a note at the root the frame says the task means is read at once by its shared name`() = runTest {
        val root = RelativePath("Lease.md")
        store.texts[root] = "The rent is 700 euros a month."
        frames += TaskFrame(listOf(FrameTarget(root)), FrameCount.ONE, listOf(root, lease))

        engine.scriptTurn(
            """{"tool":"read","note":"Lease"}""",
            """{"tool":"answer","text":"The rent is 700 euros a month."}"""
        )

        run("how much is the lease?", notes + entry(root.value))

        assertEquals(true, "700 euros" in engine.loopTasks()[1])
    }

    private companion object {
        const val SUMMARY = "Tags the lease."
    }
}
