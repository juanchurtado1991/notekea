package app.notekea.chat.di

import app.notekea.chat.data.BundledHelpGuideSource
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.TurnFrames
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.loop.LoopTools
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.replies.AnswerHelpUseCase
import app.notekea.chat.domain.replies.ConverseUseCase
import app.notekea.chat.domain.replies.DescribeVaultUseCase
import app.notekea.chat.domain.replies.HelpGuideSource
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.chat.domain.tools.lookup.PagePassages
import app.notekea.chat.domain.turn.RunTurnUseCase
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.TextNotesReader
import app.notekea.chat.presentation.ResourceReplyLines
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.AppDispatchers
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val chatModule = module {
    factory<ReplyLines> { ResourceReplyLines() }
    factoryOf(::PassageSearch)
    factoryOf(::CheckPlanUseCase)

    factoryOf(::ComposeNotesUseCase)
    factoryOf(::ConverseUseCase)
    factoryOf(::AnswerFromPagesUseCase)
    factoryOf(::VaultGuide)

    factoryOf(::ProposalCheck)

    singleOf(::PagePassages)
    factoryOf(::LoopTools)
    factory { get<LoopTools>().toolsets() }
    factoryOf(::TaskFramer)
    factory<FrameSource> { TurnFrames(get(), get(), get()) }

    factory {
        RunTurnUseCase(
            llmEngine = get(),
            toolsets = get(),
            vaultGuide = get(),
            proposal = get(),
            clock = get(),
            modelJson = get(),
            pageBrowser = get(),
            stepMemory = getOrNull(),
            sourceSites = getOrNull(),
            vaultSettings = getOrNull(),
            frames = get(),
            helpGuide = get(),
            workContext = get<AppDispatchers>().default,
            replyLines = get()
        )
    }

    factoryOf(::TurnRouter)
    factoryOf(::AnswerHelpUseCase)
    factoryOf(::DescribeVaultUseCase)
    factoryOf(::CompactChatUseCase)
    factory<TextNotesReader> { GhostTextNotesReader() }
    factory<ModelJson> { GhostModelJson() }
    single<HelpGuideSource> { BundledHelpGuideSource(dispatchers = get()) }

    viewModelOf(::ChatViewModel)
}
