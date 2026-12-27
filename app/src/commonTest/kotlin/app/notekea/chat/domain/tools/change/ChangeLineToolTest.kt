package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `change_line`: the line is found in the note before the card, so the card shows the note's own line; a line the note
 * does not write, several alike, or one already as asked is said to the model and not proposed.
 */
class ChangeLineToolTest {
    private val store = FakeNoteContentStore()
    private val day = RelativePath("Journal/2026-11-20.md")

    private val tool = ChangeLineTool(
        NoteTextCache(store)
    )

    private fun contextOf(
        entry: String? = null,
        section: String = "",
        count: FrameCount = FrameCount.ONE,
        task: TurnTask = TurnTask("move the interview with Ana to 16:00"),
        tasks: List<NoteTask> = listOf(NoteTask(0, 0, "Water", false))
    ) = ToolContext(
        VAULT,
        listOf(entry(day.value, metadata = NoteMetadata.NONE.copy(tasks = tasks))),
        task,
        null,
        frame = TaskFrame(
            listOf(FrameTarget(day, listOfNotNull(entry?.let { FrameEntry(it, section) }))),
            count,
            listOf(day)
        ).takeIf { entry != null || count != FrameCount.ONE }
    )

    private suspend fun said(context: ToolContext, line: String, text: String): String = replyOf(
        tool,
        context,
        "note" to "2026-11-20",
        "line" to line,
        "text" to text
    )

    private suspend fun proposed(context: ToolContext, line: String, text: String): List<String?> {
        val said = said(context, line, text)

        val step = context.work.changes.singleOrNull()

        return listOf(
            said.substringBefore(" The proposal"),
            step?.get(ActionField.LINE),
            step?.get(ActionField.TEXT)
        )
    }

    @Test
    fun `the line is proposed as the note writes it, with its marks kept on the new one`() = runTest {
        store.texts[day] = "# Friday\n- 10:00 Interview with Ana (call)\n- 12:00 Lunch with Leo\n"

        assertEquals(
            listOf(
                "change_line: added.",
                "- 10:00 Interview with Ana (call)",
                "- 16:00 Interview with Ana (call)"
            ),
            proposed(
                contextOf(),
                "10:00 Interview with Ana",
                "16:00 Interview with Ana (call)"
            )
        )
    }

