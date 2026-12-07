package app.notekea.chat.domain.agent

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionProblem
import app.notekea.chat.domain.plan.CheckPlanUseCase
import app.notekea.chat.domain.plan.ComposeNotesUseCase
import app.notekea.chat.domain.plan.NoteDraft
import app.notekea.chat.domain.plan.PageProblem
import app.notekea.chat.domain.plan.PageProgress
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.plan.SectionAsked
import app.notekea.chat.domain.plan.WebPageClipper
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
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

    private val check = ProposalCheck(
        checkPlan = CheckPlanUseCase(),
        composeNotes = ComposeNotesUseCase(
            llmEngine = FakeLlmEngine(),
            noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
            notesReader = GhostTextNotesReader(),
            clipper = clipper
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

    private suspend fun endOf(vararg urls: String): AgentStep = check.stepOf(
        proposal = clipsOf(*urls),
        unreadable = emptyList(),
        task = "clip $REPOSITORY and $DOCS",
        vault = ProposalVault(path = VAULT, notes = emptyList(), openNote = null),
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

    private companion object {
        const val REPOSITORY = "https://github.com/ghost/serializer"
        const val DOCS = "https://ghost.github.io/docs/"
    }
}
