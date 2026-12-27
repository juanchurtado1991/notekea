package app.notekea.chat.domain.frame

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.putBody
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Which note or line a request means, from the vault to the frame, its few notes shown included: only what the person
 * chose or one full match is settled, and what is chosen stays so (the review of 2026-12-25).
 */
class WhichOneTest {
    private val engine = FakeLlmEngine().apply { scoreOf = { _, _ -> 4f } }
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val search = PassageSearch(embedder, index, cache, engine)
    private val frames = TurnFrames(TaskFramer(engine, GhostModelJson()), search, VaultGuide(cache))

    // The frame of [task] on [notes], their texts by their paths, when the model says its thing by [words] and picks
    // the note that writes [note]; none when null.
    private suspend fun frameOf(
        task: TurnTask,
        notes: Map<String, String>,
        words: String,
        thing: String = "item",
        note: String? = null,
        named: String = words,
        forms: String = ""
    ): TaskFrame? {
        notes.forEach { (path, text) ->
            store.texts[RelativePath(path)] = text
            if (text.isNotEmpty()) index.putBody(embedder, RelativePath(path), text)
        }

        engine.reply = { messages ->
            when (messages.first().text) {
                FramePrompts.COUNT -> {
                    """{"count":"one","words":"$words","which":"","thing":"$thing"}"""
                }

                FramePrompts.CALLED -> {
                    """{"named":"$named"}"""
                }

                FramePrompts.FORMS -> {
                    forms
                }

                FramePrompts.PICK -> {
                    pickOf(messages.last().text, note)
                }

                else -> {
                    ""
                }
            }
        }

        return frames.of(task, VAULT, notes.keys.map { entry(it) }, emptyList(), true, emptyList(), false, TODAY)
    }

    // The id a question shows before the one that writes [wanted].
    private fun pickOf(shown: String, wanted: String?): String {
        val id = shown
            .lines()
            .firstOrNull { wanted != null && SHOWN.containsMatchIn(it) && wanted in it }
            ?.substringBefore(' ')

        return """{"pick":"${id ?: FramePrompts.NOT_SAID}"}"""
    }

    private fun notesOf(paths: List<String>): Map<String, String> = paths.associateWith { "" }

    @Test
    fun `the note chosen is meant among more of its name than the model is shown`() = runTest {
        val plans = notesOf(('A'..'T').map { "Plans/Plan $it.md" })
        val last = RelativePath("Plans/Plan T.md")
        val task = TurnTask("tag my plan as ready")

        val asked = frameOf(task, plans, "my plan", "note")
        val answered = task.answered("Which one?", "Plans/Plan T", chosen = Chosen(last))

        assertEquals(
            listOf(12, true, last),
            listOf(asked?.options?.size, asked?.isCut, frameOf(answered, plans, "my plan", "note")?.meant)
        )
    }

    @Test
    fun `a line chosen is of its own note, though another writes the same`() = runTest {
        val weeks = listOf("Weeks/Week A.md", "Weeks/Week B.md").associateWith { "- Call the bank\n- Call the school" }
        val chosen = Chosen(RelativePath("Weeks/Week B.md"), FrameEntry("- Call the bank"))
        val task = TurnTask("move the call to 11:00").answered("Which one?", "- Call the bank", chosen = chosen)

        val frame = frameOf(task, weeks, "the call", note = "Week A")

        assertEquals(chosen, frame?.let { Chosen(it.meant!!, it.entry) })
    }

    @Test
    fun `a line that writes only some of the words is not settled, and none of them is said to be it`() = runTest {
        val home = mapOf("Home/Payments.md" to "- Water bill 40\n- Rent 900")
        val termine = mapOf("Privat/Termine.md" to "- Termin beim Zahnarzt 10:00\n- Auto zur Werkstatt")

        val frames = listOf(
            frameOf(TurnTask("raise the electricity bill"), home, "the electricity bill", note = "Payments"),
            frameOf(TurnTask("verschieb den Termin beim Friseur"), termine, "den Termin beim Friseur", note = "Termine")
        )

        assertEquals(
            listOf(home, termine).map { null to it.values.single().lines() },
            frames.map { frame -> frame?.entry to frame?.openEntries?.map { it.line } }
        )
    }

