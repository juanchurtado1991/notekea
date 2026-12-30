package app.notekea.feature.chat.di

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.chat.data.BundledHelpGuideSource
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.CompactChatUseCase
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.finish.ProposalCheck
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.TaskFramer
import app.notekea.feature.chat.domain.frame.TurnFrames
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.loop.LoopTools
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.replies.AnswerHelpUseCase
import app.notekea.feature.chat.domain.replies.ConverseUseCase
import app.notekea.feature.chat.domain.replies.DescribeVaultUseCase
import app.notekea.feature.chat.domain.replies.HelpGuideSource
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.feature.chat.domain.tools.lookup.PagePassages
import app.notekea.feature.chat.domain.turn.RunTurnUseCase
import app.notekea.feature.chat.domain.understand.TurnRouter
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import app.notekea.feature.chat.domain.writing.TextNotesReader
import app.notekea.feature.chat.presentation.ResourceReplyLines
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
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
