package app.notekea.chat.domain.guards

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.AppendedText
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where an addition goes is marked: which note, and which of the lists and tables of the note. */
class PlaceMarksTest {
    private val engine = FakeLlmEngine()
    private var body = ""

    private val settings = FakeVaultSettingsReader(
        dailyNotes = DailyNoteSettings("Dagbok", "DD.MM.YYYY", null)
    )

    private val marks = ChangeMarks(
        MarkQuestion(engine, GhostModelJson()),
        DailyNoteCheck(settings),
        OneOrMore(engine, GhostModelJson()),
        FrameQuestions(engine, GhostModelJson())
    ) { _, notes ->
        notes.associate { it.file.path to body }
    }

    // The model marks each thing shown that holds one of [fits], and no other.
    private fun mark(vararg fits: String) {
        engine.reply = { messages ->
            messages
                .last()
                .text
                .substringBefore("\n\nRequest: ")
                .lines()
                .drop(1)
                .joinToString(",", "{", "}") { line ->
                    val mark = if (fits.any { it in line }) "yes" else "no"
                    "\"${line.substringBefore(':')}\":\"$mark\""
                }
        }
    }

    // The end of a turn on [task] that adds each of [texts] to [note], settled by the request unless [isGuessed].
    private fun added(
        task: TurnTask,
        note: RelativePath,
        vararg texts: String,
        kind: ActionKind = ActionKind.APPEND_TEXT,
        isGuessed: Boolean = false
    ): TurnState {
        val frame = TaskFrame(listOf(FrameTarget(note, isGuessed = isGuessed)), FrameCount.ONE, listOf(note))
        val state = RulesOfApp.stateOf(task.said, listOf(ProposeTool()), NOTES, frame, task = task)

        texts.forEach { text ->
            val fields = mapOf(ActionField.NOTE to note.bare(), ActionField.TEXT to text)
            state.turn.work.change(PlannedStep(kind, fields))
        }

        return state
    }

    private fun firstCall(): List<ChatMessage> = engine.generated.first()

    private suspend fun askedAt(state: TurnState): List<String> = marks
        .of(state, emptyList())
        ?.choices
        .orEmpty()
        .keys
        .toList()

    private fun textIn(state: TurnState): String? = state.turn.work.changes
        .single()[ActionField.TEXT]

    private fun textsIn(state: TurnState): List<String?> {
        val changes = state.turn.work.changes
        return changes.map { it[ActionField.TEXT] }
    }

    @Test
    fun `an addition to a note the model picked asks which when another is marked, and goes on when it is alone`() =
        runTest {
            val task = TurnTask("ledig till mötet med Astrid att hon tar med kaffe")

            val asked = listOf(arrayOf("Möte"), arrayOf("Möte 2"), emptyArray()).map { fits ->
                mark(*fits)

                listOf(ActionKind.APPEND_TEXT, ActionKind.ADD_TASK).map { kind ->
                    askedAt(added(task, MEETING, "Astrid tar med kaffe", kind = kind, isGuessed = true))
                }
            }

            val both = listOf("Jobb/Möte 1", "Jobb/Möte 2")
            assertEquals(listOf(List(2) { both }, List(2) { both.reversed() }, List(2) { emptyList() }), asked)
            assertEquals(MarkQuestion.Things.NOTES_ADDED_TO.instructions, firstCall().first().text)
        }

    @Test
    fun `an addition to the note the request names costs no call, nor a look at which note is today's`() = runTest {
        mark("Möte")
        val asked = askedAt(added(TurnTask("lägg kaffe i Möte 1"), MEETING, "kaffe"))
        assertEquals(listOf(emptyList<String>(), 0, 0), listOf(asked, engine.calls, settings.dailyReads))
    }

    // The day is 2026-12-16, and the vault names its days DD.MM.YYYY in Dagbok.
    @Test
    fun `an addition to today's note costs no call, and one to another day's or folder's is asked about`() = runTest {
        body = PARTY
        mark("2026")

        val calls = listOf("Dagbok/16.12.2026.md", "Dagbok/15.12.2026.md", "Resor/16.12.2026.md").map { day ->
            engine.generated.clear()
            askedAt(added(TurnTask("skriv att jag sprang"), RelativePath(day), "- sprang", isGuessed = true)).size to
                engine.calls
        }

        assertEquals(listOf(0 to 0, 2 to 1, 2 to 1), calls)
    }