    @Test
    fun `a change to a line that alone writes some of the words is not asked about, and forced on none`() = runTest {
        val lines = listOf("- Water bill 40", "- Rent 900")
        val home = mapOf("Home/Payments.md" to lines.joinToString("\n"))
        val task = TurnTask("raise the monthly water bill")
        val frame = frameOf(task, home, "the monthly water bill", note = "Payments")

        assertEquals(
            listOf(null, emptyList(), lines),
            listOf(frame?.entry, askedOf(lines[0], frame), askedOf(lines[1], frame))
        )
    }

    // "Ana" was no word of the thing, and the model was pointed at Bob's.
    @Test
    fun `the only line with the thing's plain word is not settled when it is another's`() = runTest {
        val lines = listOf("- Bob invoice 50", "- Ana hosting 40")
        val notes = mapOf("Work/Bills.md" to lines.joinToString("\n"))
        val frame = frameOf(TurnTask("Ana's invoice is paid"), notes, "Ana's invoice", note = "Bills")

        assertEquals(
            listOf(null, lines, lines),
            listOf(frame?.entry, frame?.openEntries?.map { it.line }, askedOf(lines[0], frame))
        )
    }

    // The conversations of 2026-12-26: the word for a note was looked for in the names too, and none wrote them all.
    @Test
    fun `the one note whose name writes the words is meant, though another is named a note`() = runTest {
        val shed = listOf("Home/Shed for the garden.md", "Work/Meeting notes.md", "Ideas/Related notes.md")
        val move = listOf("Casa/Trasloco.md", "Lavoro/Nota spese.md")

        // "The related note" is a name as it is, once "note" and "notes" are said to be one word.
        val forms = """{"1":"note","2":"note"}"""

        suspend fun meantBy(words: String, named: String, notes: List<String>) =
            frameOf(TurnTask("add it to $words"), notesOf(notes), words, "new", named = named, forms = forms)
                ?.let { it.meant?.value to it.reason }

        assertEquals(
            listOf(shed[0], move[0], move[1], shed[1], shed[2]).map { it to FrameReason.NAMES },
            listOf(
                meantBy("the garden shed note", "the garden shed", shed),
                meantBy("la nota del trasloco", "trasloco", move),
                meantBy("la nota spese", "spese", move),
                meantBy("the meeting notes", "the meeting", shed),
                meantBy("the related note", "the related", shed)
            )
        )
    }

    // The same conversations: the web's answer to keep told a month, and the notes of its days took every place shown.
    @Test
    fun `the note the request names is shown before those only the answer to keep names`() = runTest {
        val diary = (1..14).map { "Diario/2026-12-${it.toString().padStart(2, '0')}.md" }
        val notes = notesOf(diary + "Ideas/Notas sueltas.md" + "Proyectos/Viaje a Oporto.md")
        val answer = "El Museo de Serralves, en Oporto, abre todos los días de diciembre de 2026, de 10:00 a 18:00."
        val task = TurnTask("añádelo a la nota del viaje a oporto", kept = answer)

        val frame = frameOf(task, notes, "la nota del viaje a oporto", "new", named = "viaje a oporto")

        assertEquals("Proyectos/Viaje a Oporto.md" to FrameReason.NAMES, frame?.meant?.value to frame?.reason)
    }

