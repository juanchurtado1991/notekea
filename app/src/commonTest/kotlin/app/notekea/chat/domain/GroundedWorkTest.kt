package app.notekea.chat.domain

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.UrlsNamed
import app.notekea.chat.domain.finish.AgentProposal
import app.notekea.chat.domain.finish.GroundedSteps
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.Placeholders
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat's work is written from what it read (the developer's smoke of 2026-11-14: asked for a table of a pasted
 * contract's pros and cons, it read the note that only embeds the document and wrote examples to replace).
 */
class GroundedWorkTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val note = RelativePath(value = "Contract/contract.md")
    private val document = RelativePath(value = "Contract/terms.docx")

    private val notes = listOf(
        entry(path = note.value),
        entry(path = document.value)
    )

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = cache,
        notesReader = GhostTextNotesReader()
    )

    private val planned = listOf(
        PlannedStep(
            kind = ActionKind.WRITE_FROM_NOTES,
            fields = mapOf(
                ActionField.TITLE to "Pros and cons",
                ActionField.TEXT to "a table of pros and cons"
            ),
            notes = listOf("Contract/contract")
        )
    )

    private fun script(written: List<String>) {
        val bodies = ArrayDeque(elements = written)

        engine.reply = { messages ->
            val asked = messages.first().text
            if (asked.startsWith("You write the body")) bodies.removeFirst() else "NOT_FOUND"
        }
    }

    private fun bodyPrompts(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(prefix = "You write the body") }
        .map { messages ->
            messages.joinToString(separator = "\n") { it.text }
        }

    @Test
    fun `a body of placeholders is written again, and refused when it comes back the same`() =
        runTest {
            store.texts[note] = TERMS
            script(written = listOf(FILLER, TABLE))

            val step = ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(note),
                title = "Pros and cons",
                text = "a table"
            )

            val first = compose(step, "a table of the contract", VAULT, notes)
            script(written = listOf(FILLER, FILLER))
            val second = compose(step, "a table of the contract", VAULT, notes)

            assertEquals(
                expected = listOf(true, Outcome.Failure(error = ActionProblem.NotBacked)),
                actual = listOf(
                    TABLE in (first as Outcome.Success).value.content.single().text,
                    second
                )
            )
        }

    @Test
    fun `text in brackets the notes write is no placeholder, and the body is written once`() =
        runTest {
            store.texts[note] = LAUNCH
            script(written = listOf(LAUNCH))

            val written = compose(
                ActionStep(
                    kind = ActionKind.WRITE_FROM_NOTES,
                    notes = listOf(note),
                    title = "Milestones",
                    text = "a table"
                ),
                "a table of the milestones",
                VAULT,
                notes
            )

            assertEquals(
                expected = listOf(true, 1),
                actual = listOf(
                    LAUNCH in (written as Outcome.Success).value.content.single().text,
                    bodyPrompts().size
                )
            )
        }

    @Test
    fun `a figure the notes do not write has the body written again, told which`() = runTest {
        store.texts[note] = TERMS
        script(written = listOf("The deposit is 4500 dollars.", TABLE))

        compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(note),
                title = "Pros and cons",
                text = "a table"
            ),
            "a table of the contract",
            VAULT,
            notes
        )

        assertEquals(
            expected = true,
            actual = "figures the notes do not write: 4500" in bodyPrompts().last()
        )
    }

    // Code review, 2026-11-14: thirty long notes asked for 6,600 tokens of digests, and a long source for more
    // output than the 4,096-token context has left.
    @Test
    fun `many long notes and a long source are written within the model's context`() = runTest {
        val many = (1..30).map { RelativePath(value = "Folder/Note $it.md") }
        many.forEach { store.texts[it] = "A fact about the lease. ".repeat(n = 40) }
        script(written = listOf(SUMMARY))

        compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = many,
                title = "Summary",
                text = "a summary"
            ),
            "summarize them",
            VAULT,
            many.map { entry(path = it.value) }
        )

        val digests = engine
            .options
            .dropLast(n = 1)
            .sumOf { it.maxTokens }

        val written = engine.options.last().maxTokens

        val read = engine.generated.last().sumOf { it.text.length } / 3

        assertEquals(
            expected = listOf(30, true, true),
            actual = listOf(engine.options.size - 1, digests <= 2_200, written + read <= 4_096)
        )
    }

    // `docs/agent-loop.md`, step 2: 12,000 characters are 3,000 tokens, more than a 4,096 context reads at once and
    // well within the 8,192 the loop is given where the machine has them.
    @Test
    fun `a document the model's context holds is read whole, and digested only where it does not fit`() =
        runTest {
            val long = RelativePath(value = "Folder/Long.md")
            store.texts[long] = "A fact about the lease. ".repeat(n = 500)
            script(written = List(size = 4) { SUMMARY })

            val step = ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(long),
                title = "Summary",
                text = "a summary"
            )

            compose(step, "summarize it", VAULT, listOf(entry(path = long.value)))
            val narrow = engine.generated.size

            engine.readiness = Outcome.Success(
                value = LlmModelInfo(contextTokens = 16_384)
            )

            compose(step, "summarize it", VAULT, listOf(entry(path = long.value)))

            assertEquals(
                expected = listOf(3, 1, true),
                actual = listOf(
                    narrow,
                    engine.generated.size - narrow,
                    engine.generated.last().last().text.contains(
                        other = store.texts.getValue(long).trim()
                    )
                )
            )
        }

    // The code review of 2026-12-01: a source longer than its share of digests was read only to that share.
    @Test
    fun `a source longer than its share of digests is read to its end`() = runTest {
        val long = RelativePath(value = "Folder/Long.md")
        store.texts[long] = "A fact about the lease. ".repeat(n = 3_750) + "The deposit comes back in May."
        script(written = listOf(SUMMARY))

        compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(long),
                title = "Summary",
                text = "a summary"
            ),
            "summarize it",
            VAULT,
            listOf(entry(path = long.value))
        )

        val digested = engine
            .generated
            .dropLast(n = 1)
            .map { it.last().text }

        assertEquals(
            expected = listOf(true, true),
            actual = listOf(
                digested.size <= 10,
                digested.any {
                    "comes back in May" in it
                }
            )
        )
    }

    // The code review of 2026-12-01: a placeholder was told by its words, so "(TBD)" a note writes was one.
    @Test
    fun `placeholders and unbacked figures are told from a text taken from the notes`() {
        assertEquals(
            expected = listOf(true, true, false, false, listOf("4500"), emptyList<String>()),
            actual = listOf(
                Placeholders.isIn(
                    text = "| (Insertar pros de contrato) | (Insertar contras) |",
                    sources = listOf(TERMS)
                ),
                Placeholders.isIn(
                    text = "## Risks\n- [Your first risk]\n",
                    sources = listOf(TERMS)
                ),
                Placeholders.isIn(
                    text = "| Launch | (TBD) |",
                    sources = listOf("Launch date (tbd)")
                ),
                Placeholders.isIn(text = TABLE, sources = listOf(TERMS)),
                BackedFigures.missingIn(
                    text = "It lasts 12 months and costs 4500.",
                    sources = listOf(TERMS)
                ),
                BackedFigures.missingIn(
                    text = "Ceilings of 2,6 m, 12 months, 3 rooms.",
                    sources = listOf("The ceiling is 2.60 m high. $TERMS")
                )
            )
        )
    }

    // The code review of 2026-12-02: written from the request alone, a note "listing my unpaid invoices" was the
    // model's own invention, with nothing to check it against.
    @Test
    fun `a note written from no note and no page is not written, and says what is missing`() =
        runTest {
            val step = ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                title = "Unpaid invoices",
                text = "a list of the unpaid invoices"
            )

            val written = compose(step, "make a note listing my unpaid invoices", VAULT, notes)

            assertEquals(
                expected = listOf<Any>(
                    Outcome.Failure(
                        error = ActionProblem.Missing(
                            kind = ActionKind.WRITE_FROM_NOTES,
                            field = ActionField.NOTES
                        )
                    ),
                    0
                ),
                actual = listOf(written, engine.generated.size)
            )
        }

    // The review of 2026-12-19 (L2): a note of pasted text, made in a turn that read a note, was written from that
    // note by the model, and the card proposed its text in place of the person's.
    @Test
    fun `a new note of pasted text stays the person's text, whatever the turn read`() {
        val made = PlannedStep(
            kind = ActionKind.CREATE_NOTE,
            fields = mapOf(
                ActionField.TITLE to "Lease terms",
                ActionField.TEXT to "the lease terms pasted"
            )
        )

        fun kindOf(task: String): ActionKind = GroundedSteps
            .of(proposal = AgentProposal(steps = listOf(made)), read = listOf(note), task = task)
            .steps
            .single()
            .kind

        assertEquals(
            expected = listOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES),
            actual = listOf(
                kindOf(task = "make a note Lease terms with this:\n$TERMS"),
                kindOf(task = "make a note Lease terms about the contract")
            )
        )
    }

    @Test
    fun `a file of the vault planned as a page to clip is left to the step that reads it`() {
        val clip = PlannedStep(
            kind = ActionKind.CLIP_URL,
            fields = mapOf(ActionField.URL to "Contract/terms.docx")
        )

        assertEquals(
            expected = planned,
            actual = UrlsNamed.shaped(
                steps = listOf(clip) + planned,
                request = "a table of the contract I pasted"
            )
        )
    }

    private companion object {
        // Longer than the line or two that may only say the notes lack it, which is asked about.
        val SUMMARY = "A summary of the lease, as its notes tell it. ".repeat(n = 8).trim()
        const val TERMS = "The lease lasts 12 months. Rent is 950 dollars a month, paid on day 5."
        const val TABLE =
            "| Pros | Cons |\n| --- | --- |\n| A lease of 12 months | Rent of 950 dollars |"
        const val LAUNCH = "| Milestone | Date |\n| --- | --- |\n| Launch | (TBD) |"
        const val FILLER =
            "| Pros | Cons |\n| --- | --- |\n| (Insert the pros here) | (Insert the cons here) |"
    }
}
