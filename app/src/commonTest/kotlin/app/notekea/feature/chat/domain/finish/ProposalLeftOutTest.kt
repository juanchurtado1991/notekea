package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.CardMaker
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.feature.chat.domain.writing.PageProgress
import app.notekea.feature.chat.domain.writing.SectionAsked
import app.notekea.feature.chat.domain.writing.WebPageClipper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ProposalLeftOutTest {
    private val clipper = object : WebPageClipper {
        override suspend fun clip(url: String): Outcome<NoteDraft, PageProblem> = if (url == DOCS) {
            Outcome.Success(NoteDraft(RelativePath("Docs.md"), "# Docs"))
        } else {
            Outcome.Failure(PageProblem.NOT_ARTICLE)
        }

        override suspend fun sectionOf(
            url: String,
            language: String?
        ): Outcome<SectionAsked, PageProblem> = Outcome.Failure(PageProblem.REFUSED)

        override suspend fun counted(
            url: String,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<SectionAsked, PageProblem> = Outcome.Failure(PageProblem.REFUSED)

        override suspend fun clipSection(
            url: String,
            isEvery: Boolean,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<List<NoteDraft>, PageProblem> = Outcome.Failure(PageProblem.REFUSED)
    }

    private val engine = FakeLlmEngine()
    private val failed = ActionProblem.Failed(ChatError.Model(LlmError.EngineFailed))
    private val store = FakeNoteContentStore()
    private val ghost = RelativePath("Ghost.md")

    private val check = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(
            engine,
            NoteTextCache(store),
            GhostTextNotesReader(),
            GhostModelJson(),
            clipper,
            CardMaker { _, _, _ -> Outcome.Failure(failed) }
        )
    )

    private val notArticle = ActionProblem.PageFailed(PageProblem.NOT_ARTICLE, REPOSITORY)

    private fun clipsOf(vararg urls: String) = AgentProposal(
        steps = urls.map {
            PlannedStep(ActionKind.CLIP_URL, mapOf(ActionField.URL to it))
        }
    )

    private suspend fun endOf(vararg urls: String): AgentStep = endOf(clipsOf(*urls))

    private suspend fun endOf(proposal: AgentProposal): AgentStep = check.stepOf(
        proposal,
        emptyList(),
        TurnTask("clip $REPOSITORY and $DOCS, and write a summary of Ghost"),
        ProposalVault(
            VAULT,
            listOf(entry(ghost.value)),
            null
        ),
        {}
    )

    @Test
    fun `a page that cannot be kept is left out and said, the others still proposed`() = runTest {
        val proposed = endOf(REPOSITORY, DOCS) as AgentStep.Proposed

        assertEquals(
            listOf<Any?>(listOf(DOCS), listOf(notArticle)),
            listOf(proposed.steps.map { it.url }, proposed.leftOut)
        )
    }

    @Test
    fun `each change left out is said`() = runTest {
        val link = PlannedStep(ActionKind.LINK_NOTES, mapOf(ActionField.NOTE to "Ghost", ActionField.TARGET to "Ghost"))

        val proposed = endOf(AgentProposal(clipsOf(REPOSITORY, DOCS).steps + link)) as AgentStep.Proposed

        assertEquals(listOf(notArticle, ActionProblem.LinkToItself), proposed.leftOut)
    }

    @Test
    fun `a line to remember is still proposed when a change before it is left out`() = runTest {
        val line = PlannedStep(ActionKind.REMEMBER, mapOf(ActionField.TEXT to "I like tea"))
        val proposed = endOf(AgentProposal(clipsOf(REPOSITORY).steps + line)) as AgentStep.Proposed

        assertEquals(
            listOf<Any?>(listOf(ActionKind.REMEMBER), listOf(notArticle)),
            listOf(proposed.steps.map { it.kind }, proposed.leftOut)
        )
    }

    @Test
    fun `nothing that can be kept stops the turn with why`() = runTest {
        assertEquals(AgentStep.Stopped(notArticle), endOf(REPOSITORY))
    }

    @Test
    fun `of a rewrite that rewords a line and a change of that line, the one written second is left out`() = runTest {
        store.texts[ghost] = "The train leaves at nine."
        engine.reply = { "Leaves the train at nine." }

        val change = PlannedStep(
            ActionKind.CHANGE_LINE,
            mapOf(
                ActionField.NOTE to "Ghost",
                ActionField.LINE to "The train leaves at nine.",
                ActionField.TEXT to "The train leaves at ten."
            )
        )

        val rewrite = PlannedStep(
            ActionKind.REWRITE_NOTE,
            mapOf(ActionField.NOTE to "Ghost", ActionField.TEXT to "reorder it")
        )

        val proposed = listOf(listOf(change, rewrite), listOf(rewrite, change)).map {
            endOf(AgentProposal(steps = it)) as AgentStep.Proposed
        }

        assertEquals(
            listOf(
                listOf(ActionKind.CHANGE_LINE) to listOf(ActionProblem.NotKept),
                listOf(ActionKind.REWRITE_NOTE) to listOf(ActionProblem.UnknownLine("The train leaves at nine."))
            ),
            proposed.map { made -> made.steps.map { it.kind } to made.leftOut }
        )
    }

    @Test
    fun `the model failing ends the turn`() = runTest {
        store.texts[ghost] = "# Ghost\n\nA serializer."

        val cards = PlannedStep(ActionKind.MAKE_CARDS, mapOf(ActionField.NOTE to "Ghost"))

        val ended = endOf(AgentProposal(steps = clipsOf(DOCS).steps + cards))

        assertEquals(AgentStep.Stopped(failed), ended)
    }

    private companion object {
        const val REPOSITORY = "https://github.com/ghost/serializer"
        const val DOCS = "https://ghost.github.io/docs/"
    }
}