    @Test
    fun `two notes the words name stay open beside one named a note, and a word that is a thing's is not left out`() =
        runTest {
            val garden = listOf("Home/Shed for the garden.md", "Home/Garden plants.md")
            val named = notesOf(garden + "Ideas/Related notes.md")
            val budget = notesOf(listOf("Home/Shed for the garden.md", "Home/Budget 2027.md"))
            val paid = TurnTask("add 40 to the garden shed budget")

            val noted = TurnTask("add it to the garden note")
            val two = frameOf(noted, named, "the garden note", "new", named = "the garden")
            val other = frameOf(paid, budget, "the garden shed budget", "new")

            assertEquals(
                listOf(garden, emptyList()),
                listOf(two?.openNotes, other?.notes).map { found -> found?.map { it.value } }
            )
        }

    // Of an item, the note need not write every word said: the one named a note was taken for the trip's.
    @Test
    fun `the word for a note finds no note by itself, in any language`() = runTest {
        val notes = notesOf(listOf("Lavoro/Nota spese.md", "Casa/Trasloco.md"))
        val task = TurnTask("sposta il treno nella nota del viaggio")

        assertEquals(emptyList(), frameOf(task, notes, "la nota del viaggio", named = "viaggio")?.notes)
    }

    // The lines asked about at the end of a turn that changes [line].
    private fun askedOf(line: String, frame: TaskFrame?): List<String> {
        val lines = frame?.targets?.single()?.lines ?: return emptyList()
        val open = frame.doubting(lines.entries.single { it.line == line }, emptyList(), TODAY)?.openEntries
        return open.orEmpty().map { it.line }
    }

    @Test
    fun `what is added does not choose the note against the day said for it`() = runTest {
        val task = TurnTask("add to yesterday's meeting that 17 people came")
        val older = listOf("Meetings/2026-12-17 Team meeting.md", "Meetings/2026-12-20 Team meeting.md")
        val yesterday = "Meetings/2026-12-22 Team meeting.md"

        val with = frameOf(task, notesOf(older + yesterday), "yesterday's meeting", "new")
        val without = frameOf(task, notesOf(older), "yesterday's meeting", "new", "2026-12-17")

        assertEquals(
            listOf(RelativePath(yesterday), older.map { RelativePath(it) }),
            listOf(with?.meant, without?.openNotes)
        )
    }

    @Test
    fun `a word of what is added is a hint of the note, settled only when the model takes it`() = runTest {
        val task = TurnTask("add the work laptop to the budget")
        val budgets = notesOf(listOf("Home/Budget.md", "Work/Budget.md"))

        val refused = frameOf(task, budgets, "the budget", "new")
        val taken = frameOf(task, budgets, "the budget", "new", "Work/Budget")

        assertEquals(
            listOf(budgets.keys.map { RelativePath(it) }, RelativePath("Work/Budget.md"), true),
            listOf(refused?.openNotes, taken?.meant, taken?.isGuessed)
        )
    }

    @Test
    fun `a short word is another thing than the one chosen before, and asked about`() = runTest {
        val path = "Home/Payments.md"
        val rows = listOf("- Rent 900", "- Gym 30", "- Gas 20")
        val home = mapOf(path to rows.joinToString("\n"))
        val rent = Chosen(RelativePath(path), FrameEntry("- Rent 900"))
        val chosen = TurnTask("raise the rent").answered("Which one?", "- Rent 900", chosen = rent)

        val frame = frameOf(chosen.goingOn("and the gym"), home, "the gym", note = "Payments")

        assertEquals(
            listOf(null, rows, rows),
            listOf(frame?.entry, askedOf("- Gym 30", frame), frame?.options)
        )
    }

    // The review of 2026-12-26: with the gym chosen, "to 9:00 with Marta" offered every line again.
    @Test
    fun `a line chosen and said again is still it, whatever else the message writes, until its thing is another`() =
        runTest {
            val path = RelativePath("Casa/Agenda.md")
            val notes = mapOf(path.value to "- gym\n- tea with Marta\n- dentist")
            val gym = Chosen(path, FrameEntry("- gym"))
            val task = TurnTask("move the gym").answered("Which one?", "- gym", chosen = gym)

            val same = frameOf(task.goingOn("change the gym to 9:00 with Marta"), notes, "the gym", note = "Agenda")
            val other = frameOf(task.goingOn("and the dentist to 9:00"), notes, "the dentist", note = "Agenda")

            assertEquals(listOf("- gym", "- dentist"), listOf(same, other).map { it?.entry?.line })
        }

