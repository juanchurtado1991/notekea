package app.notekea.chat.domain.guards

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.CandidateLines
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.Wording
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a change touches is marked among its alikes, and the person is asked by how many are marked. */
class ChangeMarksTest {
    private val engine = FakeLlmEngine()
    private val texts = mutableMapOf<RelativePath, String>()
    private val read = mutableSetOf<RelativePath>()

    private val marks = ChangeMarks(
        MarkQuestion(engine, GhostModelJson()),
        DailyNoteCheck(null),
        OneOrMore(engine, GhostModelJson()),
        FrameQuestions(engine, GhostModelJson())
    ) { _, notes ->
        val paths = notes.map { it.file.path }
        read += paths
        texts.filterKeys { it in paths }
    }

    // What the model says a request in Dutch is in English; null when the request is in English too.
    private var translated: Wording? = null

    // The model marks each thing shown that holds one of [fits], and no other.
    private fun mark(vararg fits: String) {
        engine.reply = { messages ->
            val own = translated?.let { "Dutch" } ?: ENGLISH

            when (messages.first().text) {
                FramePrompts.LANGUAGES -> """{"note":"$ENGLISH","request":"$own"}"""
                FramePrompts.TRANSLATE -> """{"request":"${translated?.request}","words":"${translated?.thing}"}"""
                else -> marked(messages.last().text, fits)
            }
        }
    }

    private fun marked(asked: String, fits: Array<out String>): String = asked
        .substringBefore("\n\nRequest: ")
        .lines()
        .drop(1)
        .joinToString(",", "{", "}") { line ->
            val mark = if (fits.any { it in line }) "yes" else "no"
            "\"${line.substringBefore(':')}\":\"$mark\""
        }

    // What the model was asked, once.
    private fun question(): String = engine.generated
        .single()
        .last()
        .text

    private fun client(name: String, city: String): NoteEntry {
        val properties = listOf(NoteProperty("city", PropertyValue.Text(city)))
        return entry("Clients/$name.md", metadata = NoteMetadata.NONE.copy(properties = properties))
    }

    private val clients = listOf(client("Fjord", "Bergen"), client("Harbor", "Bergen"), client("Nilsson", "Oslo"))
    private val harbor = clients[1].file.path

    // The end of a turn that tags the note of Harbor, which the model picked by itself when [isGuessed].
    private fun tagged(
        task: TurnTask = TurnTask("ponle la etiqueta vip al cliente de Bergen"),
        isGuessed: Boolean = true,
        count: FrameCount = FrameCount.ONE,
        notes: List<NoteEntry> = clients,
        isFramed: Boolean = true,
        lastNotes: List<String> = emptyList()
    ): TurnState {
        val target = FrameTarget(harbor, isGuessed = isGuessed)
        val frame = if (isFramed) TaskFrame(listOf(target), count, listOf(harbor)) else null
        val tools = listOf(ProposeTool())
        val state = RulesOfApp.stateOf(task.said, tools, notes, frame, task = task, lastNotes = lastNotes)
        val fields = mapOf(ActionField.TAG to "vip")
        state.turn.work.change(PlannedStep(ActionKind.ADD_TAG, fields, listOf("Clients/Harbor")))
        return state
    }

    private suspend fun askedAt(state: TurnState): List<String> = marks
        .of(state, emptyList())
        ?.choices
        .orEmpty()
        .keys
        .toList()

    @Test
    fun `a note the model picked is asked about when another is marked too, and not when it is alone or none is`() =
        runTest {
            val asked = listOf(listOf("Bergen"), listOf("Harbor"), listOf("Nilsson"), emptyList()).map { fits ->
                mark(*fits.toTypedArray())
                askedAt(tagged())
            }

            engine.reply = { "Harbor" }

            assertEquals(
                listOf(
                    listOf("Clients/Fjord", "Clients/Harbor"),
                    emptyList(),
                    listOf("Clients/Nilsson", "Clients/Harbor"),
                    emptyList(),
                    emptyList()
                ),
                asked + listOf(askedAt(tagged()))
            )
        }

