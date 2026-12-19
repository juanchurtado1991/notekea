package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.writing.CardMaker
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.PageProblem
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's clip of two pages, 2026-12-07: one could not be kept and the whole proposal failed. A change that
 * cannot be written is left out and said under the card; the others are still proposed.
 */
class ProposalLeftOutTest {
    private val clipper = object : WebPageClipper {
        override suspend fun clip(url: String): Outcome<NoteDraft, PageProblem> = if (url == DOCS) {
            Outcome.Success(
                value = NoteDraft(path = RelativePath(value = "Docs.md"), text = "# Docs")
            )
        } else {
            Outcome.Failure(error = PageProblem.NOT_ARTICLE)
        }

        override suspend fun sectionOf(
            url: String,
            language: String?
        ): Outcome<SectionAsked, PageProblem> = Outcome.Failure(error = PageProblem.REFUSED)

        override suspend fun counted(
            url: String,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<SectionAsked, PageProblem> = Outcome.Failure(error = PageProblem.REFUSED)

        override suspend fun clipSection(
            url: String,
            isEvery: Boolean,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<List<NoteDraft>, PageProblem> = Outcome.Failure(error = PageProblem.REFUSED)
    }

    private val engine = FakeLlmEngine()
    private val failed = ActionProblem.Failed(
        error = ChatError.Model(error = LlmError.EngineFailed)
    )
    private val store = FakeNoteContentStore()
    private val ghost = RelativePath(value = "Ghost.md")

    private val check = ProposalCheck(
        checkPlan = CheckPlanUseCase(),
        composeNotes = ComposeNotesUseCase(
            llmEngine = engine,
            noteTextCache = NoteTextCache(contentStore = store),
            notesReader = GhostTextNotesReader(),
            clipper = clipper,
            cardMaker = CardMaker { _, _, _ -> Outcome.Failure(error = failed) }
        )
    )

    private val notArticle = ActionProblem.PageFailed(
        reason = PageProblem.NOT_ARTICLE,
        url = REPOSITORY
    )

    private fun clipsOf(vararg urls: String) = AgentProposal(
        steps = urls.map {
            PlannedStep(
                kind = ActionKind.CLIP_URL,
                fields = mapOf(ActionField.URL to it)
            )
        }
    )

    private suspend fun endOf(vararg urls: String): AgentStep = endOf(proposal = clipsOf(*urls))

    private suspend fun endOf(proposal: AgentProposal): AgentStep = check.stepOf(
        proposal = proposal,
        unreadable = emptyList(),
        task = "clip $REPOSITORY and $DOCS, and write a summary of Ghost",
        vault = ProposalVault(
            path = VAULT,
            notes = listOf(entry(path = ghost.value)),
            openNote = null
        ),
        report = {}
    )

    @Test
    fun `a page that cannot be kept is left out and said, the others still proposed`() = runTest {
        val proposed = endOf(REPOSITORY, DOCS) as AgentStep.Proposed

        assertEquals(
            expected = listOf<Any?>(
                listOf(DOCS),
                notArticle
            ),
            actual = listOf(proposed.steps.map { it.url }, proposed.leftOut)
        )
    }

    @Test
    fun `nothing that can be kept stops the turn with why`() = runTest {
        assertEquals(
            expected = AgentStep.Stopped(problem = notArticle),
            actual = endOf(REPOSITORY)
        )
    }

    // The review of 2026-12-07: the model failing is no change left out; it ends the turn, whatever was written.
    @Test
    fun `the model failing ends the turn`() = runTest {
        store.texts[ghost] = "# Ghost\n\nA serializer."

        val cards = PlannedStep(
            kind = ActionKind.MAKE_CARDS,
            fields = mapOf(ActionField.NOTE to "Ghost")
        )

        val ended = endOf(proposal = AgentProposal(steps = clipsOf(DOCS).steps + cards))

        assertEquals(
            expected = AgentStep.Stopped(problem = failed),
            actual = ended
        )
    }

    private companion object {
        const val REPOSITORY = "https://github.com/ghost/serializer"
        const val DOCS = "https://ghost.github.io/docs/"
    }
}
