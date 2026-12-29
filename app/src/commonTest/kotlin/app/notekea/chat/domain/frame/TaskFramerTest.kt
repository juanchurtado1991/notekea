package app.notekea.chat.domain.frame

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The frame's small questions: the code finds the namesakes a task's words fit and settles them or leaves them
 * for the person to choose; the same for the entries of an item inside a note.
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
    ): TaskFrame? = frameOf(TurnTask(task), candidates, replies, isChange, today)

    private suspend fun frameOf(
        task: TurnTask,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>,
        isChange: Boolean = true,
        today: String? = null
    ): TaskFrame? = framer.framed(engine, task, candidates, replies, isChange, today)

    // [note], or one [entry] of it, chosen when the chat asked back which one [this] means.
    private fun TurnTask.chose(note: FrameCandidates.Candidate, entry: FrameEntry? = null): TurnTask =
        answered("Which one?", entry?.line ?: note.path.bare(), chosen = Chosen(note.path, entry))

    private val one = """{"count":"one","words":"the budget","thing":"note"}"""
    private val appointment = """{"count":"one","words":"the appointment","thing":"item"}"""

    @Test
    fun `namesakes nothing tells apart stay open for the person, the model not asked which`() = runTest {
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

    // The model said which of the two "la receta de lasaña" is, and its pick was taken as if the person had said it.
    @Test
    fun `rivals the task tells apart only by another form of a folder are the person's to choose`() = runTest {
        val lasagna = listOf(candidate("Compras/Lasaña.md"), candidate("Recetas/Lasaña.md"))

        val frame = frameOf(
            "etiqueta la receta de lasaña",
            lasagna,
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"la receta de lasaña","thing":"note"}""")
        )

        assertEquals(lasagna.map { it.path }, frame?.openNotes)
    }

    // "the garden budget" asked with "my" was asked again, though the person had said which it is.
    @Test
    fun `a name of the memory said with other small words settles its note, in any language, and no other name does`() =
        runTest {
            val memory = listOf(
                MemoryLine(MemorySection.PEOPLE, "\"the budget\" is [[Home/Budget]]", null),
                MemoryLine(MemorySection.PEOPLE, "\"das Budget\" ist [[Work/Budget]]", null),
                MemoryLine(MemorySection.PEOPLE, "\"the garden\" is [[Plants]]", null)
            )

            suspend fun framed(task: String, words: String, name: String) = framer.framed(
                engine,
                TurnTask(task),
                listOf(home, work),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""",
                    FramePrompts.NAMED to name
                ),
                memory = memory
            )

            val mine = framed("add 40 to my budget", "my budget", """{"name":"1"}""")
            val ours = framed("setz 40 in unser Budget", "unser Budget", """{"name":"2"}""")
            val trip = framed("add 40 to the trip budget", "the trip budget", """{"name":"none"}""")
            val unread = framed("add 40 to my budget", "my budget", "")
            val asked = engine.generated.last { it.first().text == FramePrompts.NAMED }

            assertEquals(
                listOf(
                    home.path to FrameReason.MEMORY,
                    work.path to FrameReason.MEMORY,
                    null to FrameReason.NONE,
                    null to FrameReason.NONE
                ),
                listOf(mine, ours, trip, unread).map { it?.meant to it?.reason }
            )

            assertEquals(
                "Names:\n1: \"the budget\"\n2: \"das Budget\"\n\nRequest: add 40 to my budget",
                asked.last().text
            )
        }

    // The name was asked about before the note open, and of "the other budget" too, which it does not say.
    @Test
    fun `a name of the memory is asked about only when no note is open and nothing tells the thing apart`() = runTest {
        val memory = listOf(MemoryLine(MemorySection.PEOPLE, "\"the budget\" is [[Home/Budget]]", null))
        val near = work.copy(isTalkedAbout = true)

        suspend fun framed(candidates: List<FrameCandidates.Candidate>, which: String) = framer.framed(
            engine,
            TurnTask("add 40 to $which my budget"),
            candidates,
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"my budget","which":"$which","thing":"note"}""",
                FramePrompts.NAMED to """{"name":"1"}"""
            ),
            memory = memory
        )

        assertEquals(
            listOf(home.path to FrameReason.MEMORY, work.path to FrameReason.TALKED, null to FrameReason.NONE),
            listOf(
                framed(listOf(home, work), ""),
                framed(listOf(home, near), ""),
                framed(listOf(home, near), "that of")
            ).map { it?.meant to it?.reason }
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

    @Test
    fun `the note the chat is on is not the one a task tells apart by something else`() = runTest {
        val open = frameOf(
            "tag the other budget too",
            listOf(home.copy(isTalkedAbout = true), work),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"budget","which":"the other","thing":"note"}""")
        )

        assertEquals(listOf(home.path, work.path), open?.openNotes)
    }

    // "Plan A" and "Plan B" differ by no word the names are told apart by: only the option chosen settles them.
    @Test
    fun `the option the person chose is the note meant, whatever its name, and an older message's is not`() = runTest {
        val plans = listOf(candidate("Plans/Plan A.md"), candidate("Plans/Plan B.md"))
        val asked = TurnTask("tag my plan as ready").chose(plans[1])

        suspend fun framed(task: TurnTask, which: String = "") = frameOf(
            task,
            plans,
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"my plan","which":"$which","thing":"note"}""")
        )

        assertEquals(
            listOf(plans[1].path, null),
            listOf(
                framed(asked)?.meant,
                framed(asked.goingOn("tag the other plan too"), "the other")?.meant
            )
        )
    }

    // Asked which budget in a task of several notes, the answer left the task with that one alone.
    @Test
    fun `the note chosen in a task of several leaves the others to find`() = runTest {
        val counted = """{"count":"several","words":"das Budget und den Mietvertrag","thing":"note"}"""

        val task = TurnTask("markiere das Budget und den Mietvertrag als bezahlt")

        val frames = listOf(null, FrameEntry("- Miete 900")).map { entry ->
            frameOf(task.chose(home, entry), listOf(home, work), mapOf(FramePrompts.COUNT to counted))
        }

        // A line chosen is the one the message is of.
        assertEquals(
            listOf(FrameCount.SEVERAL to emptyList(), FrameCount.ONE to listOf(home.path)),
            frames.map { it?.count to it?.notes.orEmpty() }
        )
    }

    // "Home" of the answer before settled the budget of a message that asks for another.
    @Test
    fun `a message that goes on names its note itself, whatever the one before it named`() = runTest {
        val home = home.copy(isTalkedAbout = true)
        val asked = TurnTask("what is the total of the budget?").chose(home)

        suspend fun framed(message: String, words: String, which: String) = frameOf(
            asked.goingOn(message),
            listOf(home, work),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"$words","which":"$which","thing":"note"}"""),
            false
        )

        assertEquals(
            listOf(work.path, listOf(home.path, work.path), home.path),
            listOf(
                framed("and of the work budget?", "the work budget", "")?.meant,
                framed("and of the other budget?", "budget", "the other")?.openNotes,
                framed("and without the rent?", "the budget", "")?.meant
            )
        )
    }

    @Test
    fun `yesterday's meeting is the one its name dates, with no question`() = runTest {
        val meetings = listOf("Meetings/2026-12-21 Meeting.md", "Meetings/2026-12-22 Meeting.md").map { candidate(it) }

        val frame = frameOf(
            "what did we decide in yesterday's meeting?",
            meetings,
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"yesterday's meeting","thing":"note"}"""),
            false,
            "2026-12-23"
        )

        assertEquals(listOf(meetings[1].path, false), listOf(frame?.meant, frame?.isGuessed))
    }

    // Of more than six, no set was made, and the model picked one of them.
    @Test
    fun `however many notes the words fit, they are the person's to choose from`() = runTest {
        val classes = (1..9).map { candidate("Classes/Piano class $it.md") }

        val frame = frameOf(
            "what did I practise in the piano class?",
            classes,
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"the piano class","thing":"note"}""",
                FramePrompts.PICK to """{"pick":"N1"}"""
            ),
            false
        )

        assertEquals(classes.map { it.path }, frame?.openNotes)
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
    fun `the entries of an item the thing's words name are the person's to choose, with no call for it`() = runTest {
        suspend fun named(thing: String) = frameOf(
            "move $thing to 11:00",
            listOf(dentist),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"$thing","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        val two = named("the dentist appointment")
        val single = named("the dentist filling")
        val none = named("the appointment")

        assertEquals(
            listOf(dentist.entries, dentist.entries[1], dentist.entries, dentist.path),
            listOf(two?.openEntries, single?.entry, none?.openEntries, none?.meant)
        )

        assertEquals(
            setOf(FramePrompts.COUNT, FramePrompts.CALLED, FramePrompts.PICK),
            engine.generated.map { it.first().text }.toSet()
        )
    }

    @Test
    fun `the entry the person chose is meant, whatever the thing is said to be`() = runTest {
        val frame = frameOf(
            TurnTask("move the dentist appointment to 11:00").chose(dentist, dentist.entries[1]),
            listOf(dentist),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"the dentist appointment","thing":"note"}""")
        )

        assertEquals(dentist.entries[1], frame?.entry)
    }

    // The review of 2026-12-29: the list chosen for the first item was what the whole request meant.
    @Test
    fun `what is chosen for one of several items is not what the request means`() = runTest {
        val task = TurnTask("add nails and paint to the dentist note")

        val frames = listOf(null, "nails").map { item ->
            val chosen = Chosen(dentist.path, dentist.entries[1], item)

            frameOf(
                task.answered("Which one?", dentist.entries[1].line, chosen = chosen),
                listOf(dentist),
                mapOf(FramePrompts.COUNT to """{"count":"one","words":"the dentist note","thing":"note"}""")
            )
        }

        assertEquals(
            listOf(dentist.path to dentist.entries[1], dentist.path to null),
            frames.map { it?.meant to it?.entry }
        )
    }

    // Alike is not the same word: Luisa's note was taken for the one of Luis, chosen before, and no one was asked.
    @Test
    fun `a name alike the one of the choice before is another's, and is asked about, in any language`() = runTest {
        val visits = listOf(candidate("People/Luis Mora.md"), candidate("People/Luisa Gil.md"))
        val calls = listOf(candidate("Leute/Paul Weber.md"), candidate("Leute/Paula Krug.md"))

        suspend fun framed(people: List<FrameCandidates.Candidate>, first: String, then: String, words: String) =
            frameOf(
                TurnTask(first).chose(people.first()).goingOn(then),
                people,
                mapOf(FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""")
            )

        assertEquals(
            listOf(visits.map { it.path }, calls.map { it.path }, visits.first().path),
            listOf(
                framed(visits, "tag Luis's note", "and Luisa's note too", "Luisa's note")?.openNotes,
                framed(calls, "markier Pauls Notiz", "und Paulas Notiz auch", "Paulas Notiz")?.openNotes,
                framed(visits, "tag Luis's note", "and rename Luis's note", "Luis's note")?.meant
            )
        )
    }

    @Test
    fun `the word for a note counts where the names of notes write it, in any language`() = runTest {
        val shed = listOf("Shed note roof", "Shed note door", "Shed plan").map { candidate("Home/$it.md") }
        val garden = listOf("Tuin notitie muur", "Tuin notitie deur", "Tuin plan").map { candidate("Huis/$it.md") }

        suspend fun framed(notes: List<FrameCandidates.Candidate>, words: String, named: String) = frameOf(
            "tag $words",
            notes,
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""",
                FramePrompts.CALLED to """{"named":"$named"}"""
            )
        )

        assertEquals(
            listOf(shed.take(2).map { it.path }, garden.take(2).map { it.path }),
            listOf(
                framed(shed, "the shed note", "the shed")?.openNotes,
                framed(garden, "de tuin notitie", "de tuin")?.openNotes
            )
        )
    }

    // The measurement of 2026-12-27: asked for in the first reply, the name made items of whole notes there.
    @Test
    fun `the word for a note is asked for only when the words are no name as they are, in any language`() = runTest {
        val notes = listOf("Recipes/Pancakes.md", "Home/Shed.md", "Work/Meeting notes.md", "Ideas/Nota rápida.md")
            .map { candidate(it) }

        suspend fun isAsked(
            words: String,
            count: String = "one",
            thing: String = "note",
            memory: List<MemoryLine> = emptyList()
        ): Boolean {
            engine.generated.clear()
            val counted = mapOf(FramePrompts.COUNT to """{"count":"$count","words":"$words","thing":"$thing"}""")
            framer.framed(engine, TurnTask("tag $words"), notes, counted, memory = memory)
            return timesAsked(FramePrompts.CALLED) == 1
        }

        val name = MemoryLine(MemorySection.PEOPLE, "\"el cobertizo\" is [[Home/Shed]]", null)

        assertEquals(
            listOf(false, false, false, false, false),
            listOf(
                isAsked("the pancakes recipe"),
                isAsked("the shed"),
                isAsked("the meeting notes"),
                isAsked("the shed note", "every"),
                isAsked("el cobertizo", memory = listOf(name))
            )
        )

        assertEquals(
            listOf(true, true, true, true, true, true),
            listOf(
                isAsked("the meeting notes", thing = "new"),
                isAsked("the shed note"),
                isAsked("esa nota"),
                isAsked("it"),
                isAsked("el cobertizo"),
                isAsked("la nota del cobertizo", memory = listOf(name))
            )
        )
    }

    @Test
    fun `what the word for a note leaves names the thing, and all the words when it is not read`() = runTest {
        val notes = listOf("Home/Shed for the garden.md", "Work/Meeting notes.md").map { candidate(it) }
        val moves = listOf("Casa/Trasloco.md", "Lavoro/Nota spese.md").map { candidate(it) }

        suspend fun meantBy(words: String, called: String, among: List<FrameCandidates.Candidate>) = frameOf(
            "tag $words",
            among,
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""",
                FramePrompts.CALLED to called
            )
        )?.meant

        assertEquals(
            listOf(notes[0].path, null, moves[0].path, null),
            listOf(
                meantBy("the garden shed note", """{"named":"the garden shed"}""", notes),
                meantBy("the garden shed note", "no JSON", notes),
                meantBy("la nota del trasloco", """{"named":"trasloco"}""", moves),
                meantBy("la nota del trasloco", "no JSON", moves)
            )
        )
    }

    @Test
    fun `the word for a note is asked for with examples answered before the request`() = runTest {
        framedByForms("the shed note", listOf("Home/Shed.md", "Work/Plan.md"), emptyList())
        val asked = engine.generated.single { it.first().text == FramePrompts.CALLED }

        assertEquals(
            listOf("""{"named":"the attic"}""", "Request: tag the shed note\nWords: the shed note"),
            listOf(asked[2].text, asked.last().text)
        )
    }

    @Test
    fun `a note clicked is not asked the word for a note of`() = runTest {
        val frame = frameOf(
            TurnTask("tag the shed note").chose(home),
            listOf(home, work),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"the shed note","thing":"note"}""")
        )

        assertEquals(listOf(home.path, 0), listOf(frame?.meant, timesAsked(FramePrompts.CALLED)))
    }

    // The frame when the words [said] for the thing are, by the [forms] the model writes, those of a name or not, with
    // the chat on the note [open]. Asked which note, the model picks the second.
    private suspend fun framedByForms(
        said: String,
        paths: List<String>,
        forms: List<String>,
        open: String? = null
    ): TaskFrame? = frameOf(
        "tag $said",
        paths.map { candidate(it, isTalkedAbout = it == open) },
        mapOf(
            FramePrompts.COUNT to """{"count":"one","words":"$said","thing":"note"}""",
            FramePrompts.FORMS to
                forms.withIndex().joinToString(",", "{", "}") { (index, form) -> "\"${index + 1}\":\"$form\"" },
            FramePrompts.PICK to """{"pick":"N2"}"""
        )
    )

    private fun timesAsked(prompt: String): Int = engine.generated.count { it.first().text == prompt }

    // The recorded frames of 2026-12-27: a note whose name has the word in another form was left to the model's pick.
    @Test
    fun `the note whose name has the word in another form is meant once both have one basic form, in any language`() =
        runTest {
            val meant = listOf(
                framedByForms("the recipes", listOf("Home/Recipe.md", "Home/Garden.md"), listOf("recipe", "recipe")),
                framedByForms("de rekeningen", listOf("Huis/Rekening.md", "Huis/Tuin.md"), List(2) { "rekening" }),
                framedByForms("plany", listOf("Dom/Plan.md", "Dom/Ogród.md"), listOf("plan", "plan"))
            ).map { it?.meant?.value to it?.reason }

            assertEquals(
                listOf("Home/Recipe.md", "Huis/Rekening.md", "Dom/Plan.md").map { it to FrameReason.NAMES },
                meant
            )
            assertEquals(listOf(3, 0), listOf(timesAsked(FramePrompts.FORMS), timesAsked(FramePrompts.PICK)))
        }

    @Test
    fun `a folder that has the word in another form tells its note from a namesake, in any language`() = runTest {
        val budgets = listOf("Books/Budget.md", "Garden/Budget.md")
        val plans = listOf("Tuinen/Schema.md", "Werk/Schema.md")

        assertEquals(
            listOf(budgets[0], plans[0]).map { it to FrameReason.NAMES },
            listOf(
                framedByForms("the book budget", budgets, listOf("book", "book")),
                framedByForms("het schema voor de tuin", plans, listOf("tuin", "tuin"))
            ).map { it?.meant?.value to it?.reason }
        )
    }

    @Test
    fun `the title of a note picked tells it from its namesake by a word in another form too`() = runTest {
        val home = candidate("Home/Plan.md").copy(title = "# Kitchen")
        val work = candidate("Work/Plan.md").copy(title = "# Recipes to try")

        val frame = frameOf(
            "add it to the recipe plan",
            listOf(home, work, candidate("Work/Recipes.md")),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"the recipe plan","thing":"new"}""",
                FramePrompts.FORMS to """{"1":"recipe","2":"recipe"}""",
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        assertEquals(work.path to FrameReason.NAMES, frame?.meant to frame?.reason)
    }

    @Test
    fun `a note named only alike is not the one said, in any language`() = runTest {
        val people = listOf("People/Luisa.md", "People/Marta.md")

        val alone = listOf(
            framedByForms("luis", people, listOf("Luis", "Luisa")),
            framedByForms("paul", listOf("Leute/Paula.md", "Leute/Uwe.md"), listOf("Paul", "Paula"))
        )

        assertEquals(
            listOf("People/Marta.md", "Leute/Uwe.md").map { it to FrameReason.PICK },
            alone.map { it?.meant?.value to it?.reason }
        )
        assertEquals(2, timesAsked(FramePrompts.FORMS))
    }

    // A cold reading of 2026-12-27: "add a visit to Luisa" went to Luis, whose note was open, and nobody was asked.
    @Test
    fun `the note a name says is meant beside one alike, open or not, in any language`() = runTest {
        val sets = listOf(
            Triple("luisa", listOf("People/Luis.md", "People/Luisa.md"), listOf("Luisa", "Luis")),
            Triple("luis", listOf("People/Luisa.md", "People/Luis.md"), listOf("Luis", "Luisa")),
            Triple("Luisa", listOf("People/Luis.md", "People/Luisa.md"), listOf("Luisa", "Luis")),
            Triple("paulas", listOf("Leute/Paul.md", "Leute/Paula.md"), listOf("Paula", "Paul", "Paula")),
            Triple("Paulas Notiz", listOf("Leute/Paul.md", "Leute/Paula.md"), listOf("Paula", "Paul", "Paula"))
        )

        val meant = sets.flatMap { (said, paths, forms) ->
            listOf(null, paths[0]).map { open -> framedByForms(said, paths, forms, open = open) }
        }

        assertEquals(
            sets.flatMap { (_, paths, _) -> List(2) { paths[1] to FrameReason.NAMES } },
            meant.map { it?.meant?.value to it?.reason }
        )
    }

    @Test
    fun `beside the note open, a name alike it stays the person's to choose when no form is read`() = runTest {
        val people = listOf("People/Luis.md", "People/Luisa.md")
        val frame = framedByForms("luisa", people, emptyList(), open = people[0])

        assertEquals(people, frame?.openNotes?.map { it.value })
    }

    // Both are the invoice, and a list of them may hold it: the one open is meant only when no other says it better.
    @Test
    fun `a note named by the word and one by its plural are both said, in any language`() = runTest {
        val bills = listOf("Casa/Factura.md", "Casa/Facturas.md")
        val orders = listOf("Winkel/Bestelling.md", "Winkel/Bestellingen.md")

        val frames = listOf("la factura" to bills, "de bestelling" to orders).flatMap { (said, paths) ->
            val forms = List(2) { said.substringAfter(' ') }
            (listOf(null) + paths).map { open -> framedByForms(said, paths, forms, open = open) }
        }

        assertEquals(
            listOf(bills, bills.take(1), bills, orders, orders.take(1), orders),
            frames.map { frame -> frame?.notes?.map { it.value } }
        )
    }

    // A reading of 2026-12-27: "Luisa's visit", with no note of hers, went to the visit of Luis, which was open.
    @Test
    fun `the note open is not meant by a word its name writes when it lacks another said, in any language`() = runTest {
        val visits = listOf("Diary/Visit Luis.md", "Diary/Visit Marta.md")
        val besuche = listOf("Kalender/Besuch Paul.md", "Kalender/Besuch Uwe.md")

        val frames = listOf(
            framedByForms("luisa's visit", visits, listOf("Luisa", "Luis"), open = visits[0]),
            framedByForms("paulas besuch", besuche, listOf("Paula", "Paul"), open = besuche[0]),
            framedByForms("berta's visit", visits, emptyList(), open = visits[0]),
            framedByForms("the visit", visits, emptyList(), open = visits[0])
        )

        assertEquals(
            listOf(visits, besuche, visits, visits.take(1)),
            frames.map { frame -> frame?.notes?.map { it.value } }
        )
    }

    // The words of a thing in a note are its line's too: the note open has it, and the other does not.
    @Test
    fun `the note open is meant when a line of it writes what its name does not`() = runTest {
        val luis = candidate("Diary/Visit Luis.md", listOf("- blood sample 10:00"), isTalkedAbout = true)
        val marta = candidate("Diary/Visit Marta.md", listOf("- blood sample 8:00", "- diet"))

        suspend fun framed(words: String) = frameOf(
            "move $words to 11:00",
            listOf(luis, marta),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"item"}""")
        )

        assertEquals(
            listOf(luis.path to FrameReason.TALKED, null to FrameReason.NONE),
            listOf(framed("the sample of the visit"), framed("the diet of the visit")).map { it?.meant to it?.reason }
        )
    }

    // "Sprint 48" was the only sprint there is a note of, 47, and nobody was asked.
    @Test
    fun `a note is not settled by its words when it lacks a number said, but for a line's or a day's`() = runTest {
        val sprint = listOf("Work/Sprint 47.md", "Home/Garden.md")
        val bills = listOf("Casa/Factura 12.md", "Casa/Plan.md")
        val sprints = listOf("Work/Sprint 46.md", "Work/Sprint 47.md")
        val places = listOf("Work/Sprint 47.md", "Club/Sprint 47.md")
        val days = listOf("Work/2026-12-04 Review.md", "Work/2026-12-08 Review.md")
        val visit = candidate("Health/Dentist.md", listOf("- 10:30 filling", "- 12:00 cleaning"))

        val frames = listOf(
            framedByForms("the sprint 48", sprint, emptyList()),
            framedByForms("la factura 5", bills, emptyList()),
            framedByForms("the sprint 47", sprint, emptyList()),
            framedByForms("the sprint 48", sprints, emptyList(), open = sprints[0]),
            framedByForms("the work sprint 48", places, emptyList()),
            frameOf(
                "tag the review of december 4",
                days.map { candidate(it) },
                mapOf(FramePrompts.COUNT to """{"count":"one","words":"the review of december 4","thing":"note"}"""),
                today = "2026-12-10"
            )
        )

        val item = frameOf(
            "move the dentist of 10:30 to 11:00",
            listOf(visit),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"the dentist of 10:30","thing":"item"}""")
        )

        assertEquals(
            listOf(
                sprint.drop(1) to FrameReason.PICK,
                bills.drop(1) to FrameReason.PICK,
                sprint.take(1) to FrameReason.NAMES,
                sprints to FrameReason.NONE,
                places to FrameReason.NONE,
                days.take(1) to FrameReason.NAMES,
                listOf("Health/Dentist.md") to FrameReason.NAMES
            ),
            (frames + item).map { frame -> frame?.notes?.map { it.value } to frame?.reason }
        )
    }

    @Test
    fun `a note picked is a guess when its name lacks a number said`() = runTest {
        val sprints = listOf("Home/Garden.md", "Work/Sprint 47.md")
        val picked = framedByForms("the sprint 48", sprints, emptyList())

        assertEquals(sprints[1] to true, picked?.meant?.value to picked?.isGuessed)
    }

    // "A task" named the one note on tasks when what tells it apart was read with it.
    @Test
    fun `a thing to add makes no set of the one note its words are in, whatever tells it apart, in any language`() =
        runTest {
            val notes = listOf("Office/Secretary task.md", "Office/Plan.md").map { candidate(it) }
            val aufgaben = listOf("Büro/Aufgabe.md", "Büro/Plan.md").map { candidate(it) }

            suspend fun framed(words: String, which: String, candidates: List<FrameCandidates.Candidate>) = frameOf(
                "add $words $which",
                candidates,
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$words","which":"$which","thing":"new"}""",
                    FramePrompts.PICK to """{"pick":"N2"}"""
                )
            )

            assertEquals(
                listOf(notes[1].path to true, aufgaben[1].path to true),
                listOf(framed("a task", "now", notes), framed("aufgabe", "neu", aufgaben))
                    .map { it?.meant to it?.isGuessed }
            )
        }

    // Home/Budget was chosen, and renamed outside the chat: "add 30 to the budget" went to the other one.
    @Test
    fun `when the note chosen for an earlier message is gone, the one its words fit is asked about, in any language`() =
        runTest {
            suspend fun framed(message: String, words: String, isAnswered: Boolean = false): TaskFrame? {
                val task = TurnTask("add 20 to $words").chose(home).goingOn(message)

                return frameOf(
                    if (isAnswered) task.chose(work) else task,
                    listOf(work, candidate("Home/Money.md")),
                    mapOf(FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""")
                )
            }

            val asked = listOf(
                framed("add 30 to the budget", "the budget"),
                framed("und 30 ins budget", "das budget"),
                framed("add 30 to the budget", "the budget", true)
            )

            assertEquals(
                listOf(listOf(work.path, null), listOf(work.path, null), listOf(null, work.path)),
                asked.map { listOf(it?.openNotes?.singleOrNull(), it?.meant) }
            )
            assertEquals(listOf("Work/Budget"), asked.first()?.options)
        }

    @Test
    fun `a word that a folder has as it is and the name in another form has its form asked`() = runTest {
        val notes = listOf("Recipes/Recipe.md", "Recipes/Garden.md")
        val frame = framedByForms("the recipes", notes, listOf("recipe", "recipe"))

        assertEquals(
            listOf(notes[0], FrameReason.NAMES, 1),
            listOf(frame?.meant?.value, frame?.reason, timesAsked(FramePrompts.FORMS))
        )
    }

    @Test
    fun `the forms of many words are read whole`() = runTest {
        engine.cutsReplies = true
        val pairs = (1..30).map { "gartenhaus$it" to "gartenhäuser$it" }

        engine.reply = { messages ->
            val asked = messages.last().text.lines()
            asked.indices.joinToString(",", "{", "}") { "\"${it + 1}\":\"Gartenhaus ${it % 30}\"" }
        }

        val same = FrameQuestions(engine, GhostModelJson()).sameWordsOf(pairs, Wording("", ""), "")

        assertEquals(true, pairs.all { (said, written) -> same.isSame(said, written) })
    }

    // The note picked among those the chat is on skipped what settles any other one picked: its namesakes.
    @Test
    fun `the note of the chat the model picks goes through the same rules as any other`() = runTest {
        val open = home.copy(isTalkedAbout = true)

        val frames = listOf(work, candidate("Home/Money.md")).map { other ->
            frameOf(
                "add 40 to el presupuesto",
                listOf(open, other),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"el presupuesto","thing":"note"}""",
                    FramePrompts.PICK to """{"pick":"N1"}"""
                )
            )
        }

        assertEquals(listOf(listOf(home.path, work.path), listOf(home.path)), frames.map { it?.notes })
        assertEquals(false, frames.last()?.isGuessed)
    }

    @Test
    fun `forms not read, or one missing, leave the note to the model's pick`() = runTest {
        val notes = listOf("Home/Recipe.md", "Home/Garden.md")

        assertEquals(
            List(2) { notes[1] to FrameReason.PICK },
            listOf(emptyList(), listOf("recipe")).map { forms ->
                framedByForms("the recipes", notes, forms).let { it?.meant?.value to it?.reason }
            }
        )
    }

    // "We like" is in no name, so the words make no set, and the note is picked by the model.
    @Test
    fun `the note picked is no guess when its name alone has the words in another form, in any language`() = runTest {
        val picked = listOf(
            framedByForms("the recipes we like", listOf("Home/Garden.md", "Home/Recipe.md"), List(2) { "recipe" }),
            framedByForms("de recepten van vroeger", listOf("Huis/Tuin.md", "Huis/Recept.md"), List(2) { "recept" })
        )

        assertEquals(
            listOf("Home/Recipe.md", "Huis/Recept.md").map { Triple(it, FrameReason.NAMES, false) },
            picked.map { Triple(it?.meant?.value, it?.reason, it?.isGuessed) }
        )
    }

    @Test
    fun `forms asked before the model picks are not asked again after it, though none was read`() = runTest {
        val frame = framedByForms("the recipes", listOf("Home/Garden.md", "Home/Recipe.md"), emptyList())

        assertEquals(true to 1, frame?.isGuessed to timesAsked(FramePrompts.FORMS))
    }

    @Test
    fun `no form is asked when it would change nothing`() = runTest {
        framedByForms("the garden shed", listOf("Home/Garden shed.md", "Home/Gardens.md"), emptyList())
        framedByForms("the recipe", listOf("Home/Recipe.md", "Home/Garden.md"), emptyList())

        assertEquals(0, timesAsked(FramePrompts.FORMS))
    }

    // The entry's own words name another note ("work"), and the message after it still means the same entry.
    @Test
    fun `the entry chosen keeps its note, and is the one a message going on with it means`() = runTest {
        val entries = listOf("- Laptop for work 1200", "- Laptop bag 40")
        val budget = candidate("Home/Budget.md", entries)
        val asked = TurnTask("change the laptop in the home budget").chose(budget, budget.entries[0])

        suspend fun framed(task: TurnTask, which: String = "") = frameOf(
            task,
            listOf(budget, work),
            mapOf(
                FramePrompts.COUNT to
                    """{"count":"one","words":"the laptop in the home budget","which":"$which","thing":"item"}"""
            )
        )

        val later = asked.goingOn("better 1100")

        assertEquals(
            listOf(budget.entries[0], budget.entries[0], budget.entries),
            listOf(framed(asked)?.entry, framed(later)?.entry, framed(later, "budget")?.openEntries)
        )
    }

    @Test
    fun `a choice for an earlier message is not asked again, nor taken for another thing the newest says`() = runTest {
        val plans = listOf(candidate("Plans/Plan A.md"), candidate("Plans/Plan B.md"))
        val planned = TurnTask("what is in my plan?").chose(plans[1])
        val moved = TurnTask("move the appointment to 11:00").chose(dentist, dentist.entries[1])

        suspend fun framed(task: TurnTask, words: String, thing: String, notes: List<FrameCandidates.Candidate>) =
            frameOf(
                task,
                notes,
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"$thing"}""",
                    FramePrompts.PICK to """{"pick":"N1"}"""
                )
            )

        assertEquals(
            listOf(plans[1].path, plans.map { it.path }, dentist.entries[1], dentist.entries),
            listOf(
                framed(planned.goingOn("tag it as ready"), "my plan", "note", plans)?.meant,
                framed(planned.goingOn("tag the travel plan"), "the travel plan", "note", plans)?.openNotes,
                framed(moved.goingOn("better at noon"), "the appointment", "item", listOf(dentist))?.entry,
                framed(moved.goingOn("cancel the haircut"), "the haircut", "item", listOf(dentist))?.openEntries
            )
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
    // yesterday, as the frame was never told the day.
    @Test
    fun `the day the request is made on is said to pick a note, never to count`() = runTest {
        frameOf(
            "move the appointment to 11:00",
            listOf(dentist),
            mapOf(
                FramePrompts.COUNT to appointment,
                FramePrompts.PICK to """{"pick":"N1"}"""
            ),
            today = "2026-11-11"
        )

        val dated = engine.generated.map { asked ->
            asked.first().text to ("Today: 2026-11-11\nRequest:" in asked.last().text)
        }

        assertEquals(
            listOf(
                FramePrompts.COUNT to false,
                FramePrompts.CALLED to false,
                FramePrompts.PICK to true
            ),
            dated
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
    fun `a question about an item leaves no entry open, as it may add them up`() = runTest {
        val frame = frameOf(
            "when is the dentist appointment?",
            listOf(dentist),
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"the dentist appointment","thing":"item"}"""),
            false
        )

        assertEquals(listOf(dentist.path, false), listOf(frame?.meant, frame?.isOpen))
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
            listOf(false, listOf(FramePrompts.COUNT, FramePrompts.CALLED, FramePrompts.PICK)),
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
            TurnTask("hello"),
            emptyList(),
            emptyList()
        )

        assertEquals(
            listOf(true, 1, null, null, before),
            listOf(every?.isSeveral, calls, cut, nothing, engine.generated.size)
        )
    }

    // The review of 2026-12-26: Luis's phone, in Contacts, was held back for the note on Luisa.
    @Test
    fun `a note picked that writes a name of the task only alike, or not at all, stays a guess`() = runTest {
        val asked = listOf(
            Triple("change Luis's phone", "Luis's phone", "People/Luisa.md"),
            Triple("ändere Paulas Nummer", "Paulas Nummer", "Leute/Paul.md"),
            Triple("change Luis's phone", "Luis's phone", "Home/Phone.md")
        )

        val frames = asked.map { (task, words, path) ->
            frameOf(
                task,
                listOf(candidate(path), home),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""",
                    FramePrompts.PICK to """{"pick":"N1"}"""
                )
            )
        }

        assertEquals(asked.map { it.third to true }, frames.map { it?.meant?.value to it?.isGuessed })
    }

    // The same review: "copy the rent row of the work budget into my home budget" could not read Work/Budget.
    @Test
    fun `a namesake of the note meant is hidden unless the task names it too, in any language`() = runTest {
        val casa = candidate("Casa/Presupuesto.md")
        val taller = candidate("Taller/Presupuesto.md")

        suspend fun hidden(task: String, words: String, notes: List<FrameCandidates.Candidate>) = frameOf(
            task,
            notes,
            mapOf(FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""")
        )?.namesakes

        assertEquals(
            listOf(emptySet(), setOf(work.path), emptySet()),
            listOf(
                hidden("copy the rent of the work budget into my home budget", "my home budget", listOf(home, work)),
                hidden("add 40 to my home budget", "my home budget", listOf(home, work)),
                hidden("copia el alquiler del taller en casa", "el presupuesto de casa", listOf(casa, taller))
            )
        )
    }

    // The same review: the model alone said that a name was said, and its note was meant with nobody asked.
    @Test
    fun `a name of the memory none of whose words the task writes settles nothing`() = runTest {
        val memory = listOf(
            MemoryLine(MemorySection.PEOPLE, "\"the garden\" is [[Home/Budget]]", null),
            MemoryLine(MemorySection.PEOPLE, "\"der Garten\" ist [[Home/Budget]]", null)
        )

        val frames = listOf("add 40 to the budget" to "the budget", "setz 40 in das Budget" to "das Budget").map {
            framer.framed(
                engine,
                TurnTask(it.first),
                listOf(home, work),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"${it.second}","thing":"note"}""",
                    FramePrompts.NAMED to """{"name":"1"}"""
                ),
                memory = memory
            )
        }

        assertEquals(List(2) { listOf(home.path, work.path) }, frames.map { it?.openNotes })
    }

    // The one note the words fit was a guess once picked, and a change to another went through. By a word only alike it
    // is one: "luis" is no more Luisa than "recipe" is Recipes.
    @Test
    fun `the note picked that the task's words fit alone is no guess, and in another form or any other is`() = runTest {
        val recipes = candidate("Kitchen/Recipes.md")
        val luisa = candidate("Personas/Luisa.md")

        suspend fun framed(words: String, notes: List<FrameCandidates.Candidate>, pick: String) = frameOf(
            "tag $words as ready",
            notes,
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"note"}""",
                FramePrompts.PICK to """{"pick":"$pick"}"""
            )
        )

        val frames = listOf(
            framed("my recipes note", listOf(home, recipes), "N2"),
            framed("my recipe note", listOf(home, recipes), "N2"),
            framed("la nota de luis", listOf(home, luisa), "N2"),
            framed("my recipes note", listOf(home, recipes), "N1")
        )

        assertEquals(
            listOf(recipes.path to false, recipes.path to true, luisa.path to true, home.path to true),
            frames.map { it?.meant to it?.isGuessed }
        )
    }

    // Held-out 20, batch 12 (2026-12-12): a note the model picked stays its guess when its entries are then settled,
    // so the turn is not held to it; a note the task's words name is no guess.
    @Test
    fun `a picked note is a guess through its entries, a named one is not`() = runTest {
        val replies = mapOf(FramePrompts.PICK to """{"pick":"N1"}""")

        val picked = frameOf(
            "move the filling to 11:00",
            listOf(dentist, home),
            replies + (FramePrompts.COUNT to """{"count":"one","words":"the filling","thing":"item"}""")
        )

        val named = frameOf(
            "move the dentist filling to 11:00",
            listOf(dentist, home),
            replies + (
                FramePrompts.COUNT to """{"count":"one","words":"the dentist filling","thing":"item"}"""
            )
        )

        assertEquals(
            listOf(FrameReason.PICK, true, FrameReason.NAMES, false, dentist.entries[1], dentist.entries[1]),
            listOf(picked?.reason, picked?.isGuessed, named?.reason, named?.isGuessed, picked?.entry, named?.entry)
        )
    }

    // The fourth review, 2026-12-26: with Recipes open, "sort my shopping list" was picked among the open notes alone.
    @Test
    fun `a note whose name writes some of the words is picked from beside those talked about`() = runTest {
        val shopping = candidate("Home/Shopping.md")
        val recipes = candidate("Home/Recipes.md", isTalkedAbout = true)

        val frame = frameOf(
            "sort my shopping list by aisle",
            listOf(shopping, recipes),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"my shopping list","thing":"note"}""",
                FramePrompts.PICK to """{"pick":"N2"}"""
            )
        )

        assertEquals(shopping.path, frame?.meant)
    }

    @Test
    fun `a short word of the newest message names no other note than the one chosen`() = runTest {
        val budget = candidate("Casa/Presupuesto.md")
        val list = candidate("Casa/Lista de la compra.md")

        val frame = frameOf(
            TurnTask("añade el pan al presupuesto").chose(budget).goingOn("y añade la leche"),
            listOf(budget, candidate("Trabajo/Presupuesto.md"), list),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"el presupuesto","thing":"new"}""",
                FramePrompts.PICK to """{"pick":"none"}"""
            )
        )

        assertEquals(budget.path, frame?.meant)
    }

    // The fifth review, 2026-12-26: with Recipes open, the budget the model picked of two was held as the one meant.
    @Test
    fun `a note picked for some of the words is asked about with its namesakes, and a guess when it has none`() =
        runTest {
            val shown = listOf(
                candidate("Home/Recipes.md", isTalkedAbout = true),
                home,
                work,
                candidate("Travel/Trips.md")
            )

            suspend fun framed(picked: String) = frameOf(
                "put 40 euros in the trips budget",
                shown,
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"the trips budget","thing":"new"}""",
                    FramePrompts.PICK to """{"pick":"$picked"}"""
                )
            )

            val budget = framed("N2")
            val trips = framed("N4")

            assertEquals(
                listOf(listOf(home.path, work.path), null, shown.last().path, true),
                listOf(budget?.openNotes, budget?.meant, trips?.meant, trips?.isGuessed)
            )
        }

    // The second measurement, 2026-12-26: an appointment was moved in the one of two notes that wrote its words.
    @Test
    fun `what the lines of a note write names it for nothing, and the person says which of those that fit`() = runTest {
        val books = listOf(
            candidate("Notas/Curso 1 notas.md", listOf("| Marta Ruiz | 58 |", "| Leo Gil | 71 |")),
            candidate("Notas/Curso 3 notas.md", listOf("| Lena Ortiz | 66 |", "| Leo Sanz | 80 |"))
        )

        val lists = listOf(
            candidate("Casa/Lista.md", listOf("- comprare il latte", "- chiamare Lucia")),
            candidate("Lavoro/Lista.md", listOf("- chiedere a Marco la chiave", "- stampare i fogli"))
        )

        suspend fun opened(said: String, notes: List<FrameCandidates.Candidate>, words: String, thing: String) =
            frameOf(
                said,
                notes,
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$words","thing":"$thing"}""",
                    FramePrompts.PICK to """{"pick":"N2"}"""
                )
            )?.openNotes

        assertEquals(
            listOf(books, lists, lists).map { notes -> notes.map { it.path } },
            listOf(
                opened("Lena tiene un 76, ponlo en las notas", books, "las notas", "item"),
                opened("nella lista, chiedere a Marco la chiave è fatto", lists, "lista", "item"),
                opened("aggiungi alla lista: chiedere a Marco il preventivo", lists, "lista", "new")
            )
        )
    }

    // The review of 2026-12-26: "- milk", in the cabin's list, took the milk from the list that was open.
    @Test
    fun `the open note is meant though its namesake writes what is said`() = runTest {
        val home = candidate("Home/Shopping list.md", listOf("- bread"), isTalkedAbout = true)
        val cabin = candidate("Cabin/Shopping list.md", listOf("- milk"))
        val count = """{"count":"one","words":"the shopping list","thing":"item"}"""

        val frame = frameOf(
            "take milk off the shopping list",
            listOf(home, cabin),
            mapOf(FramePrompts.COUNT to count, FramePrompts.PICK to """{"pick":"N2"}""")
        )

        assertEquals(home.path to FrameReason.TALKED, frame?.meant to frame?.reason)
    }

    // The fifth review, 2026-12-26: 20 went to Home/Budget, chosen before, and nothing was asked of the lab's.
    @Test
    fun `a message that goes on names another note by its short folder, its initials or its short name`() = runTest {
        val bed = candidate("Garden/Bed 7 AB.md")

        val asked = listOf(
            Triple(home, candidate("lab/Budget.md"), "and put 20 in lab too"),
            Triple(bed, candidate("Garden/Bed 3 JM.md"), "and the same for JM"),
            Triple(home, candidate("Casa/tv.md"), "y 20 en la tv")
        )

        val open = asked.map { (chosen, other, message) ->
            frameOf(
                TurnTask("add 40 to the budget of the bed").chose(chosen).goingOn(message),
                listOf(chosen, other),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"the budget","thing":"new"}""",
                    FramePrompts.PICK to """{"pick":"none"}"""
                )
            )?.openNotes
        }

        assertEquals(asked.map { (chosen, other) -> listOf(chosen.path, other.path) }, open)
    }
}