    @Test
    fun `a note changed that no word of the request named is the model's pick as much as one it chose`() = runTest {
        mark("Bergen")
        assertEquals(listOf("Clients/Fjord", "Clients/Harbor"), askedAt(tagged(isFramed = false)))
    }

    @Test
    fun `with no frame the only note of the last answer is the one meant, and one of several is asked about`() =
        runTest {
            mark("Bergen")
            val last = listOf("Clients/Harbor", "Clients/Fjord")
            val task = TurnTask("ponle la etiqueta vip")

            val asked = listOf(
                tagged(task, isFramed = false, lastNotes = last.take(1)),
                tagged(task, isFramed = false, lastNotes = last),
                tagged(task, isFramed = false, lastNotes = last.drop(1)),
                tagged(task, lastNotes = last.take(1))
            ).map { askedAt(it) }

            assertEquals(listOf(emptyList<String>()) + List(3) { last.reversed() }, asked)
        }

    @Test
    fun `the same change to several notes asks which when the request is of one, and none of it settled`() = runTest {
        val fjord = PlannedStep(ActionKind.ADD_TAG, mapOf(ActionField.TAG to "vip"), listOf("Clients/Fjord"))

        suspend fun askedOfTwo(state: TurnState): List<String> {
            state.turn.work.change(fjord)
            return askedAt(state)
        }

        val asked = listOf(
            tagged(),
            tagged(isGuessed = false),
            tagged(count = FrameCount.SEVERAL),
            tagged(isFramed = false)
        ).map { askedOfTwo(it) }

        assertEquals(
            listOf(listOf("Clients/Harbor", "Clients/Fjord")) + List(3) { emptyList() } to 0,
            asked to engine.generated.size
        )
    }

    @Test
    fun `a note one change is to is looked at whatever else the turn does`() = runTest {
        mark("Bergen")
        val state = tagged()
        state.turn.work.change(PlannedStep(ActionKind.REMEMBER, mapOf(ActionField.TEXT to "I'm vegetarian")))
        val added = mapOf(ActionField.NOTE to "Clients/Harbor", ActionField.TEXT to "milk")
        val beside = tagged().also { it.turn.work.remove { true } }
        beside.turn.work.change(PlannedStep(ActionKind.APPEND_TEXT, added))
        beside.turn.work.change(PlannedStep(ActionKind.REMEMBER, mapOf(ActionField.TEXT to "I'm vegetarian")))

        assertEquals(
            List(2) { listOf("Clients/Fjord", "Clients/Harbor") },
            listOf(state, beside).map { askedAt(it) }
        )

        // One note added to another and then changed is no doubt of which of the two.
        mark()
        val two = tagged()
        two.turn.work.change(PlannedStep(ActionKind.APPEND_TEXT, added + (ActionField.NOTE to "Clients/Fjord")))
        assertEquals(emptyList(), askedAt(two))
    }

    @Test
    fun `the notes are shown as they were measured, each with its properties and its first line`() = runTest {
        texts[harbor] = "# Harbor\nBread by the docks."
        mark()
        askedAt(tagged())

        val shown = "The notes:\n1: Clients/Fjord — city: Bergen\n" +
            "2: Clients/Harbor — city: Bergen; Bread by the docks.\n3: Clients/Nilsson — city: Oslo\n\n" +
            "Request: ponle la etiqueta vip al cliente de Bergen"

        assertEquals(
            listOf(listOf(MarkQuestion.Things.NOTES.instructions, shown)),
            engine.generated.map { asked -> asked.map { it.text } }
        )
    }

    @Test
    fun `nothing is asked of the model when the words, a click or an answer settled the note, or several are meant`() =
        runTest {
            mark("Bergen")
            val task = TurnTask("tag the client in Bergen")
            val options = listOf("Clients/Fjord", "Clients/Harbor")

            val asked = listOf(
                tagged(isGuessed = false),
                tagged(task.answered("Which one?", options[1], options, Chosen(harbor))),
                tagged(task.answered("Which one?", "the one by the docks", options, offered = listOf(Chosen(harbor)))),
                tagged(count = FrameCount.EVERY)
            ).map { askedAt(it) }

            assertEquals(List(4) { emptyList<String>() } to 0, asked to engine.generated.size)
        }

