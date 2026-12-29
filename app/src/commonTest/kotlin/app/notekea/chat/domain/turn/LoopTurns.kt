package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.FakeReplyLines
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
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.web.domain.FakePageBrowser
import app.notekea.core.web.domain.PageBrowser
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock

/**
 * The loop as its tests run it: [engine] answers, [cache] holds the notes and [toolsets] are the test's own; the
 * guide, the proposal's checks and the clock are the app's. What a test varies besides is named: [frames],
 * [stepMemory], the [clipper] a proposal's clips are read with, the app's [helpGuide],
 * the [vaultSettings], where it works ([workContext]) and the browser its pages are read with ([pageBrowser]).
 */
fun loopTurn(
    engine: LlmEngine,
    cache: NoteTextCache,
    toolsets: Toolsets,
    frames: FrameSource = FrameSource.NONE,
    stepMemory: StepMemory? = null,
    clipper: WebPageClipper? = null,
    helpGuide: HelpGuideSource? = null,
    vaultSettings: VaultSettingsReader? = null,
    workContext: CoroutineContext = EmptyCoroutineContext,
    pageBrowser: PageBrowser = FakePageBrowser()
): RunTurnUseCase = RunTurnUseCase(
    engine,
    toolsets,
    VaultGuide(cache),
    ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(
            engine,
            cache,
            GhostTextNotesReader(),
            clipper
        )
    ),
    Clock.System,
    GhostModelJson(),
    pageBrowser,
    stepMemory,
    vaultSettings = vaultSettings,
    frames = frames,
    helpGuide = helpGuide,
    workContext = workContext,
    replyLines = FakeReplyLines()
)