    // What else the request changes is of its own words, once the person said which line its thing is.
    @Test
    fun `beside a line chosen, one the request names is not asked about, and one it does not is`() = runTest {
        val path = RelativePath("Praxis/Plan.md")
        val rows = listOf("- Besuch 9:00", "- Besuch 11:00", "- Anruf bei Greta", "- Anruf bei Uwe")
        val task = TurnTask("streich den Besuch und verschieb den Anruf bei Greta auf Freitag")
        val answered = task.answered("Which one?", rows[0], chosen = Chosen(path, FrameEntry(rows[0])))
        val frame = frameOf(answered, mapOf(path.value to rows.joinToString("\n")), "den Besuch", note = "Plan")

        assertEquals(
            listOf(rows[0], emptyList<String>(), emptyList<String>(), listOf(rows[2], rows[3])),
            listOf(frame?.entry?.line, askedOf(rows[0], frame), askedOf(rows[2], frame), askedOf(rows[3], frame))
        )
    }

    @Test
    fun `a line said by a short word alone is asked about, in any language`() = runTest {
        val spese = mapOf("Casa/Spese.md" to "- Affitto 700\n- Gas 45\n- Luce 80")

        val frame = frameOf(TurnTask("porta il gas a 50"), spese, "gas", note = "Spese")

        val rows = listOf("- Affitto 700", "- Gas 45", "- Luce 80")
        assertEquals(listOf(null, rows), listOf(frame?.entry, askedOf("- Gas 45", frame)))
    }

    @Test
    fun `the same line under two headings is asked with its heading, and changed where it was chosen`() = runTest {
        val path = RelativePath("Home/Week.md")
        val week = mapOf(path.value to "# Monday\n- [ ] Water the plants\n# Friday\n- [ ] Water the plants")
        val task = TurnTask("move watering the plants to the evening")

        val asked = frameOf(task, week, "water the plants", note = "Week")
        val friday = asked?.choices?.values?.last()
        val answered = task.answered("Which one?", asked?.options?.last().orEmpty(), chosen = friday)

        assertEquals(
            listOf(
                listOf("- [ ] Water the plants (Monday)", "- [ ] Water the plants (Friday)"),
                FrameEntry("- [ ] Water the plants", "Friday")
            ),
            listOf(asked?.options, frameOf(answered, week, "water the plants", note = "Week")?.entryOf(path))
        )
    }

    private val visits = "# Dezember\n- 09:00 Samuel\n- 10:00 Carla\n- 12:00 Berta"

    // The review of 2026-12-25: "and Berta's to the 30th" moved Samuel's again.
    @Test
    fun `a message that goes on is held to neither line when it names another, and alike asks`() = runTest {
        val path = RelativePath("Praxis/Termine.md")
        val samuel = Chosen(path, FrameEntry("- 09:00 Samuel", "Dezember"))
        val task = TurnTask("verschieb den Termin").answered("Which one?", "- 09:00 Samuel", chosen = samuel)

        suspend fun framed(message: String) =
            frameOf(task.goingOn(message), mapOf(path.value to visits), "den Termin", note = "Termine")

        val berta = framed("und Bertas um 10:00")
        val later = framed("besser um 10:00")

        assertEquals(
            listOf(null, visits.lines().drop(1), null, emptyList<String>(), "- 09:00 Samuel"),
            listOf(
                berta?.entry,
                askedOf("- 12:00 Berta", berta),
                later?.entry,
                askedOf("- 09:00 Samuel", later),
                framed("besser am Abend")?.entry?.line
            )
        )
    }

