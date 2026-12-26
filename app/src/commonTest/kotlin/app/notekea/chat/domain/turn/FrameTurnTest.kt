package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameInputs
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeLineTool
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.reading.OutlineTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The loop held to its frame, whatever the task's words: an open frame is asked at once, a settled one is not, and a
 * task about several is answered only once each note is read; no word list decides.
 */
class FrameTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val home = RelativePath("Home/Budget.md")
    private val work = RelativePath("Work/Budget.md")

    private fun runTurn(frame: TaskFrame) = loopTurn(
        engine,
        cache,
        Toolsets(WORKS.associateWith { listOf(ReadTool(cache), AskUserTool(), AnswerTool()) }),
        FrameSource { _, _, _, _, _, _, _, _ -> frame }
    )

    // The model's first call is [first]; once the loop has told it anything, its next one is [then].
    private fun script(first: String, then: String, work: String = "ask") {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of(work)
                asked.startsWith(LOOP_PROMPT) && "(Not" in messages.last().text -> then
                asked.startsWith(LOOP_PROMPT) -> first
                else -> "The total is 900."
            }
        }
    }

    private suspend fun run(
        frame: TaskFrame,
        task: TurnTask = TurnTask("what is the total of the budget?"),
        language: String? = null
    ): List<AgentStep> = runTurn(frame = frame)(
        task,
        VAULT,
        listOf(entry(home.value), entry(work.value)),
        ActionContext(
            "2026-11-17",
            notes = listOf("Home/Budget", "Work/Budget"),
            language = language
        ),
        null
    ).toList()

    private fun frameOf(count: FrameCount, notes: List<RelativePath>) = TaskFrame(
        notes.map { FrameTarget(it) },
        count,
        listOf(home, work)
    )

    @Test
    fun `an open frame is asked at once, in the request's language, with its notes and no step of the model`() =
        runTest {
            engine.reply = { RouteReply.of("organize") }

            val open = frameOf(FrameCount.ONE, listOf(home, work)).copy(words = "the budget")
            val end = run(open, TurnTask("tag the budget"), "Spanish").last()

            assertEquals(
                listOf(
                    AgentStep.Asked(
                        "Which one? (es)",
                        listOf("Home/Budget", "Work/Budget"),
                        Remembering("the budget", listOf(home, work)),
                        mapOf("Home/Budget" to Chosen(home), "Work/Budget" to Chosen(work))
                    ),
                    0
                ),
                listOf(end, engine.generated.count { it.isLoopCall() })
            )
        }

    // The review of 2026-12-26: "open the budget" is no change and no question, and opened either of the two.
    @Test
    fun `what the app is asked to do with one of several notes asks which`() = runTest {
        script(ANSWER, ANSWER, "app")
        val ends = listOf(listOf(home, work), listOf(work)).map { run(frameOf(FrameCount.ONE, it), OPEN).last() }

        assertEquals(listOf(true, false), ends.map { it is AgentStep.Asked })
    }

    // The first measurement, 2026-12-26: four questions were asked back before a note was read. Nothing is at risk.
    @Test
    fun `a question that fits several notes reads each and answers, with nothing asked`() = runTest {
        script(ASK, ANSWER)

        val end = run(frameOf(FrameCount.ONE, listOf(home, work))).last()
        val loop = engine.generated.filter { it.isLoopCall() }

        assertEquals(
            listOf(true, true, true),
            listOf(
                end is AgentStep.Finished,
                "fit each of: Home/Budget, Work/Budget. Read them all" in loop.first().first().text,
                loop.any { call -> call.any { "you have not read Home/Budget, Work/Budget" in it.text } }
            )
        )
    }

    // The whole way of a choice, with the real framer: the question, the option clicked, the request going on with it.
    @Test
    fun `the note chosen is the one the earlier request goes on with`() = runTest {
        val framer = TaskFramer(engine, GhostModelJson())

        val frames = FrameSource { task, _, notes, memory, isChange, near, _, today ->
            val inputs = FrameInputs(task, emptyList(), near, memory, isChange, today, near)
            FrameInputs.frameOf(framer, inputs, notes) { emptyMap() }
        }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked == FramePrompts.COUNT -> """{"count":"one","words":"my plan","which":"","thing":"note"}"""
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> ANSWER
                else -> "Ready."
            }
        }

        suspend fun end(task: TurnTask) = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ORGANIZE to listOf(AskUserTool(), AnswerTool()))),
            frames
        )(
            task,
            VAULT,
            listOf(entry("Plans/Plan A.md"), entry("Plans/Plan B.md")),
            ActionContext("2026-11-17"),
            null
        ).toList().last()

        val task = TurnTask("tag my plan as ready")
        val asked = end(task) as AgentStep.Asked
        val (option, chosen) = asked.choices.entries.last()
        val answered = end(task.answered(asked.question, option, asked.options, chosen))
        val system = engine.generated
            .first { it.isLoopCall() }
            .first()
            .text

        assertEquals(
            listOf(listOf("Plans/Plan A", "Plans/Plan B"), true, true),
            listOf(asked.options, answered is AgentStep.Finished, "The task means Plans/Plan B." in system)
        )
    }

    // What the model asks between places of one line is kept with its place, though the frame was not of that line.
    @Test
    fun `the places of a repeated line are asked with what each stands for`() = runTest {
        assertEquals(
            listOf("Montag", "Freitag").associate { day ->
                "Laune: gut ($day)" to Chosen(home, FrameEntry("Laune: gut", day))
            },
            placesAsked("# Montag\nLaune: gut\n\n# Freitag\nLaune: gut", CHANGE, ASK_PLACE)
        )
    }

    @Test
    fun `two lines told apart by their dates alone stand each for its own`() = runTest {
        val lines = listOf("- [ ] Gießen 📅 2026-12-26", "- [ ] Gießen 📅 2027-01-02")
        val options = lines.joinToString { "\"$it (Haus)\"" }

        assertEquals(
            lines.associate { "$it (Haus)" to Chosen(home, FrameEntry(it, "Haus")) },
            placesAsked(
                "# Haus\n${lines.joinToString("\n")}",
                """{"tool":"change_line","note":"Home/Budget","line":"Gießen","text":"Gießen am Abend"}""",
                """{"tool":"ask_user","question":"Welche?","options":[$options]}"""
            )
        )
    }

    // The fifth review, 2026-12-26: "- [ ] Call mom", the family's, stood for the dated one above the first heading.
    @Test
    fun `an option written as a line is that one, not another that reads the same`() = runTest {
        assertEquals(
            mapOf("- [ ] Call mom" to Chosen(home, FrameEntry("- [ ] Call mom", "Family"))),
            callsAsked("- [ ] Call mom 📅 2026-12-30\n\n# Family\n- [ ] Call mom")
        )
    }

    @Test
    fun `an option that reads like two lines and is written as neither stands for none`() = runTest {
        assertEquals(
            emptyMap(),
            callsAsked("- [ ] Call mom 📅 2026-12-30\n\n# Family\n- [ ] Call mom 📅 2027-01-02")
        )
    }

    private suspend fun callsAsked(text: String): Map<String, Chosen>? = placesAsked(
        text,
        """{"tool":"change_line","note":"Home/Budget","line":"Call mom","text":"Call mom at 9"}""",
        """{"tool":"ask_user","question":"Which?","options":["- [ ] Call mom","Another"]}"""
    )

    // What each option stands for when, the budget written as [text], the model calls [change] and then [ask].
    private suspend fun placesAsked(text: String, change: String, ask: String): Map<String, Chosen>? {
        store.texts[home] = text
        val calls = ArrayDeque(listOf(change))

        engine.reply = { messages ->
            val asked = messages.first().text
            val isStep = asked.startsWith(LOOP_PROMPT)
            if (isStep) calls.removeFirstOrNull() ?: ask else RouteReply.of("organize")
        }

        val tools = listOf(ChangeLineTool(cache), AskUserTool(), ProposeTool())
        val frame = frameOf(FrameCount.ONE, listOf(home))

        val end = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ORGANIZE to tools)),
            FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask("ändere die Laune im Budget zu schlecht"),
            VAULT,
            listOf(entry(home.value), entry(work.value)),
            ActionContext("2026-11-17", notes = listOf("Home/Budget", "Work/Budget")),
            null
        ).toList().last()

        return (end as? AgentStep.Asked)?.choices
    }

    // The sixth review, 2026-12-26: which rent was asked, with one of the two paid.
    @Test
    fun `a task to mark done is the one still to do, and any other change asks which line`() = runTest {
        val rents = listOf("- [x] Pay rent 📅 2026-11-01", "- [ ] Pay rent 📅 2026-12-01")
        store.texts[home] = rents.joinToString("\n")
        val frame = TaskFrame(listOf(FrameTarget(home, rents.map { FrameEntry(it) })), FrameCount.ONE, listOf(home))

        val ends = listOf(AskedChange.FINISH_TASK, AskedChange.EDIT_TEXT).map { change ->
            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    ReadingReply.ASKED in asked -> ReadingReply.of(change)
                    asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                    asked.startsWith(LOOP_PROMPT) -> """{"tool":"ask_user","question":"Which?","options":[]}"""
                    else -> "Done."
                }
            }

            (runOrganize(frame) as? AgentStep.Asked)?.options.orEmpty()
        }

        assertEquals(listOf(emptyList(), rents), ends)
    }

    // The end of a turn on [task] that moves [lines] of the work note, when the frame took the home one for it: the
    // lines asked about, none when the card is shown.
    private suspend fun endElsewhere(
        task: TurnTask,
        words: String,
        lines: List<String> = VISITS.take(1),
        count: FrameCount = FrameCount.ONE
    ): List<String> {
        store.texts[home] = "- Loyer 900\n- Eau 40"
        store.texts[work] = (VISITS + OTHERS).joinToString("\n")

        val calls = ArrayDeque(
            lines.map { """{"tool":"change_line","note":"Work/Budget","line":"$it","text":"$it, plus tard"}""" }
        )

        engine.reply = { messages ->
            val isStep = messages.first().text.startsWith(LOOP_PROMPT)
            if (isStep) calls.removeFirstOrNull() ?: PROPOSE else RouteReply.of("organize")
        }

        val frame = TaskFrame(listOf(FrameTarget(home)), count, listOf(home), words, isOfLine = true)

        val end = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeLineTool(cache), ProposeTool()))),
            FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            task,
            VAULT,
            listOf(entry(home.value), entry(work.value)),
            ActionContext("2026-11-17", notes = listOf("Home/Budget", "Work/Budget")),
            null
        ).toList().last()

        assertEquals(true, end is AgentStep.Asked || end is AgentStep.Proposed)
        return (end as? AgentStep.Asked)?.options.orEmpty()
    }

    // The second measurement, 2026-12-26: one of three visits was moved in the calendar, the frame being of a client.
    @Test
    fun `a line changed in a note the frame is not of is asked about among the lines of that note`() = runTest {
        val visit = TurnTask("décale la visite de Karim d'une heure")
        val first = Chosen(work, FrameEntry(VISITS[0]))

        assertEquals(
            listOf(VISITS, emptyList(), emptyList(), emptyList(), emptyList()),
            listOf(
                endElsewhere(visit, KARIM),
                endElsewhere(TurnTask("décale le dentiste d'une heure"), "le dentiste", OTHERS.take(1)),
                endElsewhere(visit, KARIM, count = FrameCount.EVERY),
                endElsewhere(visit.answered("Which one?", VISITS[0], VISITS, first), KARIM),
                endElsewhere(visit.answered("Which one?", "la première", VISITS), KARIM)
            )
        )
    }

    // The review of 2026-12-27: the same line was asked about again when the options were others, or a question came
    // after; and a second line in doubt went to the card beside one answered.
    @Test
    fun `a line answered about in words is not asked again, and another in doubt is`() = runTest {
        val visit = TurnTask("décale la visite de Karim d'une heure")
        val eau = Chosen(home, FrameEntry("- Eau 40"))
        val answered = visit.answered("Which one?", "la première", VISITS)
        val clicked = answered.answered("Which one?", "- Eau 40", listOf("- Eau 40", "- Loyer 900"), eau)

        assertEquals(
            listOf(emptyList(), emptyList(), emptyList(), VISITS + OTHERS),
            listOf(
                endElsewhere(visit.answered("Which one?", "la première, pas le dentiste", VISITS), KARIM),
                endElsewhere(clicked, KARIM),
                endElsewhere(visit.answered("Which one?", "celle de dix heures", VISITS + OTHERS), KARIM),
                endElsewhere(answered, KARIM, listOf(VISITS[0], OTHERS[1]))
            )
        )
    }

    private suspend fun runOrganize(frame: TaskFrame): AgentStep = loopTurn(
        engine,
        cache,
        Toolsets(mapOf(WorkKind.ORGANIZE to listOf(AskUserTool(), ProposeTool()))),
        FrameSource { _, _, _, _, _, _, _, _ -> frame }
    )(
        TurnTask("mark pay rent done"),
        VAULT,
        listOf(entry(home.value)),
        ActionContext("2026-11-17", notes = listOf("Home/Budget")),
        null
    ).toList().last()

    // "The second" names neither: asked again in the same words, the person could only click.
    @Test
    fun `a choice answered in words is not asked again, and the model reads what was offered`() = runTest {
        script(ANSWER, ANSWER, "organize")

        val options = listOf("Home/Budget", "Work/Budget")
        val asked = TurnTask("tag the budget").answered("Which one?", "the second", options)
        val end = run(frameOf(FrameCount.ONE, listOf(home, work)), asked).last()

        val system = engine.generated
            .first { it.isLoopCall() }
            .first()
            .text

        assertEquals(
            listOf(false, true),
            listOf(end is AgentStep.Asked, "in this order: Home/Budget; Work/Budget" in system)
        )
    }

    @Test
    fun `a choice answered in words is not asked again by the model either`() = runTest {
        script(ASK, ANSWER, "organize")

        val options = listOf("Home/Budget", "Work/Budget")
        val asked = TurnTask("tag the budget").answered("Which one?", "the second", options)

        assertEquals(
            false,
            run(frameOf(FrameCount.ONE, listOf(home, work)), asked).last() is AgentStep.Asked
        )
    }

    @Test
    fun `a question where the frame says which note is held once, and the turn answers`() = runTest {
        script(ASK, ANSWER)

        val end = run(frameOf(FrameCount.ONE, listOf(work))).last()

        assertEquals(
            true,
            end is AgentStep.Finished
        )
    }

    // Dev, 2026-11-25: asked back of a question nothing left open, the Gemma E4B was right 0 times of 33.
    @Test
    fun `a question nothing left open is never asked back, and ask_user is no longer offered`() = runTest {
        script(ASK, ASK)

        val end = run(frameOf(FrameCount.ONE, listOf(work))).last()

        val offered = engine
            .options
            .drop(n = 1)
            .mapNotNull { it.jsonSchema }
            .filter {
                "\"answer\"" in it
            }

        assertEquals(
            listOf(false, false),
            listOf(
                end is AgentStep.Asked,
                offered.drop(n = 1).any {
                    "ask_user" in it
                }
            )
        )
    }

    @Test
    fun `an answer about several notes with one unread is held, and the loop is told which`() = runTest {
        script(ANSWER, ANSWER)

        run(frameOf(FrameCount.SEVERAL, listOf(home, work)))

        assertEquals(
            true,
            engine.generated.any { call ->
                call.any {
                    "you have not read Home/Budget" in it.text
                }
            }
        )
    }

    // Third suite 26 (2026-12-12): "summarize all my book notes" answered Dune from its headings alone, "a book in the
    // collection". An outline shows headings, not what a note says: the one read is no outline, and is not named.
    @Test
    fun `an answer about every note with one only outlined is held, and the loop is told to read it`() = runTest {
        store.texts[home] = "# Budget\n\n## Rent\n\nRent is 900."
        store.texts[work] = "# Budget\n\nLaptop 1200."

        val calls = ArrayDeque(
            listOf(
                """{"tool":"outline","note":"Home/Budget"}""",
                """{"tool":"read","note":"Work/Budget"}""",
                ANSWER
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: ANSWER
                else -> "The total is 900."
            }
        }

        loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                mapOf(
                    WorkKind.ASK to listOf(
                        OutlineTool(cache),
                        ReadTool(cache),
                        AnswerTool()
                    )
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _, _ ->
                frameOf(FrameCount.EVERY, emptyList())
            }
        )(
            TurnTask("summarize all my budgets"),
            VAULT,
            listOf(entry(home.value), entry(work.value)),
            ActionContext(
                "2026-11-17",
                notes = listOf("Home/Budget", "Work/Budget")
            ),
            null
        ).toList()

        val told = engine
            .generated
            .flatten()
            .map { it.text }
            .filter {
                "(Not done" in it
            }.map { it.substringAfter(delimiter = "(Not done").substringBefore(")") }

        assertEquals(
            listOf(true, false),
            listOf(
                told.any {
                    "you only outlined Home/Budget:" in it
                },
                told.any {
                    "outlined Work/Budget" in it || "Home/Budget, Work/Budget" in it
                }
            )
        )
    }

    private companion object {
        val OPEN = TurnTask("open the budget")
        val VISITS = listOf("- 10:00 Visite chez Karim", "- 12:00 Visite chez Karim")
        val OTHERS = listOf("- 15:00 Dentiste", "- 16:00 Banque")
        const val KARIM = "la visite de Karim"
        const val PROPOSE = """{"tool":"propose","summary":"Visite décalée."}"""
        val WORKS = listOf(WorkKind.ASK, WorkKind.ORGANIZE, WorkKind.APP)
        const val CHANGE =
            """{"tool":"change_line","note":"Home/Budget","line":"Laune: gut","text":"Laune: schlecht"}"""
        const val ASK_PLACE = """{"tool":"ask_user","question":"Welche?","options":""" +
            """["Laune: gut (Montag)","Laune: gut (Freitag)"]}"""
        const val ANSWER = """{"tool":"answer","text":"The total is 900."}"""
        const val ASK = """{"tool":"ask_user","question":"Which budget?","options":["Home/Budget","Work/Budget"]}"""
    }
}
