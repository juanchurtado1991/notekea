package app.notekea.chat.domain.turn
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.entriesOf
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.reading.OutlineTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.REVIEW_PROMPT
import app.notekea.core.llm.domain.loopTasks
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The loop's checks before a turn ends: a task that can mean several notes is asked back, and each note of a change to
 * several is marked before the card.
 */
class TurnVerifierTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val lease = RelativePath("Home/Lease.md")
    private val instructions = RelativePath("Notekea/Notekea.md")
    private val notes = listOf(lease, instructions).map { entry(it.value) }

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
                    ReadTool(cache),
                    ChangeTools.addTag,
                    ChangeTools.append,
                    ChangeTools.createNote,
                    AskUserTool(),
                    ProposeTool()
                )
            )
        ),
        FrameSource { _, _, _, _, _, _, _, _ -> frames.lastOrNull() }
    )

    // The frame a test gives its turn, as the frame's model would say it; none when a test gives none.
    private val frames = mutableListOf<TaskFrame>()

    private val lauras = listOf("People/Laura Castro.md", "People/Laura Méndez.md").map {
        RelativePath(it)
    }

    private suspend fun run(
        task: String = "how much is the rent a year?",
        notes: List<NoteEntry> = this.notes
    ): List<AgentStep> = runTurn(
        TurnTask(task),
        VAULT,
        notes,
        ActionContext("2026-11-14", notes = listOf("Home/Lease")),
        null
    ).toList()

    // The 12B's blind pool, seed 10, 2026-11-28: asked to give Begoña's note a phone property, it was held to ask
    // which of the note's entries, though a property is on the note, none of its entries.
    @Test
    fun `entries left open hold back a change written in the note, not one to the note as a whole`() = runTest {
        val laura = RelativePath("People/Laura Castro.md")

        frames += TaskFrame(
            listOf(
                FrameTarget(
                    laura,
                    entriesOf("- Email: laura@example.com", "- Lives in Madrid.")
                )
            ),
            FrameCount.ONE,
            listOf(laura)
        )

        suspend fun ended(task: String, change: String): AgentStep {
            engine.scriptTurn(
                change,
                """{"tool":"propose","summary":"$SUMMARY"}""",
                work = "organize"
            )

            return run(
                task,
                notes + entry(laura.value)
            ).last()
        }

        val tagged = ended(
            "tag Laura's note friend",
            """{"tool":"add_tag","notes":["Laura Castro"],"tag":"friend"}"""
        )

        val written = ended(
            "change Laura's phone to 600 123 987",
            """{"tool":"append","note":"Laura Castro","text":"Phone: 600 123 987"}"""
        )

        assertEquals(
            listOf(true, true),
            listOf(tagged is AgentStep.Proposed, written is AgentStep.Asked)
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: told to ask between two notes with their titles, the model wrote
    // the paths alone, and Personal/Mantenimiento told no one it is the van's.
    @Test
    fun `a question between notes shows each as the frame offered it`() = runTest {
        frames += TaskFrame(
            emptyList(),
            FrameCount.ONE,
            lauras,
            which = "",
            labels = mapOf(lauras[0] to "People/Laura Castro (Book club)")
        )

        val ask =
            """{"tool":"ask_user","question":"Which Laura?","options":["People/Laura Castro","People/Laura Méndez"]}"""

        engine.scriptTurn(ask, ask, work = "organize")

        val asked = run(
            task = "tag the lawyer's note",
            notes = notes + lauras.map { entry(it.value) }
        ).last() as AgentStep.Asked

        assertEquals(
            listOf("People/Laura Castro (Book club)", "People/Laura Méndez"),
            asked.options
        )
    }

    @Test
    fun `a change's question between notes is held once where the task says which, any other is asked`() = runTest {
        val between = """{"tool":"ask_user","question":"Which?","options":["Home/Lease","Notekea/Notekea"]}"""
        val value = """{"tool":"ask_user","question":"Which tag?","options":["home","flat"]}"""

        suspend fun askedOf(isGuessed: Boolean, ask: String): Pair<Boolean, Int> {
            frames += TaskFrame(
                listOf(FrameTarget(lease, isGuessed = isGuessed)),
                FrameCount.ONE,
                listOf(lease, instructions),
                which = ""
            )

            val before = engine.loopTasks().size
            engine.scriptTurn(ask, ask, work = "organize")
            val end = run("tag the lease").last()
            return (end is AgentStep.Asked) to engine.loopTasks().size - before
        }

        assertEquals(
            listOf(true to 2, true to 1, true to 1),
            listOf(
                askedOf(isGuessed = false, ask = between),
                askedOf(isGuessed = true, ask = between),
                askedOf(isGuessed = false, ask = value)
            )
        )
    }

    // The 12B's blind pool, seed 12, 2026-11-29: "add 'buy a school uniform' to my kid's note" asked between the two
    // children, was held to read them first, and then guessed one; reading tells nothing the task does not say.
    @Test
    fun `a question between unread notes is held to read them only when the task says what tells its thing apart`() =
        runTest {
            val kids = listOf("School/Martina.md", "School/Pau.md").map { RelativePath(it) }

            suspend fun held(which: String): Boolean {
                frames += TaskFrame(
                    emptyList(),
                    FrameCount.ONE,
                    kids,
                    which = which
                )

                val ask = """{"tool":"ask_user","question":"Which one?","options":["School/Martina","School/Pau"]}"""

                engine.scriptTurn(
                    ask,
                    ask,
                    ask,
                    ask,
                    work = "organize"
                )

                val before = engine.loopTasks().size

                run(
                    "add a task to my kid's note",
                    notes + kids.map { entry(it.value) }
                )

                return engine.loopTasks().drop(n = before).any {
                    "Not asked yet" in it
                }
            }

            assertEquals(
                listOf(false, true),
                listOf(held(""), held("the one who plays the violin"))
            )
        }

    // An entry left open is asked about by the code, whichever way the turn ends: by a call or by one unread.
    @Test
    fun `a line changed where an entry is open ends in the question between its entries, however the turn ends`() =
        runTest {
            val phones = entriesOf("- Home: 8701-9032", "- Work: 8712-6650")
            val choices = phones.associate { it.line to Chosen(lauras[0], it) }
            val append = """{"tool":"append","note":"Laura Castro","text":"Phone: 600 123 987"}"""

            frames += TaskFrame(listOf(FrameTarget(lauras[0], phones)), FrameCount.ONE, lauras.take(1))

            suspend fun ended(vararg calls: String): AgentStep {
                engine.scriptTurn(*calls, work = "organize")
                return run("change Laura's phone to 600 123 987", notes + entry(lauras[0].value)).last()
            }

            // The model's own question between the entries, as it writes them: clicked, it named no line of the note.
            val which =
                """{"tool":"ask_user","question":"Which phone?","options":["Home: 8701-9032","Work: 8712-6650"]}"""
            val open = """{"tool":"ask_user","question":"Which phone do you mean?"}"""
            val other = """{"tool":"ask_user","question":"From when?","options":["Today","Next month"]}"""

            assertEquals(
                List(5) { AgentStep.Asked("Which one? (en)", choices.keys.toList(), choices = choices) } +
                    AgentStep.Asked("From when?", listOf("Today", "Next month")),
                listOf(
                    ended(append, """{"tool":"propose","summary":"$SUMMARY"}"""),
                    ended(append, "no call", "no call"),
                    ended("no call", "no call"),
                    ended(which),
                    ended(open),
                    ended(other)
                )
            )
        }

    private val books = listOf("4" to "Books/Dune.md", "3" to "Books/Sapiens.md").map { (rating, path) ->
        entry(
            path,
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        "rating",
                        PropertyValue.Number(rating)
                    )
                )
            )
        )
    }

    // The card of a change to both books, each marked as [marks] says.
    private suspend fun cardWith(marks: String): AgentStep.Proposed {
        engine.scriptTurn(
            """{"tool":"add_tag","notes":["Dune","Sapiens"],"tag":"later"}""",
            """{"tool":"propose","summary":"$SUMMARY"}""",
            work = "organize",
            marks = marks
        )

        val steps = run(
            "tag the books I rated 4 with later",
            notes + books
        )

        return steps.last() as AgentStep.Proposed
    }

    // The notes left on that card.
    private suspend fun taggedWith(marks: String): List<String> = cardWith(marks = marks)
        .steps
        .single()
        .notes
        .map { it.nameWithoutExtension }

    // Dev, 2026-11-24: asked to name the notes to drop, the Gemma E4B named those it meant to keep.
    @Test
    fun `each note of a change to several is marked by what it holds, and the ones marked no are left out`() = runTest {
        val tagged = taggedWith("""{"N1":"yes","N2":"no"}""")

        val shown = engine
            .generated
            .single { it.first().text.startsWith(REVIEW_PROMPT) }
            .last()
            .text

        assertEquals(
            listOf(listOf("Dune"), true),
            listOf(tagged, "N1 Dune: rating: 4\nN2 Sapiens: rating: 3" in shown)
        )
    }

    @Test
    fun `marks that say nothing, every note no or a reply cut short, leave the change as it was`() = runTest {
        assertEquals(
            List(2) { listOf("Dune", "Sapiens") },
            listOf(
                taggedWith("""{"N1":"no","N2":"no"}"""),
                taggedWith("""{"N1":"n""")
            )
        )
    }

    // Dev, 2026-11-25: the card's summary, written before the review, named the notes it had taken out.
    @Test
    fun `a card the review took a note out of drops the summary that names it, and any other keeps its own`() =
        runTest {
            assertEquals(
                listOf("", SUMMARY),
                listOf(
                    cardWith("""{"N1":"yes","N2":"no"}""").summary,
                    cardWith("""{"N1":"yes","N2":"yes"}""").summary
                )
            )
        }

    private companion object {
        const val SUMMARY = "Tags the books."
    }
}
