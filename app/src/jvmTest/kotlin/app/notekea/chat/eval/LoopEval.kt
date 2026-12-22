package app.notekea.chat.eval

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.data.SqliteStepMemory
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.TurnFrames
import app.notekea.chat.domain.loop.LoopTools
import app.notekea.chat.domain.loop.StepRecall
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.turn.RunTurnUseCase
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.PageProblem
import app.notekea.chat.domain.writing.PageReader
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.core.web.domain.WebSearchProvider
import app.notekea.search.eval.EvalVault
import kotlin.time.Clock

/** The one loop (`docs/agent-loop.md`, step 5) over an evaluation vault, with the real models; offline by default. */
internal object LoopEval {
    fun loopOf(
        engine: LlmEngine,
        embedder: TextEmbedder,
        indexed: EvalVault,
        runner: ActionRunner,
        pageReader: PageReader = OFFLINE_PAGES,
        webSearch: WebSearchProvider = OFFLINE_SEARCH,
        clipper: WebPageClipper? = null,
        trace: EvalTrace? = null
    ): RunTurnUseCase {
        val cache = NoteTextCache(indexed.store)

        val passageSearch = PassageSearch(embedder, indexed.index, cache, engine)
        val vaultGuide = VaultGuide(cache)

        val index = indexed.index
        val pages = pagePassagesOf(engine, embedder, index)

        val tools = LoopTools(
            engine,
            passageSearch,
            cache,
            runner,
            pageReader,
            pages,
            JetBrainsMarkdownLinkFinder(),
            webSearch
        )

        return RunTurnUseCase(
            engine,
            tools.toolsets(),
            vaultGuide,
            ProposalCheck(
                CheckPlanUseCase(),
                ComposeNotesUseCase(engine, cache, GhostTextNotesReader(), clipper)
            ),
            Clock.System,
            GhostModelJson(),
            SqliteStepMemory().takeIf {
                System.getProperty("notekea.stepmemory") != "off"
            },
            // -PstepMemory=fold shows only the last results whole, to measure folding again; it is off
            // (docs/agent-loop.md, "A memory of the turn's steps").
            StepRecall.WHOLE_LAST.takeIf {
                System.getProperty("notekea.stepmemory") == "fold"
            },
            frames = framesOf(engine, passageSearch, vaultGuide, trace)
        )
    }

    // The app's frames, kept by the trace when there is one so a report can say each task's frame.
    private fun framesOf(
        engine: LlmEngine,
        passageSearch: PassageSearch,
        vaultGuide: VaultGuide,
        trace: EvalTrace?
    ): FrameSource {
        val frames = TurnFrames(
            TaskFramer(engine, GhostModelJson()),
            passageSearch,
            vaultGuide
        )

        return trace?.framed(frames) ?: frames
    }

    private val OFFLINE_PAGES = PageReader { Outcome.Failure(PageProblem.OFFLINE) }
    private val OFFLINE_SEARCH = WebSearchProvider { _, _ ->
        Outcome.Failure(WebSearchProblem.OFFLINE)
    }
}
