package app.notekea.shell.di

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.templates.TodayNote
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.replies.VaultFindings
import app.notekea.feature.chat.domain.sources.SourceSites
import app.notekea.feature.chat.domain.writing.CardMaker
import app.notekea.feature.chat.domain.writing.ChartMaker
import app.notekea.feature.chat.domain.writing.PageReader
import app.notekea.feature.chat.domain.writing.WebPageClipper
import app.notekea.feature.editor.domain.blocks.HandCards
import app.notekea.feature.settings.domain.NoteTrash
import app.notekea.feature.settings.domain.SettingsHelpSource
import app.notekea.feature.sync.domain.VaultEdits
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.watch.SharedFileWatcher
import app.notekea.feature.vault.domain.VaultImporter
import app.notekea.shell.data.SettingsWorkspaceStore
import app.notekea.shell.data.SyncVaultImporter
import app.notekea.shell.data.chat.CardsForChat
import app.notekea.shell.data.chat.ChartsForChat
import app.notekea.shell.data.chat.ClipsForChat
import app.notekea.shell.data.chat.SettingsHelpFromGuide
import app.notekea.shell.data.chat.SourceSitesForChat
import app.notekea.shell.data.chat.SuggestionsForChat
import app.notekea.shell.data.chat.VaultActionFinder
import app.notekea.shell.data.chat.VaultActionRunner
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.domain.WorkspaceStore
import app.notekea.shell.presentation.onboarding.OnboardingViewModel
import app.notekea.shell.presentation.workspace.WorkspaceTools
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module

val shellModule = module {
    single<WorkspaceStore> { SettingsWorkspaceStore(settings = get(), dispatchers = get()) }

    factoryOf(::GetNoteCoverUseCase)
    factoryOf(::WorkspaceTools)
    factoryOf(::VaultActionFinder)

    single<VaultEdits> { VaultEdits(get<SharedFileWatcher>()::changesIn) }

    single<CardMaker> { CardsForChat(makeCards = get()) }

    single<ChartMaker> { ChartsForChat(codec = get(), contentStore = get(), files = get()) }

    factoryOf(::SuggestionsForChat) bind VaultFindings::class

    single<TodayNote> {
        val openDailyNote = get<OpenDailyNoteUseCase>()

        TodayNote { vaultPath ->
            (openDailyNote(vaultPath = vaultPath) as? Outcome.Success)?.value?.path
        }
    }

    single<HandCards> { HandCards(CardFormat::handAdded) }

    singleOf(::ClipsForChat) binds arrayOf(PageReader::class, WebPageClipper::class)
    singleOf(::SourceSitesForChat) bind SourceSites::class

    single<SettingsHelpSource> { SettingsHelpFromGuide(answerHelp = get(), conventions = get()) }

    single<NoteTrash> {
        val trash = get<Trash>()

        NoteTrash { vaultPath, path ->
            trash.moveToTrash(vaultPath = vaultPath, path = path) is Outcome.Success
        }
    }

    single<VaultImporter> { SyncVaultImporter(vaultSyncs = get()) }

    single { ChatVaultChanges() }

    singleOf(::VaultActionRunner) bind ActionRunner::class

    viewModel { parameters ->
        WorkspaceViewModel(vaultPath = parameters.get(), tools = get())
    }

    viewModelOf(::OnboardingViewModel)
}
