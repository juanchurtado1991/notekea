package app.notekea.feature.chat.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.figures.BackedFigures
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.actions.UrlsNamed
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import app.notekea.feature.chat.domain.writing.Placeholders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GroundedWorkTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val note = RelativePath("Contract/contract.md")
    private val document = RelativePath("Contract/terms.docx")

    private val notes = listOf(entry(note.value), entry(document.value))

    private val compose = ComposeNotesUseCase(
        engine,
        cache,
        GhostTextNotesReader(),
        GhostModelJson()
    )

    private val planned = listOf(
        PlannedStep(
            ActionKind.WRITE_FROM_NOTES,
            mapOf(ActionField.TITLE to "Pros and cons", ActionField.TEXT to "a table of pros and cons"),
            listOf("Contract/contract")
        )
    )

    private fun script(written: List<String>) {
        val bodies = ArrayDeque(written)

        engine.reply = { messages ->
            val asked = messages.first().text
            if (asked.startsWith("You write the body")) bodies.removeFirst() else "NOT_FOUND"
        }
    }

    private fun bodyPrompts(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith("You write the body") }
        .map { messages ->
            messages.joinToString("\n") { it.text }
        }

    @Test
    fun `a body of placeholders is written again, and refused when it comes back the same`() = runTest {
        store.texts[note] = TERMS
        script(listOf(FILLER, TABLE))

        val step = ActionStep(
            ActionKind.WRITE_FROM_NOTES,
            listOf(note),
            title = "Pros and cons",
            text = "a table"
        )

        val first = compose(step, TurnTask("a table of the contract"), VAULT, notes)
        script(listOf(FILLER, FILLER))
        val second = compose(step, TurnTask("a table of the contract"), VAULT, notes)

        assertEquals(
            listOf(true, Outcome.Failure(ActionProblem.NotBacked)),
            listOf(
                TABLE in (first as Outcome.Success)
                    .value.content
                    .single()
                    .text,
                second
            )
        )
    }

    @Test
    fun `text in brackets the notes write is no placeholder, and the body is written once`() = runTest {
        store.texts[note] = LAUNCH
        script(listOf(LAUNCH))

        val written = compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(note),
                title = "Milestones",
                text = "a table"
            ),
            TurnTask("a table of the milestones"),
            VAULT,
            notes
        )

        assertEquals(
            listOf(true, 1),
            listOf(
                LAUNCH in (written as Outcome.Success)
                    .value.content
                    .single()
                    .text,
                bodyPrompts().size
            )
        )
    }

    @Test
    fun `a figure the notes do not write has the body written again, told which`() = runTest {
        store.texts[note] = TERMS
        script(listOf("The deposit is 4500 dollars.", TABLE))

        compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(note),
                title = "Pros and cons",
                text = "a table"
            ),
            TurnTask("a table of the contract"),
            VAULT,
            notes
        )

        assertEquals(true, "figures the notes do not write: 4500" in bodyPrompts().last())
    }

    @Test
    fun `a figure made up again in the second writing is told with the note`() = runTest {
        store.texts[note] = TERMS
        script(listOf("The deposit is 4500 dollars.", "The deposit is 4700 dollars."))
        val step = ActionStep(ActionKind.WRITE_FROM_NOTES, listOf(note), title = "Deposit", text = "the deposit")

        val written = compose(step, TurnTask("the deposit of the contract"), VAULT, notes).valueOrNull()

        assertEquals(listOf("4700"), written?.unbacked)
    }

    @Test
    fun `a note with no room for all of it ends where it is whole and says it was cut, one that ended does not`() =
        runTest {
            store.texts[note] = TERMS
            engine.cutsReplies = true
            val fromNote = ActionStep(ActionKind.WRITE_FROM_NOTES, listOf(note), title = "Lease", text = "all of it")
            val fromRequest = ActionStep(ActionKind.CREATE_NOTE, title = "Lease", text = "what a lease is")

            val told = listOf(LONG, SUMMARY).flatMap { written ->
                engine.reply = { written }

                listOf(fromNote, fromRequest).map { step ->
                    val made = compose(step, TurnTask("write about the lease"), VAULT, notes).valueOrNull()

                    val text = made?.content?.single()?.text
                    made?.isCut to text?.trim()?.endsWith("as its notes tell it.")
                }
            }

            assertEquals(listOf(true to true, true to true, false to true, false to true), told)
        }

    @Test
    fun `many long notes and a long source are written within the model's context`() = runTest {
        val many = (1..30).map { RelativePath("Folder/Note $it.md") }
        many.forEach { store.texts[it] = "A fact about the lease. ".repeat(40) }
        script(listOf(SUMMARY))

        compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                many,
                title = "Summary",
                text = "a summary"
            ),
            TurnTask("summarize them"),
            VAULT,
            many.map { entry(it.value) }
        )

        val digests = engine
            .options
            .dropLast(n = 1)
            .sumOf { it.maxTokens }

        val written = engine.options.last().maxTokens

        val read = engine.generated.last().sumOf { it.text.length } / 3

        assertEquals(listOf(30, true, true), listOf(engine.options.size - 1, digests <= 2_200, written + read <= 4_096))
    }

    @Test
    fun `a document the model's context holds is read whole, and digested only where it does not fit`() = runTest {
        val long = RelativePath("Folder/Long.md")
        store.texts[long] = "A fact about the lease. ".repeat(500)
        script(List(4) { SUMMARY })

        val step = ActionStep(
            ActionKind.WRITE_FROM_NOTES,
            listOf(long),
            title = "Summary",
            text = "a summary"
        )

        compose(step, TurnTask("summarize it"), VAULT, listOf(entry(long.value)))
        val narrow = engine.generated.size

        engine.readiness = Outcome.Success(LlmModelInfo(contextTokens = 16_384))

        compose(step, TurnTask("summarize it"), VAULT, listOf(entry(long.value)))

        assertEquals(
            listOf(3, 1, true),
            listOf(
                narrow,
                engine.generated.size - narrow,
                engine.generated
                    .last()
                    .last()
                    .text
                    .contains(store.texts.getValue(long).trim())
            )
        )
    }

    @Test
    fun `a source longer than its share of digests is read to its end`() = runTest {
        val long = RelativePath("Folder/Long.md")
        store.texts[long] = "A fact about the lease. ".repeat(n = 3_750) + "The deposit comes back in May."
        script(listOf(SUMMARY))

        compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(long),
                title = "Summary",
                text = "a summary"
            ),
            TurnTask("summarize it"),
            VAULT,
            listOf(entry(long.value))
        )

        val digested = engine
            .generated
            .dropLast(n = 1)
            .map { it.last().text }

        assertEquals(
            listOf(true, true),
            listOf(
                digested.size <= 10,
                digested.any {
                    "comes back in May" in it
                }
            )
        )
    }

    @Test
    fun `placeholders and unbacked figures are told from a text taken from the notes`() {
        assertEquals(
            listOf(true, true, false, false, listOf("4500"), emptyList<String>()),
            listOf(
                Placeholders.isIn("| (Insertar pros de contrato) | (Insertar contras) |", listOf(TERMS)),
                Placeholders.isIn("## Risks\n- [Your first risk]\n", listOf(TERMS)),
                Placeholders.isIn("| Launch | (TBD) |", listOf("Launch date (tbd)")),
                Placeholders.isIn(TABLE, listOf(TERMS)),
                BackedFigures.missingIn("It lasts 12 months and costs 4500.", listOf(TERMS)),
                BackedFigures.missingIn(
                    "Ceilings of 2,6 m, 12 months, 3 rooms.",
                    listOf("The ceiling is 2.60 m high. $TERMS")
                )
            )
        )
    }

    @Test
    fun `a note written from no note and no page is not written, and says what is missing`() = runTest {
        val step = ActionStep(
            ActionKind.WRITE_FROM_NOTES,
            title = "Unpaid invoices",
            text = "a list of the unpaid invoices"
        )

        val written = compose(step, TurnTask("make a note listing my unpaid invoices"), VAULT, notes)

        assertEquals(
            listOf<Any>(Outcome.Failure(ActionProblem.Missing(ActionKind.WRITE_FROM_NOTES, ActionField.NOTES)), 0),
            listOf(written, engine.generated.size)
        )
    }

    @Test
    fun `a file of the vault planned as a page to clip is left to the step that reads it`() {
        val clip = PlannedStep(ActionKind.CLIP_URL, mapOf(ActionField.URL to "Contract/terms.docx"))

        assertEquals(planned, UrlsNamed.shaped(listOf(clip) + planned, "a table of the contract I pasted"))
    }

    private companion object {
        val SUMMARY = "A summary of the lease, as its notes tell it. ".repeat(8).trim()
        val LONG = "A summary of the lease, as its notes tell it. ".repeat(200)
        const val TERMS = "The lease lasts 12 months. Rent is 950 dollars a month, paid on day 5."
        const val TABLE = "| Pros | Cons |\n| --- | --- |\n| A lease of 12 months | Rent of 950 dollars |"
        const val LAUNCH = "| Milestone | Date |\n| --- | --- |\n| Launch | (TBD) |"
        const val FILLER = "| Pros | Cons |\n| --- | --- |\n| (Insert the pros here) | (Insert the cons here) |"
    }
}
