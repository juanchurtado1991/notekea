package app.notekea.chat.di

import app.notekea.chat.data.BundledHelpGuideSource
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.finish.RelatedLinkCheck
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.TurnFrames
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
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.presentation.ResourceReplyLines
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The chat: the agent's loop on the whole vault, answers from a note or a folder, and its panel. */
val chatModule = module {
    factory<ReplyLines> { ResourceReplyLines() }
    factoryOf(::PassageSearch)
    factoryOf(::CheckPlanUseCase)

    factory {
        ComposeNotesUseCase(
            llmEngine = get(),
            noteTextCache = get(),
            notesReader = get(),
            clipper = get(),
            cardMaker = get(),
            chartMaker = get()
        )
    }

    factoryOf(::ConverseUseCase)
    factoryOf(::AnswerFromPagesUseCase)
    factoryOf(::VaultGuide)

    factory {
        ProposalCheck(
            checkPlan = get(),
            composeNotes = get(),
            // A link only between notes related in meaning, as the Related panel finds them.
            linkCheck = RelatedLinkCheck(findRelated = get(), noteTextCache = get())
        )
    }

    factoryOf(::PagePassages)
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
            // Bound on the desktop (`SqliteStepMemory`); elsewhere the loop drops what does not fit, as before.
            stepMemory = getOrNull(),
            // The vault's own web sources, trusted by definition (`docs/agent-web.md`).
            sourceSites = getOrNull(),
            vaultSettings = getOrNull(),
            // Which notes the task means, said before the turn (`docs/agent-frame.md`).
            frames = get(),
            // A "how do I" of no topic of the app's guide is a question for the notes, not help with the app.
            helpGuide = get()
        )
    }

    factoryOf(::TurnRouter)
    factoryOf(::AnswerHelpUseCase)
    factoryOf(::DescribeVaultUseCase)
    factoryOf(::CompactChatUseCase)
    factory<TextNotesReader> { GhostTextNotesReader() }
    factory<ModelJson> { GhostModelJson() }
    single<HelpGuideSource> { BundledHelpGuideSource(dispatchers = get()) }

    viewModel { parameters ->
        ChatViewModel(
            vaultPath = parameters.get(),
            converse = get(),
            answerHelp = get(),
            describeVault = get(),
            conventions = get(),
            compactChat = get(),
            actionRunner = get(),
            localCalendar = get(),
            clock = get(),
            historyStore = get(),
            clipboard = get(),
            llmEngine = get(),
            answerFromPages = get(),
            runTurn = get(),
            router = get(),
            preferencesStore = get(),
            replyLines = get(),
            sourceSites = get(),
            documentReader = get()
        )
    }
}