    @Test
    fun `an item is asked about when several lists are marked or none is, and goes under the one marked alone`() =
        runTest {
            body = PARTY
            val task = TurnTask("festa notuna iki tane daha ekle")

            val ends = listOf(arrayOf("Yemek", "su"), emptyArray(), arrayOf("içecek", "ayran")).map { fits ->
                mark(*fits)
                val state = added(task, LIST, "- limonata")
                askedAt(state) to textIn(state)
            }

            assertEquals(
                listOf(
                    listOf("Yemek", "İçecekler") to "- limonata",
                    listOf("Yemek", "İçecekler") to "- limonata",
                    emptyList<String>() to "## İçecekler\n- limonata"
                ),
                ends
            )

            assertEquals(
                "The lists and tables:\n1: Yemek — - ekmek; - peynir\n2: İçecekler — - su; - ayran\n\n" +
                    "Request: ${task.said}",
                firstCall().last().text
            )

            assertEquals(
                PARTY.replace("- ayran", "- ayran\n- limonata"),
                AppendedText.of(PARTY, ends.last().second.orEmpty()).trimEnd()
            )
        }

    @Test
    fun `an item the turn put under one list, with another marked, is asked about between the two`() = runTest {
        body = PARTY
        mark("ekmek")
        val state = added(TurnTask("ayran ekle"), LIST, "## İçecekler\n- ayran")
        assertEquals(listOf("Yemek", "İçecekler") to "## İçecekler\n- ayran", askedAt(state) to textIn(state))
    }

    @Test
    fun `an item goes under the list the person chose, whatever the turn wrote, with no call`() = runTest {
        body = PARTY
        val drinks = Chosen(LIST, FrameEntry("## İçecekler", "Parti › İçecekler"))
        val task = TurnTask("limonata ekle").answered("Hangisi?", "İçecekler", OFFERED, drinks)

        val texts = listOf("- limonata", "## Yemek\n- limonata").map { text ->
            val state = added(task, LIST, text)
            askedAt(state) to textIn(state)
        }

        assertEquals(List(2) { emptyList<String>() to "## İçecekler\n- limonata" } to 0, texts to engine.calls)
    }

    @Test
    fun `marks that cannot be read ask among every list`() = runTest {
        body = PARTY
        engine.reply = { "Yemek" }
        assertEquals(OFFERED, askedAt(added(TurnTask("limonata ekle"), LIST, "- limonata")))
    }

    @Test
    fun `a row goes in the only table of a note with lists, with no call`() = runTest {
        body = PARTY
        val state = added(TurnTask("Can da geliyor"), LIST, "| Can | 1 |")
        val asked = askedAt(state)

        assertEquals(
            Triple(emptyList(), "## Misafirler\n| Can | 1 |", 0),
            Triple(asked, textIn(state), engine.calls)
        )
    }

    @Test
    fun `an item put under a table, or a row under a list, stays where the turn wrote it, with no call`() = runTest {
        body = "# Tatil\n\n## Bavul\n- çorap\n\n## Misafirler\n| Ad | Kişi |\n|---|---|\n| Ece | 2 |"
        val texts = listOf("## Misafirler\n- Can", "## Bavul\n| Can | 1 |")

        val ends = texts.map { text ->
            val state = added(TurnTask("Can da geliyor"), LIST, text)
            askedAt(state) to textIn(state)
        }

        assertEquals(texts.map { emptyList<String>() to it } to 0, ends to engine.calls)
    }