    // "take deep work off my reading list" (practice, 2026-12-16): the line with an empty text was a field left out.
    @Test
    fun `a line called with an empty text is taken out, one not there or with no text at all is not`() = runTest {
        store.texts[day] = "# Friday\n- 12:00 Lunch with Leo\n- Milk\n# Costco\n- Milk\n" +
            "- Pay rent 📅 2026-12-01\n- Pay rent 📅 2027-01-01\n"

        val steps = listOf(
            mapOf("line" to "Lunch with Leo", "text" to ""),
            mapOf("line" to "Dinner with Eva", "text" to ""),
            mapOf("line" to "Lunch with Leo"),
            // The review of 2026-12-16: in two lists, one saying less, and one told apart by its date.
            mapOf("line" to "Milk", "text" to ""),
            mapOf("line" to "Almond milk", "text" to ""),
            mapOf("line" to "- Pay rent 📅 2027-01-01", "text" to "")
        ).map { written ->
            val context = contextOf()

            tool.run(
                ToolCall(
                    tool.name,
                    written + ("note" to "2026-11-20")
                ),
                context
            )

            context.work.changes.map {
                it.kind to it[ActionField.LINE]
            }
        }

        assertEquals(
            listOf(
                listOf(ActionKind.REMOVE_LINE to "- 12:00 Lunch with Leo"),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                listOf(ActionKind.REMOVE_LINE to "- Pay rent 📅 2027-01-01")
            ),
            steps
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "- [ ] Restock gloves" ticked was refused as reading so already.
    @Test
    fun `a task box ticked is a change, its marks alone are not`() = runTest {
        store.texts[day] = "# Friday\n- [ ] Restock gloves in Room 1\n- [ ] Sweep the floor\n"

        assertEquals(
            listOf(
                "change_line: added.",
                "- [ ] Restock gloves in Room 1",
                "- [x] Restock gloves in Room 1"
            ),
            proposed(
                contextOf(),
                "- [ ] Restock gloves in Room 1",
                "- [x] Restock gloves in Room 1"
            )
        )
    }

    // The loop's dev run, 2026-11-19: every time change was called with the new line first and the note's line
    // second, refused as no line, and called again until the steps ran out.
    @Test
    fun `the note's line is found whichever argument holds it, or from the frame's entry when it is miscopied`() =
        runTest {
            store.texts[day] = "# Friday\n- 10:00 Interview with Ana ([[Ana]]).\n- 12:00 Lunch with Leo\n"

            val expected = listOf(
                "change_line: added.",
                "- 10:00 Interview with Ana ([[Ana]]).",
                "- 16:00 Interview with Ana ([[Ana]])."
            )

            val called = listOf(
                proposed(
                    contextOf(),
                    "10:00 Interview with Ana ([[Ana]]).",
                    "10:00 Interview with Ana ([[Ana]]). Bring the notes"
                ).last()
            )

            assertEquals(
                listOf(expected, expected, listOf("- 10:00 Interview with Ana ([[Ana]]). Bring the notes")),
                listOf(
                    proposed(
                        contextOf(),
                        "16:00 Interview with Ana ([[Ana]]).",
                        "10:00 Interview with Ana ([[Ana]])."
                    ),
                    proposed(
                        contextOf("- 10:00 Interview with Ana ([[Ana]])."),
                        "10:00 Interview with Ana at noon ([[Ana]].",
                        "16:00 Interview with Ana ([[Ana]])."
                    ),
                    called
                )
            )
        }

    // The person clicked Ana's: a call that copies it wrong is still hers, one of Leo's own line is of neither.
    @Test
    fun `the entry the person chose is the line taken out, and a call of another line is told so`() = runTest {
        val ana = "- 10:00 Call with Ana"
        store.texts[day] = "# Friday\n$ana\n- 15:00 Call with Leo\n"
        val context = contextOf(ana)

        val others = listOf("", "16:00 Call with Leo").map { said(context, "15:00 Call with Leo", it) }
        val none = context.work.changes
        said(context, "10:00 Call with Anna", "")

        assertEquals(
            listOf(
                List(2) { "change_line: not added. The task means \"$ana\", not \"- 15:00 Call with Leo\"" },
                emptyList<Any>(),
                listOf(ana)
            ),
            listOf(
                others.map { it.substringBefore(": call change_line") },
                none,
                context.work.changes.map { it[ActionField.LINE] }
            )
        )
    }

    // The review of 2026-12-25: the first place was changed, whichever the person meant.
    @Test
    fun `a line written in several places is asked about, and one after another when the task means them all`() =
        runTest {
            store.texts[day] = "- Brot\n# Montag\n- Brot\n# Freitag\n- Brot\n"
            val one = contextOf()
            val all = contextOf(count = FrameCount.EVERY)

            val told = said(one, "- Brot", "- Milch")
            repeat(3) { said(all, "- Brot", "- Milch") }

            assertEquals(
                listOf(
                    "- Brot\n- Brot (Montag)\n- Brot (Freitag)",
                    emptyList<Any>(),
                    listOf("", "Montag", "Freitag")
                ),
                listOf(
                    told.substringAfter("times:\n").substringBefore("\nCall"),
                    one.work.changes,
                    all.work.changes.map { it.section }
                )
            )
        }

    @Test
    fun `a line written twice under one heading is not changed at its first place`() = runTest {
        store.texts[day] = "# Friday\n- Tea\n- Milk\n- Tea\n"
        val context = contextOf("- Tea", "Friday")

        val told = said(context, "- Tea", "- Coffee")

        assertEquals(listOf(true, 0), listOf("rewrite_note" in told, context.work.changes.size))
    }

    @Test
    fun `a line chosen above the first heading is the one taken out`() = runTest {
        store.texts[day] = "- Tea\n# Friday\n- Tea\n"
        val context = contextOf("- Tea")

        said(context, "- Tea", "")

        assertEquals(listOf(""), context.work.changes.map { it.section })
    }

    // The review of 2026-12-25: Friday's ticked, one open copy was left and it was Monday's that was written again.
    @Test
    fun `the line chosen under a heading goes on being it once the proposal ticks it, changes it or takes it out`() =
        runTest {
            store.texts[day] = "# Monday\n- [ ] Water\n# Friday\n- [ ] Water\n"

            val changes = listOf("ticked", "- [ ] Water at 8", "").map { first ->
                val context = contextOf("- [ ] Water", "Friday")
                val tick = CompleteTaskTool(NoteTextCache(store))

                if (first == "ticked") {
                    replyOf(tick, context, "note" to "2026-11-20", "text" to "Water")
                } else {
                    said(context, "- [ ] Water", first)
                }

                said(context, "- [ ] Water", "- [ ] Water at 9")
                context.work.changes.map { it.section to it[ActionField.TEXT] }
            }

            assertEquals(
                listOf(
                    listOf("Friday" to "Water", "Friday" to "- [x] Water at 9"),
                    listOf("Friday" to "- [ ] Water at 9"),
                    listOf("Friday" to null)
                ),
                changes
            )
        }

    @Test
    fun `no line, several alike, or a line already as asked is said and not proposed`() = runTest {
        store.texts[day] = "# Friday\n- 10:00 Call with Ana\n- 15:00 Call with Leo\n"
        val context = contextOf()

        val saids = listOf(
            said(context, "Interview with Ana", "16:00 Interview with Ana"),
            said(context, "Call with", "16:00 Call with"),
            said(context, "10:00 Call with Ana", "- 10:00 Call with Ana")
        )

        assertEquals(
            listOf(
                "change_line: not added. No line of Journal/2026-11-20 reads like \"Interview with Ana\". " +
                    "Its lines:\n- 10:00 Call with Ana\n- 15:00 Call with Leo",
                "change_line: not added. 2 lines of Journal/2026-11-20 read like \"Call with\":\n" +
                    "- 10:00 Call with Ana\n- 15:00 Call with Leo",
                "change_line: not added. The line already reads \"- 10:00 Call with Ana\""
            ),
            saids.map {
                it
                    .substringBefore(delimiter = "\nCall")
                    .substringBefore(": write")
            }
        )

        assertEquals(emptyList(), context.work.changes)
    }

    // The loop's tuned run, 2026-11-19: "baja a 3 el rating" called change_line on "rating: 4" until the steps ran
    // out, and "set date 2026-10-28" wrote the title with a date line under it.
    @Test
    fun `a property and a line with lines added are sent to the tool for them`() = runTest {
        val book = RelativePath("Books/Sapiens.md")
        store.texts[book] = "---\nrating: 4\n---\n# Sapiens\n"

        val context = ToolContext(
            VAULT,
            listOf(
                entry(
                    book.value,
                    metadata = NoteMetadata.NONE.copy(
                        properties = listOf(
                            NoteProperty(
                                "rating",
                                PropertyValue.Number("4")
                            )
                        )
                    )
                )
            ),
            TurnTask("set the rating of Sapiens to 3"),
            null
        )

        val saids = listOf(
            "rating: 4" to "rating: 3",
            "# Sapiens" to "# Sapiens\nDate: 2026-10-28"
        ).map { (line, text) ->
            replyOf(tool, context, "note" to "Sapiens", "line" to line, "text" to text)
                .substringAfter(delimiter = "not added. ")
                .substringBefore(":")
        }

        assertEquals(
            listOf(
                "\"rating\" is a property of the note, not a line of it",
                "text is the one line that takes the line's place. To add lines, call append or add_task; to " +
                    "set a property, set_property."
            ),
            saids
        )
    }

    // The code review of 2026-12-11: "change Coffee to Green tea" in a note with no Coffee proposed "- Tea" changed
    // to "- Coffee", as the new text holds "tea"; and "art" was a line "Party ideas" means.
    @Test
    fun `a line the new text or a part of a word holds is not the line changed`() = runTest {
        store.texts[day] = "# Friday\n- Tea\n- Art\n- Milk\n"
        val context = contextOf()

        val saids = listOf(
            said(context, "Coffee", "Green tea"),
            said(context, "Party ideas", "Party ideas for May")
        )

        assertEquals(
            listOf(
                "change_line: not added. No line of Journal/2026-11-20 reads like \"Coffee\".",
                "change_line: not added. No line of Journal/2026-11-20 reads like \"Party ideas\"."
            ),
            saids.map { it.substringBefore(" Its lines") }
        )

        assertEquals(emptyList(), context.work.changes)
    }

    // The code review of 2026-12-11: the new line written as line, of several lines, replaced one line with them.
    @Test
    fun `a new line of several lines is refused whichever argument holds it`() = runTest {
        store.texts[day] = "# Friday\n- Tea\n- Milk\n"
        val context = contextOf()

        val said = said(context, "- Green tea\n- Lemons", "- Tea")

        assertEquals(
            listOf("change_line: not added. text is the one line that takes the line's place", 0),
            listOf(said.substringBefore(". To add"), context.work.changes.size)
        )
    }

    @Test
    fun `the line exactly as written is the one changed, and one written without its marks is asked about`() = runTest {
        store.texts[day] = "## Milk\n- Milk\n- [ ] Call mom\n- Call mom\n"

        assertEquals(
            listOf(
                listOf("change_line: added.", "- Milk", "- Oat milk"),
                listOf("change_line: added.", "- Call mom", "- Call dad"),
                listOf("change_line: not added. 2 lines of Journal/2026-11-20 read like \"Milk\":\n## Milk\n- Milk")
            ),
            listOf(
                proposed(contextOf(), "- Milk", "- Oat milk"),
                proposed(contextOf(), "- Call mom", "- Call dad"),
                listOf(said(contextOf(), "Milk", "Oat milk").substringBefore("\nCall"))
            )
        )
    }

    @Test
    fun `a line changed twice is one change, from the note's line to the last text`() = runTest {
        store.texts[day] = "# Friday\n- 10:00 Interview with Ana\n"
        val context = contextOf()

        said(context, "- 10:00 Interview with Ana", "- 16:00 Interview with Ana")
        val again = said(context, "- 10:00 Interview with Ana", "- 10:00 Interview with Leo")
        said(context, "- 16:00 Interview with Ana", "- 16:00 Interview with Leo")

        assertEquals(
            listOf(
                "change_line: not added. The proposal already changes \"- 10:00 Interview with Ana\" to " +
                    "\"- 16:00 Interview with Ana\"",
                listOf("- 10:00 Interview with Ana" to "- 16:00 Interview with Leo")
            ),
            listOf(
                again.substringBefore(". If"),
                context.work.changes.map { it[ActionField.LINE] to it[ActionField.TEXT] }
            )
        )
    }

    @Test
    fun `a change called again as it was, its lines either way round, is kept`() = runTest {
        store.texts[day] = "# Friday\n- Tea\n- Milk\n"

        val kept = listOf("- Tea" to "- Coffee", "- Coffee" to "- Tea").map { (line, text) ->
            val context = contextOf()
            repeat(2) { said(context, line, text) }
            context.work.changes.map { it[ActionField.LINE] to it[ActionField.TEXT] }
        }

        assertEquals(List(2) { listOf("- Tea" to "- Coffee") }, kept)
    }

    @Test
    fun `a line changed and then taken out is only taken out`() = runTest {
        store.texts[day] = "# Friday\n- Tea\n- Milk\n- Milk chocolate\n"
        val context = contextOf()

        said(context, "- Tea", "- Coffee")
        said(context, "- Coffee", "")
        said(context, "- Milk", "")
        val gone = said(context, "Milk", "Oat milk")

        assertEquals(
            listOf<Any>(
                listOf(ActionKind.REMOVE_LINE to "- Tea", ActionKind.REMOVE_LINE to "- Milk"),
                "change_line: not added. The proposal already takes out the line \"- Milk\"."
            ),
            listOf(context.work.changes.map { it.kind to it[ActionField.LINE] }, gone)
        )
    }

    @Test
    fun `a task the proposal ticks stays ticked when its line is changed after`() = runTest {
        store.texts[day] = "# Friday\n- [ ] Call mom\n"
        val context = contextOf()
        context.work.change(
            PlannedStep(
                ActionKind.COMPLETE_TASK,
                mapOf(ActionField.NOTE to "2026-11-20", ActionField.TEXT to "Call mom")
            )
        )

        said(context, "- [ ] Call mom", "- [ ] Call mom tonight")

        assertEquals("- [x] Call mom tonight", context.work.changes.last()[ActionField.TEXT])
    }

    private suspend fun ticked(context: ToolContext, text: String): String =
        replyOf(CompleteTaskTool(NoteTextCache(store)), context, "note" to "2026-11-20", "text" to text)

    private fun ToolContext.placed() = work.changes.map { it.section to (it[ActionField.LINE] ?: it[ActionField.TEXT]) }

    // The third review, 2026-12-25: a paragraph is no entry, so the answer was found nowhere and asked again for ever.
    @Test
    fun `a line of any kind is changed where it is said with its headings, as the tool tells it`() = runTest {
        store.texts[day] = "# Montag\nLaune: gut\n- [ ] Water\n# Freitag\nLaune: gut\n- [ ] Water\n"
        val context = contextOf()

        val told = said(context, "Laune: gut", "Laune: schlecht")
        said(context, told.lines().first { "Freitag" in it }, "Laune: schlecht")
        ticked(context, "- [ ] Water (Freitag)")

        assertEquals(listOf<Pair<String?, String?>>("Freitag" to "Laune: gut", "Freitag" to "Water"), context.placed())
        val offered = context.work.offered.last()
        assertEquals(FrameEntry("Laune: gut", "Freitag"), offered.entry)
    }

    // "Delete Milk and Eggs" took Lidl's out unasked: two things are not every copy of one.
    @Test
    fun `a line in several places is asked about too when the task means several things`() = runTest {
        store.texts[day] = "# Lidl\n- Milk\n- [ ] Pay\n# Aldi\n- Milk\n- [ ] Pay\n"
        val context = contextOf(count = FrameCount.SEVERAL)

        said(context, "- Milk", "")
        ticked(context, "Pay")
        val before = context.placed()
        said(context, "- Milk (Aldi)", "")

        assertEquals(emptyList(), before)
        assertEquals(listOf<Pair<String?, String?>>("Aldi" to "- Milk"), context.placed())
    }

    @Test
    fun `two tasks alike under one heading are two changes when the task means them all`() = runTest {
        store.texts[day] = "# Home\n- [ ] Water\n- [ ] Water\n"
        val context = contextOf(count = FrameCount.EVERY)

        repeat(2) { ticked(context, "Water") }

        assertEquals(List<Pair<String?, String?>>(2) { "Home" to "Water" }, context.placed())
    }

    @Test
    fun `another task is not ticked in place of the one chosen, done already`() = runTest {
        store.texts[day] = "# Home\n- [x] Water\n- [ ] Sweep\n"
        val context = contextOf("- [x] Water", "Home")

        val told = ticked(context, "Sweep")

        assertEquals(listOf(true, 0), listOf("The task means \"- [x] Water\"" in told, context.work.changes.size))
    }

    @Test
    fun `a task written in a block of code is no copy of the one to tick`() = runTest {
        store.texts[day] = "# Home\n- [ ] Water\n```\n- [ ] Water\n```\n"
        val context = contextOf()

        ticked(context, "Water")

        assertEquals(listOf<Pair<String?, String?>>("Home" to "Water"), context.placed())
    }

    @Test
    fun `another line the task names too is changed beside the one settled`() = runTest {
        store.texts[day] = "# Friday\n- Gym 30\n- Interview total 900\n"
        val context = contextOf("- Gym 30", "Friday")

        said(context, "- Interview total 900", "- Interview total 930")

        assertEquals(listOf<Pair<String?, String?>>(null to "- Interview total 900"), context.placed())
    }

    @Test
    fun `a line settled is found under its heading as the proposal renames it`() = runTest {
        store.texts[day] = "# Monday\n- Water\n# Interview\n- Water\n"
        val context = contextOf("- Water", "Interview")

        said(context, "# Interview", "# Call")
        said(context, "- Water", "- Water at 9")

        assertEquals<Pair<String?, String?>>("Call" to "- Water", context.placed().last())
    }

    private val dated = "# Home\n- [ ] Water 📅 2026-12-26\n- [ ] Water 📅 2027-01-02\n"

    // The fourth review, 2026-12-26: two that differ in their dates alone were told, and neither was taken back.
    @Test
    fun `a line told apart by its date alone is taken back as it was told`() = runTest {
        store.texts[day] = dated
        val context = contextOf()

        val told = said(context, "Water", "Water at 9")
        said(context, told.lines().first { "2027" in it }, "")

        assertEquals(listOf<Pair<String?, String?>>("Home" to "- [ ] Water 📅 2027-01-02"), context.placed())
    }

    @Test
    fun `a line of another date is another than the one settled`() = runTest {
        store.texts[day] = dated
        val context = contextOf("- [ ] Water 📅 2026-12-26", "Home")

        val told = said(context, "- [ ] Water 📅 2027-01-02", "")

        assertEquals(listOf(true, 0), listOf("The task means" in told, context.work.changes.size))
    }

    @Test
    fun `a task done already is not another open one that holds its words`() = runTest {
        store.texts[day] = "# Home\n- [x] Water\n- [ ] Water the roses\n"
        val tasks = listOf(NoteTask(1, 0, "Water", true), NoteTask(2, 0, "Water the roses", false))
        val settled = contextOf("- [x] Water", "Home", tasks = tasks)
        val free = contextOf(tasks = tasks)

        listOf(settled, free).forEach { ticked(it, "Water") }

        assertEquals(listOf(0, 0), listOf(settled, free).map { it.work.changes.size })
    }

    // The fifth review, 2026-12-26: the one done hid the one still to do, told apart by its date.
    @Test
    fun `a task still to do is ticked though one done reads the same, unless the done one is meant`() = runTest {
        val texts = listOf("Call mom 📅 2026-12-21", "Call mom", "Call mom 📅 2026-12-28")
        val tasks = texts.mapIndexed { at, text -> NoteTask(at, 0, text, at < 2) }
        store.texts[day] = "# Home\n- [x] ${texts[0]}\n- [x] ${texts[1]}\n- [ ] ${texts[2]}\n"

        val free = contextOf(tasks = tasks)
        val byDate = contextOf(tasks = tasks)
        val settled = contextOf("- [x] Call mom", "Home", tasks = tasks)

        ticked(free, "Call mom")
        ticked(byDate, texts[0])
        ticked(settled, "Call mom")

        assertEquals(
            listOf(listOf(texts[2]), emptyList(), emptyList()),
            listOf(free, byDate, settled).map { context -> context.work.changes.map { it[ActionField.TEXT] } }
        )
    }

    // The sixth review, 2026-12-26: "Bread" copied no line, and the milk powder chosen became "- Bread, 2 loaves".
    @Test
    fun `words of another line are never of the one settled, though they copy none`() = runTest {
        val tasks = listOf(NoteTask(3, 0, "Milk powder", false), NoteTask(4, 0, "Water the plants", false))
        store.texts[day] = "# Shop\n- Milk\n- Bread and butter\n- [ ] Milk powder\n- [ ] Water the plants\n"
        val milk = "change the milk line to 2 cartons"

        suspend fun toldOf(task: String, call: suspend (ToolContext) -> String): Pair<Boolean, List<String?>> {
            val context = contextOf("- [ ] Milk powder", "Shop", task = TurnTask(task), tasks = tasks)
            val told = call(context)
            return ("The task means \"- [ ] Milk powder\"" in told) to
                context.work.changes.map { it[ActionField.LINE] ?: it[ActionField.TEXT] }
        }

        assertEquals(
            listOf(true to emptyList(), false to emptyList(), true to emptyList(), false to listOf("Water the plants")),
            listOf(
                toldOf(milk) { said(it, "Bread", "Bread, 2 loaves") },
                toldOf("$milk and the bread to 2 loaves") { said(it, "Bread", "Bread, 2 loaves") },
                toldOf(milk) { ticked(it, "plants") },
                toldOf("$milk and tick the plants") { ticked(it, "plants") }
            )
        )
    }

    @Test
    fun `a line copied wrong is still the one settled`() = runTest {
        store.texts[day] = "# Shop\n- Milk powder\n- Bread and butter\n"
        val context = contextOf("- Milk powder", "Shop")

        said(context, "- Milk pwder", "- Milk powder, 2 cartons")

        assertEquals(listOf<Pair<String?, String?>>(null to "- Milk powder"), context.placed())
    }

    // The sixth review, 2026-12-26: the tasks were told without their boxes, and the one clicked stood for no line.
    @Test
    fun `several tasks the words fit are told by their text, and each told stands for its line`() = runTest {
        store.texts[day] = "# Home\n- [ ] Ligar à mãe 📅 2026-12-28\n- [ ] Ligar ao dentista\n- [x] Ligar ao banco\n"
        val lines = listOf("- [ ] Ligar à mãe 📅 2026-12-28", "- [ ] Ligar ao dentista")
        val context = contextOf()

        val told = ticked(context, "Ligar").lines().filter { it.startsWith("- ") }
        val offered = context.work.offered.mapNotNull { it.entry }

        assertEquals(
            listOf(
                listOf("- Ligar à mãe 📅 2026-12-28", "- Ligar ao dentista"),
                lines.map { listOf(FrameEntry(it, "Home")) }
            ),
            listOf(told, told.map { option -> LinePlace.copied(offered, option) { it } })
        )
    }

    // The sixth review, 2026-12-26: "The line already reads…", when all that changes is its date.
    @Test
    fun `another date or other marks in the text are a change, and the same text is none`() = runTest {
        store.texts[day] = "# Home\n- [ ] Pay rent 📅 2026-12-01\n"

        val changed = listOf("Pay rent 📅 2027-01-01", "**Pay rent** 📅 2026-12-01", "Pay rent 📅 2026-12-01").map {
            val context = contextOf()
            said(context, "- [ ] Pay rent 📅 2026-12-01", "- [ ] $it")
            context.work.changes.map { step -> step[ActionField.TEXT] }
        }

        assertEquals(
            listOf(
                listOf("- [ ] Pay rent 📅 2027-01-01"),
                listOf("- [ ] **Pay rent** 📅 2026-12-01"),
                emptyList()
            ),
            changed
        )
    }

    @Test
    fun `another line only an earlier message names is not changed for the newest`() = runTest {
        store.texts[day] = "# Friday\n- Gym 30\n- Interview total 900\n"
        val task = TurnTask("move the interview to 16:00").goingOn("put the gym at 40")
        val context = contextOf("- Gym 30", "Friday", task = task)

        said(context, "- Interview total 900", "- Interview total 40")

        assertEquals(emptyList(), context.work.changes)
    }

    @Test
    fun `the headings a line is told with are no part of what it becomes`() = runTest {
        store.texts[day] = "# Montag\nLaune: gut\n# Freitag\nLaune: gut\n"
        val context = contextOf()

        said(context, "Laune: gut (Freitag)", "Laune: schlecht (Freitag)")

        assertEquals("Laune: schlecht", context.work.changes.single()[ActionField.TEXT])
    }
}