    @Test
    fun `the place typed in place of an option is read against the lines asked about, in their order`() = runTest {
        val path = RelativePath("Praxis/Termine.md")
        val options = listOf("- 12:00 Berta", "- 09:00 Samuel")
        val task = TurnTask("verschieb den Termin").answered("Which one?", "der zweite", options)

        val frame = frameOf(task, mapOf(path.value to visits), "den Termin", note = "Termine")

        assertEquals(listOf(options, true), listOf(frame?.options, task.wasAsked(frame?.options.orEmpty())))
    }

    // What a turn changes may be no entry: offered, it is found again where it is, clicked or typed whole.
    // It writes the "alle" of the request, as another note does: that tells nothing.
    @Test
    fun `a paragraph offered and chosen is the line meant, under its heading`() = runTest {
        val path = RelativePath("Scuola/Corsi.md")
        val text = "Orari di dicembre\n- Nuoto lunedì\n- Danza giovedì\n# Prove\nLa prova inizia alle 15:00."
        val notes = mapOf(path.value to text, "Casa/Diario.md" to "- Cena alle 20:00\n- Spesa alle 18:00")
        val task = TurnTask("sposta il corso alle 16:00")

        val frame = frameOf(task, notes, "il corso", note = "Corsi")
        val asked = frame?.doubting(FrameEntry("La prova inizia alle 15:00.", "Prove"), emptyList(), TODAY)
        val options = asked?.options.orEmpty()

        val answered = listOf(
            task.answered("Which one?", options.last(), chosen = asked?.choices?.values?.last()),
            task.answered("Which one?", options.last(), options)
        )

        assertEquals(
            listOf(3, List(2) { FrameEntry("La prova inizia alle 15:00.", "Prove") }),
            listOf(
                options.size,
                answered.map { frameOf(it, notes, "il corso", note = "Corsi")?.entryOf(path) }
            )
        )
    }

    @Test
    fun `a line told by its day alone is settled by the date it writes`() = runTest {
        val path = RelativePath("Clinic/Log.md")
        val log = mapOf(path.value to "- 2026-12-21 checkup\n- 2026-12-22 checkup")

        val frame = frameOf(TurnTask("cancel yesterday's checkup"), log, "yesterday's checkup", note = "Log")

        assertEquals("- 2026-12-22 checkup", frame?.entryOf(path)?.line)
    }

    @Test
    fun `a line chosen is still it once its heading is renamed, and not another's once it is gone`() = runTest {
        val texts = mapOf(
            "Home/Week.md" to "# Weekend\n- Water\n- Sweep",
            "Work/Shift.md" to "# Monday\n- Water\n# Friday\n- Sweep"
        )

        val entries = texts.map { (name, text) ->
            val path = RelativePath(name)
            val friday = Chosen(path, FrameEntry("- Water", "Friday"))
            val task = TurnTask("move the watering").answered("Which one?", "- Water (Friday)", chosen = friday)
            frameOf(task, mapOf(name to text), "the watering", note = path.nameWithoutExtension)?.entryOf(path)
        }

        assertEquals(listOf(FrameEntry("- Water", "Weekend"), null), entries)
    }

    // The third review, 2026-12-25: Ana's was moved to 11:00, and only Luis's still wrote the request's 10:00.
    @Test
    fun `a line chosen and changed is still the one meant, though another writes the first words`() = runTest {
        val path = RelativePath("Agenda/Dezember.md")
        val ana = Chosen(path, FrameEntry("- 11:00 Termin Ana"))
        val asked = TurnTask("verschieb den Termin um 10:00 auf 11:00")
        val task = asked.answered("Which one?", "- 10:00 Termin Ana", chosen = ana)
        val notes = mapOf(path.value to "- 11:00 Termin Ana\n- 10:00 Termin Luis")

        val frame = frameOf(task.goingOn("besser 12:00"), notes, "Termin 10:00", note = "Dezember")

        assertEquals(ana.entry, frame?.entryOf(path))
    }

