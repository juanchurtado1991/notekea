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
    // the note and the line that write [note] and [line]; none of them when null.
    private suspend fun frameOf(
        task: TurnTask,
        notes: Map<String, String>,
        words: String,
        thing: String = "item",
        note: String? = null,
        line: String? = null
    ): TaskFrame? {
        notes.forEach { (path, text) ->
            store.texts[RelativePath(path)] = text
            if (text.isNotEmpty()) index.putBody(embedder, RelativePath(path), text)
        }

        engine.reply = { messages ->
            when (messages.first().text) {
                FramePrompts.COUNT -> """{"count":"one","words":"$words","which":"","thing":"$thing"}"""
                FramePrompts.PICK -> pickOf(messages.last().text, note)
                FramePrompts.ENTRY -> pickOf(messages.last().text, line)
                else -> ""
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
    fun `a line that writes only some of the words is not settled, and the model may pick none`() = runTest {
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
    fun `a line picked by some of the words is meant and forced on no change`() = runTest {
        val home = mapOf("Home/Payments.md" to "- Water bill 40\n- Rent 900")
        val task = TurnTask("raise the monthly water bill")
        val frame = frameOf(task, home, "the monthly water bill", note = "Payments", line = "Water")
        val path = RelativePath("Home/Payments.md")

        assertEquals(
            listOf(FrameEntry("- Water bill 40"), null),
            listOf(frame?.entryOf(path), frame?.settledEntryOf(path))
        )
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
    fun `a short word is another thing than the one chosen before`() = runTest {
        val path = "Home/Payments.md"
        val home = mapOf(path to "- Rent 900\n- Gym 30\n- Gas 20")
        val rent = Chosen(RelativePath(path), FrameEntry("- Rent 900"))
        val chosen = TurnTask("raise the rent").answered("Which one?", "- Rent 900", chosen = rent)

        val frame = frameOf(chosen.goingOn("and the gym"), home, "the gym", note = "Payments", line = "Gym")

        assertEquals(FrameEntry("- Gym 30"), frame?.entry)
    }

    @Test
    fun `a short word tells a line apart, in any language`() = runTest {
        val spese = mapOf("Casa/Spese.md" to "- Affitto 700\n- Gas 45\n- Luce 80")

        val frame = frameOf(TurnTask("porta il gas a 50"), spese, "gas", note = "Spese")

        assertEquals(FrameEntry("- Gas 45"), frame?.settledEntryOf(RelativePath("Casa/Spese.md")))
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
            listOf(asked?.options, frameOf(answered, week, "water the plants", note = "Week")?.settledEntryOf(path))
        )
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
        val SHOWN = Regex("^[NE]\\d+ ")
    }
}
