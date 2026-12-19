package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.replies.HelpGuideSource
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteTextCache
import kotlin.time.Clock

/**
 * The loop as its tests run it: [engine] answers, [cache] holds the notes and [toolsets] are the test's own; the
 * guide, the proposal's checks and the clock are the app's. What a test varies besides is named: [frames],
 * [stepMemory], [wholeLast], the [clipper] a proposal's clips are read with, and the app's [helpGuide].
 */
fun loopTurn(
    engine: LlmEngine,
    cache: NoteTextCache,
    toolsets: Toolsets,
    frames: FrameSource? = null,
    stepMemory: StepMemory? = null,
    wholeLast: Int? = null,
    clipper: WebPageClipper? = null,
    helpGuide: HelpGuideSource? = null
): RunTurnUseCase = RunTurnUseCase(
    llmEngine = engine,
    toolsets = toolsets,
    vaultGuide = VaultGuide(noteTextCache = cache),
    proposal = ProposalCheck(
        checkPlan = CheckPlanUseCase(),
        composeNotes = ComposeNotesUseCase(
            llmEngine = engine,
            noteTextCache = cache,
            notesReader = GhostTextNotesReader(),
            clipper = clipper
        )
    ),
    clock = Clock.System,
    modelJson = GhostModelJson(),
    stepMemory = stepMemory,
    wholeLast = wholeLast,
    frames = frames,
    helpGuide = helpGuide
)