    @Test
    fun `a message that goes on with a day is of the line of that day`() = runTest {
        val path = RelativePath("Clinic/Visits.md")
        val older = Chosen(path, FrameEntry("- 2026-12-21 checkup"))
        val task = TurnTask("cancel the checkup").answered("Which one?", "- 2026-12-21 checkup", chosen = older)
        val notes = mapOf(path.value to "- 2026-12-21 checkup\n- 2026-12-22 checkup")

        val frame = frameOf(task.goingOn("and yesterday's"), notes, "the checkup", note = "Visits")

        assertEquals(listOf(null, emptyList<String>()), listOf(frame?.entry, askedOf("- 2026-12-22 checkup", frame)))
    }

    @Test
    fun `a note chosen and renamed is still the one meant, though another keeps the first name`() = runTest {
        val home = RelativePath("Home/Finances.md")
        val asked = TurnTask("rename the budget to Finances")
        val task = asked.answered("Which one?", "Home/Budget", chosen = Chosen(home))

        val frame = frameOf(
            task.goingOn("better Money"),
            notesOf(listOf(home.value, "Work/Budget.md")),
            "the budget",
            "note"
        )

        assertEquals(listOf(home, false), listOf(frame?.meant, frame?.isGuessed))
    }

    // The measurement of 2026-12-25: a note from all that is said of meetings was held to the template Meeting.
    @Test
    fun `a note whose name is one word among others is not settled`() = runTest {
        val notes = notesOf(listOf("Templates/Meeting.md", "Areas/Deep work.md"))
        val task = TurnTask("sum up what my notes say about focus time vs meetings")

        val several = frameOf(task, notes, "focus time vs meetings", "note")
        val named = frameOf(TurnTask("tag the meeting template"), notes, "the meeting template", "note")

        assertEquals(listOf(null, RelativePath("Templates/Meeting.md")), listOf(several?.meant, named?.meant))
    }

    // The fifth review, 2026-12-26: "Milk", told to "To what?", was taken for the line to change.
    @Test
    fun `an answer is a line only when it is one of the lines the question offered`() = runTest {
        val path = RelativePath("Home/Shopping.md")
        val list = mapOf(path.value to "- Almond drink\n- Milk\n- Bread")
        val task = TurnTask("change the almond drink on my shopping list")

        val answered = listOf(
            task.answered("To what?", "Milk"),
            task.answered("To what?", "- Milk"),
            task.answered("To what?", "- Milk", listOf("- Milk", "- Oat milk")),
            task.answered("Which one?", "- Milk", listOf("- Milk", "- Bread"))
        )

        assertEquals(
            listOf("- Almond drink", "- Almond drink", "- Almond drink", "- Milk"),
            answered.map { frameOf(it, list, "almond drink", note = "Shopping")?.entryOf(path)?.line }
        )
    }

    // The fourth review, 2026-12-26: of thirty, one not offered was taken out unasked.
    @Test
    fun `every line that fits is open, and only those offered are cut`() = runTest {
        val log = "Clinic/Year.md" to (1..30).joinToString("\n") { "- checkup $it" }

        val frame = frameOf(TurnTask("cancel the checkup"), mapOf(log), "the checkup", note = "Year")

        assertEquals(listOf(30, 12, true), listOf(frame?.openEntries?.size, frame?.options?.size, frame?.isCut))
    }

    @Test
    fun `a day said finds its note past those the model is shown`() = runTest {
        val days = (1..22).map { "Meetings/2026-12-${it.toString().padStart(2, '0')} Meeting.md" }
        val task = TurnTask("tag yesterday's meeting as done")

        assertEquals(
            RelativePath(days.last()),
            frameOf(task, notesOf(days), "yesterday's meeting", "note")?.meant
        )
    }

    private companion object {
        const val TODAY = "2026-12-23"
        val SHOWN = Regex("^N\\d+ ")
    }
}
