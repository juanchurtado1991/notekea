package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.FakePageBrowser
import app.notekea.core.web.domain.PageBrowser
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.context.StepMemory
import app.notekea.feature.chat.domain.finish.ProposalCheck
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.language.FakeReplyLines
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.replies.HelpGuideSource
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import app.notekea.feature.chat.domain.writing.WebPageClipper
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock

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
            GhostModelJson(),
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