    @Test
    fun `after an answer in words, another note changed is asked about with those offered before and the rest`() =
        runTest {
            mark("Suppliers", "Oslo")
            val berg = entry("Suppliers/Berg.md")
            val offered = listOf(Chosen(berg.file.path))
            val task = TurnTask("tag the client").answered("Which?", "Oslo's", listOf("Berg"), offered = offered)

            assertEquals(
                listOf("Clients/Nilsson", "Suppliers/Berg", "Clients/Harbor"),
                askedAt(tagged(task, notes = clients + berg))
            )

            val tasks = listOf("Home", "Work", "Garden").map { listOfTasks(it, "Call Ana") }
            mark("Call Ana")
            val home = listOf(Chosen(tasks[0].file.path, FrameEntry("- [ ] Call Ana")))
            val said = TurnTask(ITALIAN).answered("Quale?", "quella", listOf("- [ ] Call Ana"), offered = home)

            assertEquals(
                listOf("Home", "Work", "Garden").map { "- [ ] Call Ana (Journal/$it)" }.toSet(),
                askedAt(ticked(ITALIAN, "la chiamata", tasks.drop(1) + tasks.take(1), task = said)).toSet()
            )
        }

    @Test
    fun `of a folder of thousands only the notes one question holds are read and shown`() = runTest {
        engine.isBounded = true
        mark("Client 0001", "Harbor")
        val many = (1..5_000).map { client("Client ${it.toString().padStart(4, '0')}", "Bergen") }

        val asked = askedAt(tagged(notes = many + clients))
        val shown = question().lines().size - 3

        assertEquals(
            listOf(listOf("Clients/Client 0001", "Clients/Harbor"), true),
            listOf(asked, shown in 2 until LlmModelInfo.DEFAULT_CONTEXT_TOKENS / 10 && read.size <= shown + 1)
        )
    }