    // The review of 2026-12-28: with two texts added, neither was looked at.
    @Test
    fun `each of several items goes under the list marked or is asked about, and one that says its list stays`() =
        runTest {
            body = PARTY
            val task = TurnTask("ekmek ve simit ekle")

            val ends = listOf(arrayOf("peynir"), arrayOf("peynir", "ayran")).map { fits ->
                mark(*fits)
                val state = added(task, LIST, "- simit", "## İçecekler\n- çay", "- börek")
                askedAt(state) to textsIn(state)
            }

            assertEquals(
                listOf(
                    emptyList<String>() to listOf("## Yemek\n- simit", "## İçecekler\n- çay", "## Yemek\n- börek"),
                    listOf("simit (Yemek)", "simit (İçecekler)") to listOf("- simit", "## İçecekler\n- çay", "- börek")
                ) to 2,
                ends to engine.calls
            )
        }

    // The review of 2026-12-29: the list chosen for the first item was the second's too, unasked.
    @Test
    fun `a list chosen for one of several items is that one's alone, and the next is asked about`() = runTest {
        body = PARTY
        mark()
        var task = TurnTask("simit ve limonata ekle")

        val ends = listOf("simit (Yemek)", "limonata (İçecekler)", null).map { taken ->
            val state = added(task, LIST, "- simit", "- limonata")
            val which = marks.of(state, emptyList())
            val choices = which?.choices.orEmpty()

            taken?.let {
                val offered = choices.values.toList()
                task = task.answered("Hangisi?", it, choices.keys.toList(), choices.getValue(it), offered)
            }

            choices.keys.toList() to textsIn(state)
        }

        assertEquals(
            listOf(
                listOf("simit (Yemek)", "simit (İçecekler)") to listOf("- simit", "- limonata"),
                listOf("limonata (Yemek)", "limonata (İçecekler)") to listOf("## Yemek\n- simit", "- limonata"),
                emptyList<String>() to listOf("## Yemek\n- simit", "## İçecekler\n- limonata")
            ),
            ends
        )
    }

    @Test
    fun `lists offered before and answered in words are not asked about again`() = runTest {
        body = PARTY
        mark()
        val task = TurnTask("limonata ekle").answered("Hangisi?", "fark etmez", OFFERED, offered = listOf(FOOD))
        assertEquals(emptyList(), askedAt(added(task, LIST, "- limonata")))
    }

    @Test
    fun `what joins no list of the note, or a note whose lists no heading tells apart, costs no call`() = runTest {
        mark("Yemek", "Misafirler")
        val task = TurnTask("bunu partiye ekle")

        val texts = listOf(
            "Parti cumartesi günü.",
            "## Müzik\n- gitar",
            "| Renk | Adet |\n|---|---|\n| Mavi | 3 |",
            "- gitar\n## Müzik\n- davul"
        )

        body = PARTY
        val apart = texts.map { askedAt(added(task, LIST, it)) }
        val tasks = askedAt(added(task, LIST, "- gitar", kind = ActionKind.ADD_TASK))

        val untold = listOf(
            "- balon\n\n$PARTY",
            "$PARTY\n\n# Eski\n## Yemek\n- pasta",
            "# Parti\n## Yemek\n- ekmek\n\n## Notlar\nGeç başlıyor."
        ).map { text ->
            body = text
            askedAt(added(task, LIST, "- gitar"))
        }

        assertEquals(emptyList<String>() to 0, (apart + untold + listOf(tasks)).flatten() to engine.calls)
    }

    private val FakeLlmEngine.calls: Int get() = generated.size

    private companion object {
        val MEETING = RelativePath("Jobb/Möte 1.md")
        val LIST = RelativePath("Ev/Parti.md")

        val NOTES = listOf(
            MEETING.value,
            "Jobb/Möte 2.md",
            "Dagbok/15.12.2026.md",
            "Dagbok/16.12.2026.md",
            "Resor/15.12.2026.md",
            "Resor/16.12.2026.md",
            LIST.value
        ).map { entry(it) }

        val OFFERED = listOf("Yemek", "İçecekler")
        val FOOD = Chosen(LIST, FrameEntry("## Yemek", "Parti › Yemek"))

        const val PARTY = "# Parti\n\n## Yemek\n- ekmek\n- peynir\n\n## İçecekler\n- su\n- ayran\n\n" +
            "## Misafirler\n| Ad | Kişi |\n|---|---|\n| Ece | 2 |"
    }
}
