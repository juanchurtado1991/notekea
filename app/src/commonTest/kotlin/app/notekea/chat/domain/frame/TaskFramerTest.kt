package app.notekea.chat.domain.frame

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * The frame's small questions: the code finds the namesakes a task's words fit and settles them or leaves them
 * for the person to choose; the entries of an item inside a note are marked and counted.
 */
class TaskFramerTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(engine, GhostModelJson())

    private val home = candidate("Home/Budget.md")
    private val work = candidate("Work/Budget.md")

    private val dentist = candidate(
        "Health/Dentist.md",
        listOf("- 12/01 10:00 cleaning", "- 12/09 16:30 filling")
    )

    // Each question's reply, by the prompt that asks it.
    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>,
        isChange: Boolean = true,
        today: String? = null
    ): TaskFrame? = framer.framed(engine, task, candidates, replies, isChange, AskedDays(today))

    private val one = """{"count":"one","words":"the budget","thing":"note"}"""
    private val appointment = """{"count":"one","words":"the appointment","thing":"item"}"""

    @Test
    fun `namesakes nothing tells apart stay open for the person, with no question to the model about them`() = runTest {
        val open = frameOf(
            "what is the total of the budget?",
            listOf(home, work),
            mapOf(FramePrompts.COUNT to one)
        )

        assertEquals(
            listOf(listOf(home.path, work.path), FrameReason.NONE, listOf(FramePrompts.COUNT)),
            listOf(open?.openNotes, open?.reason, engine.generated.map { it.first().text })
        )
    }

    @Test
    fun `of several notes a name fits, the one the chat is on is meant, and with two of them it stays open`() =
        runTest {
            val near = home.copy(isTalkedAbout = true)

            suspend fun framed(candidates: List<FrameCandidates.Candidate>) = frameOf(
                "what is the total of the budget?",
                candidates,
                mapOf(FramePrompts.COUNT to one),
                false
            )

            val settled = framed(listOf(near, work))
            val both = framed(listOf(near, work.copy(isTalkedAbout = true)))

            assertEquals(
                listOf(home.path, FrameReason.TALKED, false, listOf(home.path, work.path)),
                listOf(settled?.meant, settled?.reason, settled?.isGuessed, both?.openNotes)
            )
        }

    // "Plan A" and "Plan B" differ by no word the names are told apart by: only the option chosen settles them.
    @Test
    fun `the option the person chose is the note meant, whatever its name, and an older message's is not`() = runTest {
        val plans = listOf(candidate("Plans/Plan A.md"), candidate("Plans/Plan B.md"))
        val asked = TurnTask("tag my plan as ready").answered("Which one?", "Plans/Plan B")

        suspend fun framed(task: TurnTask) = frameOf(
            task.text,
            plans,
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"my plan","thing":"note"}""")
        )

        assertEquals(
            listOf(plans[1].path, null),
            listOf(
                framed(asked)?.meant,
                framed(asked.goingOn("tag the other plan too"))?.meant
            )
        )
    }

    // Dev, 2026-11-25: "when does Marco go on sabbatical?" was asked between his meeting and his note.
    @Test
    fun `notes of other kinds that share a word are no open set, and the model picks among them`() = runTest {
        val frame = frameOf(
            "when does Marco go on sabbatical?",
            listOf(
                candidate("Meetings/2026-10-28 Marco Brandt.md"),
                candidate("People/Marco Brandt.md")
            ),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"Marco","thing":"note"}""",
                FramePrompts.PICK to """{"pick":"N1"}"""
            ),
            false
        )

        assertEquals(
            listOf(false, "Meetings/2026-10-28 Marco Brandt.md", FrameReason.PICK),
            listOf(frame?.isOpen, frame?.meant?.value, frame?.reason)
        )
    }

    @Test
    fun `the entries of an item are marked, one settled, two open, none the whole note`() = runTest {
        suspend fun marked(marks: String) = frameOf(
            "move the appointment to 11:00",
            listOf(dentist),
            mapOf(
                FramePrompts.COUNT to appointment,
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to marks
            )
        )

        val two = marked("""{"E1":"yes","E2":"yes"}""")
        val single = marked("""{"E1":"no","E2":"yes"}""")
        val none = marked("""{"E1":"no","E2":"no"}""")

        assertEquals(
            listOf(dentist.entries, dentist.entries[1], FrameReason.ENTRY, false),
            listOf(two?.openEntries, single?.entry, single?.reason, none?.isOpen)
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "move my meeting with Ms. Lee" was settled on the one meeting of
    // several the model marked.
    @Test
    fun `an entry marked is open with those that write the same task words, settled by a word of its own`() = runTest {
        val visits = candidate(
            "Health/Visits.md",
            listOf("- 12/01 dentist cleaning", "- 12/09 dentist filling", "- 12/12 haircut")
        )

        suspend fun marked(task: String) = frameOf(
            task,
            listOf(visits),
            mapOf(
                FramePrompts.COUNT to appointment,
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no","E3":"no"}"""
            )
        )

        val shared = marked("move the dentist appointment to 11:00")
        val own = marked("move the dentist cleaning to 11:00")

        assertEquals(
            listOf(visits.entries.take(2), visits.entries[0]),
            listOf(shared?.openEntries, own?.entry)
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "add a task to give Anna back her ladder" gave "a task" as its words
    // and Anna as which, and no set of the two Annas was made.
    @Test
    fun `words that make no set leave the set to what tells the thing apart`() = runTest {
        val berger = candidate("Residents/Anna Berger.md")
        val novak = candidate("Residents/Anna Novak.md")

        val journal = candidate("Journal/2026-11-10.md")

        // A note whose name writes "tasks": a thing to add names no note, so it is no set of one either.
        val secretary = candidate("Log/Secretary tasks.md")

        val frame = frameOf(
            "add a task to give Anna back her ladder",
            listOf(berger, novak, journal, secretary),
            mapOf(
                FramePrompts.COUNT to
                    """{"count":"one","words":"a task","which":"to give Anna back her ladder","thing":"new"}"""
            )
        )

        assertEquals(
            listOf(berger.path, novak.path),
            frame?.openNotes
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "add to yesterday's journal" picked the journal of the day before
    // yesterday, as the frame was never told the day; told it to mark, it took "the appointment" for the next.
    @Test
    fun `the day the request is made on is said to pick a note, never to count or mark`() = runTest {
        frameOf(
            "move the appointment to 11:00",
            listOf(dentist),
            mapOf(
                FramePrompts.COUNT to appointment,
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            ),
            today = "2026-11-11"
        )

        val dated = engine.generated.map { asked ->
            asked.first().text to ("Today: 2026-11-11\nRequest:" in asked.last().text)
        }

        assertEquals(
            listOf(
                FramePrompts.COUNT to false,
                FramePrompts.PICK to true,
                FramePrompts.MARK_ENTRIES to false
            ),
            dated
        )
    }

    // The E4B's blind pool, seed 10, 2026-11-28: every entry of "Contrato maíz" writes maíz, and the one marked was
    // left open with the others.
    @Test
    fun `the words of the note's own name tell none of its entries apart`() = runTest {
        val contract = candidate(
            "Contratos/Contrato maíz.md",
            listOf("- Producto: maíz blanco criollo", "- Solo maíz blanco, seco")
        )

        val frame = frameOf(
            "ponle status firmado al contrato de maíz",
            listOf(contract),
            mapOf(
                FramePrompts.COUNT to appointment,
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            )
        )

        assertEquals(
            contract.entries[0],
            frame?.entry
        )
    }

    // The 12B's blind pool, seed 12, 2026-11-29: "add to Callum's note …" gave office hours as its words, and the
    // one Callum picked was settled of two; seed 13: "Jayden Price's DBQ" is in a lesson's note, not his.
    @Test
    fun `a note picked that a name of the task names is open with the others of its kind it names`() = runTest {
        val baird = candidate("People/Callum Baird.md")
        val reid = candidate("People/Callum Reid.md")
        val tutorials = candidate("Teaching/Callum tutorials.md")

        val all = listOf(baird, reid, tutorials)
        val one = listOf(baird, tutorials)

        suspend fun framed(candidates: List<FrameCandidates.Candidate>, pick: String) = frameOf(
            "add to Callum's note that he came to office hours today",
            candidates,
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"office hours","thing":"new"}""",
                FramePrompts.PICK to """{"pick":"$pick"}"""
            )
        )

        assertEquals(
            listOf(
                listOf(baird.path, reid.path),
                tutorials.path,
                baird.path
            ),
            listOf(
                framed(
                    listOf(baird, reid, tutorials),
                    "N1"
                )?.openNotes,
                framed(
                    listOf(baird, reid, tutorials),
                    "N3"
                )?.meant,
                framed(
                    listOf(baird, tutorials),
                    "N1"
                )?.meant
            )
        )
    }

    // The frame alone, 2026-11-18: "total of our receipted donations" was asked which donation.
    @Test
    fun `a question about an item marks no entry, as it may add them up`() = runTest {
        frameOf(
            "when is the appointment?",
            listOf(dentist),
            mapOf(FramePrompts.COUNT to appointment, FramePrompts.PICK to """{"pick":"N1"}"""),
            false
        )

        assertEquals(
            listOf(FramePrompts.COUNT, FramePrompts.PICK),
            engine.generated.map { it.first().text }
        )
    }

    @Test
    fun `the count is asked without notes, and a question about a note asks no entry`() = runTest {
        frameOf(
            "when is the appointment?",
            listOf(dentist),
            mapOf(FramePrompts.COUNT to one, FramePrompts.PICK to """{"pick":"N1"}""")
        )

        val asked = engine.generated.map { it.first().text }

        assertEquals(
            listOf(false, listOf(FramePrompts.COUNT, FramePrompts.PICK)),
            listOf(
                "Health/Dentist" in engine.generated
                    .first()
                    .last()
                    .text,
                asked
            )
        )
    }

    @Test
    fun `every asks nothing more, a reply cut short is no frame, and nothing shown makes no call`() = runTest {
        val every = frameOf(
            "tag my recipes",
            listOf(home),
            mapOf(FramePrompts.COUNT to """{"count":"every","words":"my recipes","thing":"note"}""")
        )

        val calls = engine.generated.size

        val cut = frameOf(
            "tag it",
            listOf(home),
            mapOf(FramePrompts.COUNT to """{"count":"o""")
        )

        val before = engine.generated.size

        val nothing = framer.frameOf(
            "hello",
            emptyList(),
            emptyList()
        )

        assertEquals(
            listOf(true, 1, null, null, before),
            listOf(every?.isSeveral, calls, cut, nothing, engine.generated.size)
        )
    }

    // Held-out 20, batch 12 (2026-12-12): a note the model picked stays its guess when its entries are then settled,
    // so the turn is not held to it; a note the task's words name is no guess.
    @Test
    fun `a picked note is a guess through its entries, a named one is not`() = runTest {
        val replies = mapOf(
            FramePrompts.PICK to """{"pick":"N1"}""",
            FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"yes"}"""
        )

        val picked = frameOf(
            "move the appointment to 11:00",
            listOf(dentist, home),
            replies + (FramePrompts.COUNT to appointment)
        )

        val named = frameOf(
            "move the dentist appointment to 11:00",
            listOf(dentist, home),
            replies + (
                FramePrompts.COUNT to """{"count":"one","words":"the dentist appointment","thing":"item"}"""
            )
        )

        assertEquals(
            listOf(FrameReason.ENTRY, true, FrameReason.ENTRY, false),
            listOf(picked?.reason, picked?.isGuessed, named?.reason, named?.isGuessed)
        )
    }
}