    // The end of a turn on [request], its thing said by [thing], that changes [line] of a note of [body].
    private fun changed(request: String, thing: String, body: String, vararg line: String): TurnState {
        val path = RelativePath("Home/Plan.md")
        texts[path] = body
        val note = candidate(path.value).copy(entries = NoteEntries.of(body), body = body.lines())
        val lines = CandidateLines.of(Wording(thing, request), note, listOf(note), null)
        val target = FrameTarget(path, note.entries, lines = lines)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(path), thing, isOfLine = true)
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), listOf(entry(path.value)), frame)

        line.forEach { one ->
            val fields = mapOf(ActionField.NOTE to "Home/Plan", ActionField.LINE to one, ActionField.TEXT to "$one, ok")
            state.turn.work.change(PlannedStep(ActionKind.CHANGE_LINE, fields))
        }

        return state
    }

    // The measurement of 2026-12-28: of several lines that fit, the model marked the one changed, and 24 of 874
    // requests lost their question or the right line of it.
    @Test
    fun `lines the words do not tell apart are all offered, with no marks that could take one away`() = runTest {
        val menu = "# Menu\n- Monday: omelette\n- Thursday: lentil soup\n- Friday: fish soup"
        mark("Thursday")

        val asked = askedAt(changed("make a stew of the soup", "the soup", menu, "- Thursday: lentil soup"))

        assertEquals(
            listOf("- Thursday: lentil soup", "- Friday: fish soup") to 0,
            asked to engine.generated.size
        )
    }

    @Test
    fun `the line the turn was about to change is always offered, however far from today`() = runTest {
        val days = (1..28).map { "- 2026-11-${it.toString().padStart(2, '0')} session" }
        val far = marks.of(changed("cancel the session", "the session", days.joinToString("\n"), days[0]), emptyList())

        assertEquals(
            listOf(listOf(days[0]) + days.takeLast(11), true),
            listOf(far?.choices?.keys?.toList(), far?.isCut)
        )
    }

    // The bench of 2026-12-28: two paragraphs of a note fitted, and one was changed with nobody asked.
    @Test
    fun `a paragraph is told from the others of its note, whose headings and rules are no lines to choose`() = runTest {
        val table = "| Was | Wann |\n|---|---|\n| Ofen | 10 |"
        val body = "# Umzug\n\nDer Transporter kommt um neun Uhr.\n\n---\n\nDie Helfer kommen um neun Uhr.\n\n$table"
        mark("neun")

        val asked = askedAt(
            changed("neun Uhr ist früh, mach zehn draus", "neun Uhr", body, "Der Transporter kommt um neun Uhr.")
        )

        assertEquals(
            listOf(
                listOf("Der Transporter kommt um neun Uhr.", "Die Helfer kommen um neun Uhr."),
                "The lines:\n1: Der Transporter kommt um neun Uhr. (Umzug)\n" +
                    "2: Die Helfer kommen um neun Uhr. (Umzug)\n3: | Ofen | 10 | (Umzug)"
            ),
            listOf(asked, question().substringBefore("\n\n"))
        )
    }

    @Test
    fun `no line is marked when the request's words tell it`() = runTest {
        val table = "| Item | Cost |\n|---|---|\n| Curtain | 35 |\n| Lamp | 9 |\n| Total | 44 |"
        mark("Lamp")
        val asked = askedAt(changed("the curtain was 40", "the curtain", table, "| Curtain | 35 |"))
        assertEquals(emptyList<String>() to 0, asked to engine.generated.size)
    }

    @Test
    fun `the same question is asked once, and a turn asks two of lines at most`() = runTest {
        engine.reply = { "" }
        val state = changed("quita lo de la sopa", "lo de la sopa", "Rice\n\nSoup\n\nFish", "Soup", "Fish")
        repeat(2) { askedAt(state) }
        val once = engine.generated.size

        state.marks.clear()
        (1..MarkQuestion.MOST).forEach { state.marks["${MarkQuestion.Things.LINES.name}\n$it"] = emptyMap() }
        askedAt(state)

        assertEquals(listOf(1, 1), listOf(once, engine.generated.size))
    }

    @Test
    fun `the list an item goes to is marked however many calls the notes used`() = runTest {
        texts[harbor] = "# Harbor\n\n## Bread\n- rye\n\n## Drinks\n- water"
        mark("Harbor", "Drinks")
        val state = tagged()
        val added = mapOf(ActionField.NOTE to "Clients/Harbor", ActionField.TEXT to "- lemonade")
        state.turn.work.change(PlannedStep(ActionKind.APPEND_TEXT, added))

        val asked = askedAt(state)
        val item = state.turn.work.changes
            .last()

        assertEquals(
            listOf(emptyList<String>(), "## Drinks\n- lemonade", 3),
            listOf(asked, item[ActionField.TEXT], engine.generated.size)
        )
    }

    // A note of open [tasks], as the vault knows it.
    private fun listOfTasks(name: String, vararg tasks: String): NoteEntry {
        val path = "Journal/$name.md"
        texts[RelativePath(path)] = tasks.joinToString("\n") { "- [ ] $it" }
        val known = tasks.map { NoteTask(3, 9, it, false) }
        return entry(path, metadata = NoteMetadata.NONE.copy(tasks = known))
    }

    // The end of a turn on [request] that marks the first [count] tasks of the first of [notes] done, a note picked by
    // the model alone.
    private fun ticked(
        request: String,
        thing: String,
        notes: List<NoteEntry>,
        count: Int = 1,
        task: TurnTask = TurnTask(request)
    ): TurnState {
        val path = notes.first().file.path
        val body = texts.getValue(path)
        val note = candidate(path.value).copy(entries = NoteEntries.of(body), body = body.lines())
        val lines = CandidateLines.of(Wording(thing, request), note, listOf(note), null)
        val target = FrameTarget(path, note.entries.take(1), isGuessed = true, lines = lines)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(path), thing, isOfLine = true)
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), notes, frame, task = task)
        val tasks = notes.first().metadata.tasks

        tasks.take(count).forEach { task ->
            val fields = mapOf(ActionField.NOTE to path.bare(), ActionField.TEXT to task.text)
            state.turn.work.change(PlannedStep(ActionKind.COMPLETE_TASK, fields))
        }

        return state
    }

    @Test
    fun `a task done is asked about with the one another note has, each told by its note`() = runTest {
        val weeks = listOf(
            listOfTasks("Week 40", "Water the plants", "Call Leo"),
            listOfTasks("Week 41", "Water the plants", "Return the drill")
        )

        val line = "- [ ] Water the plants"
        mark("plants")

        listOf(Wording("the plants", WATERED) to null, Wording("de planten", DUTCH) to WATERED).forEach { (own, said) ->
            translated = said?.let { Wording("the plants", it) }
            val asked = marks.of(ticked(own.request, own.thing, weeks), emptyList())

            assertEquals(
                listOf(40, 41).associate {
                    "$line (Journal/Week $it)" to Chosen(RelativePath("Journal/Week $it.md"), FrameEntry(line))
                },
                asked?.choices
            )

            // Offered by its note, it is the same task once the person answers in words.
            val offered = asked?.choices.orEmpty()
            val answered = TurnTask(own.request)
                .answered("Which one?", "week 40", offered.keys.toList(), offered = offered.values.toList())

            assertEquals(emptyList(), askedAt(ticked(own.request, own.thing, weeks, task = answered)))
        }
    }

    // The review of 2026-12-28: what the model had told of the words was lost for the tasks of the other notes.
    @Test
    fun `a task told by its translation is told from those of other notes too, with none marked`() = runTest {
        val weeks = listOf(
            listOfTasks("Week 41", "Return the drill", "Call Leo"),
            listOfTasks("Week 40", "Water the plants", "Buy paint")
        )

        // The frame took another line of the note as the one meant.
        texts[weeks[0].file.path] = "- Keys\n" + texts.getValue(weeks[0].file.path)
        translated = Wording("the drill", "i returned the drill, tick it off")
        mark("drill", "plants")

        val asked = askedAt(ticked("ik heb de boor teruggebracht, vink het af", "de boor", weeks))
        val isMarked = engine.generated.any { it.first().text == MarkQuestion.Things.LINES.instructions }
        assertEquals(emptyList<String>() to false, asked to isMarked)
    }

    @Test
    fun `a task another note has twice is told by its note and its headings`() = runTest {
        val known = NoteMetadata.NONE.copy(tasks = listOf(NoteTask(3, 9, "Call Ana", false)))
        val home = entry("Journal/Home.md", metadata = known)
        texts[home.file.path] = "- [ ] Call Ana\n\n# Friday\n- [ ] Call Ana"
        mark("Call Ana")

        val notes = listOf(listOfTasks("Work", "Call Ana"), home)
        val asked = askedAt(ticked("la chiamata è fatta", "la chiamata", notes))

        assertEquals(
            listOf("Journal/Home", "Journal/Home › Friday", "Journal/Work").map { "- [ ] Call Ana ($it)" },
            asked
        )
    }

    @Test
    fun `a task the words tell from every other of the vault costs no question`() = runTest {
        mark("drill")
        val weeks = listOf(listOfTasks("Week 41", "Return the drill"), listOfTasks("Week 40", "Water the plants"))
        val asked = askedAt(ticked("i returned the drill, tick it off", "the drill", weeks))
        assertEquals(emptyList<String>() to 0, asked to engine.generated.size)
    }

    // The measure of 2026-12-28: "the lisbon task is done" had both its tasks marked done.
    @Test
    fun `of one task to mark done, two marked done are asked about, whatever the model replies`() = runTest {
        val trip = listOf(listOfTasks("Lisbon", "Book the flights", "Find a flat"))

        val asked = listOf("flights", "none of them").map { fits ->
            mark(fits)
            askedAt(ticked("la tarea de lisboa ya está, márcala", "la tarea de lisboa", trip, count = 2))
        }

        assertEquals(List(2) { listOf("- [ ] Book the flights", "- [ ] Find a flat") }, asked)
    }

    private companion object {
        const val ITALIAN = "la chiamata è fatta"
        const val ENGLISH = "English"
        const val DUTCH = "de planten hebben water gehad, vink het af"
        const val WATERED = "i watered the plants, tick it off"
    }
}
