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
        val cache = NoteTextCache(contentStore = indexed.store)

        val passageSearch = PassageSearch(embedder, indexed.index, cache, engine)
        val vaultGuide = VaultGuide(noteTextCache = cache)

        val index = indexed.index
        val pages = pagePassagesOf(engine = engine, embedder = embedder, index = index)

        val tools = LoopTools(
            llmEngine = engine,
            passageSearch = passageSearch,
            noteTextCache = cache,
            actionRunner = runner,
            pageReader = pageReader,
            pagePassages = pages,
            linkFinder = JetBrainsMarkdownLinkFinder(),
            webSearch = webSearch
        )

        return RunTurnUseCase(
            llmEngine = engine,
            toolsets = tools.toolsets(),
            vaultGuide = vaultGuide,
            proposal = ProposalCheck(
                checkPlan = CheckPlanUseCase(),
                composeNotes = ComposeNotesUseCase(engine, cache, GhostTextNotesReader(), clipper)
            ),
            clock = Clock.System,
            modelJson = GhostModelJson(),
            stepMemory = SqliteStepMemory().takeIf {
                System.getProperty("notekea.stepmemory") != "off"
            },
            // -PstepMemory=fold shows only the last results whole, to measure folding again; it is off
            // (docs/agent-step-memory.md).
            wholeLast = StepRecall.WHOLE_LAST.takeIf {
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
            framer = TaskFramer(llmEngine = engine, modelJson = GhostModelJson()),
            passageSearch = passageSearch,
            vaultGuide = vaultGuide
        )

        return trace?.framed(source = frames) ?: frames
    }

    private val OFFLINE_PAGES = PageReader { Outcome.Failure(error = PageProblem.OFFLINE) }
    private val OFFLINE_SEARCH = WebSearchProvider { _, _ ->
        Outcome.Failure(error = WebSearchProblem.OFFLINE)
    }
}
