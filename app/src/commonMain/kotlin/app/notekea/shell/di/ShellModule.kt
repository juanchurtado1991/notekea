package app.notekea.shell.di

import app.notekea.cards.domain.CardFormat
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.replies.VaultFindings
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.writing.CardMaker
import app.notekea.chat.domain.writing.ChartMaker
import app.notekea.chat.domain.writing.PageReader
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.templates.TodayNote
import app.notekea.editor.domain.HandCards
import app.notekea.settings.domain.NoteTrash
import app.notekea.settings.domain.SettingsHelpSource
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
import app.notekea.shell.domain.GetSidePanelUseCase
import app.notekea.shell.domain.SaveSidePanelUseCase
import app.notekea.shell.domain.WorkspaceStore
import app.notekea.shell.presentation.onboarding.OnboardingViewModel
import app.notekea.shell.presentation.workspace.WorkspaceTools
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.sync.domain.VaultEdits
import app.notekea.tree.domain.FileWatcher
import app.notekea.tree.domain.OpenDailyNoteUseCase
import app.notekea.tree.domain.Trash
import app.notekea.vault.domain.VaultImporter
import kotlinx.coroutines.flow.map
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * The window around the features: its panes, tabs and side panel, kept per vault.
 */
val shellModule = module {
    single<WorkspaceStore> { SettingsWorkspaceStore(settings = get(), dispatchers = get()) }

    factoryOf(::GetNoteCoverUseCase)
    factoryOf(::WorkspaceTools)
    factoryOf(::GetSidePanelUseCase)
    factoryOf(::SaveSidePanelUseCase)
    factoryOf(::VaultActionFinder)

    // Sync commits after a pause in the vault's changes, which the tree's watcher sees.
    single<VaultEdits> {
        val watcher = get<FileWatcher>()
        VaultEdits { vaultPath -> watcher.watch(vaultPath = vaultPath).map { } }
    }

    single<CardMaker> { CardsForChat(makeCards = get()) }

    single<ChartMaker> { ChartsForChat(codec = get(), contentStore = get(), files = get()) }

    factory<VaultFindings> {
        SuggestionsForChat(
            findSuggestions = get(),
            vaultSettingsReader = get(),
            localCalendar = get(),
            clock = get(),
            dispatchers = get()
        )
    }

    // Today's daily note for the suggestions' Move to today, opened as the tree opens it.
    single<TodayNote> {
        val openDailyNote = get<OpenDailyNoteUseCase>()

        TodayNote { vaultPath ->
            (openDailyNote(vaultPath = vaultPath) as? Outcome.Success)?.value?.path
        }
    }

    // A card written by hand in the editor, in the cards' own format.
    single<HandCards> { HandCards(CardFormat::handAdded) }

    single<PageReader> { get<ClipsForChat>() }
    single<WebPageClipper> { get<ClipsForChat>() }

    single<SourceSites> {
        SourceSitesForChat(
            search = get(),
            noteContentStore = get(),
            localCalendar = get(),
            clock = get()
        )
    }

    single<SettingsHelpSource> { SettingsHelpFromGuide(answerHelp = get(), conventions = get()) }

    // Settings → Chat memory's Forget everything trashes Memory.md as the vault tree trashes a note.
    single<NoteTrash> {
        val trash = get<Trash>()

        NoteTrash { vaultPath, path ->
            trash.moveToTrash(vaultPath = vaultPath, path = path) is Outcome.Success
        }
    }

    single {
        ClipsForChat(
            fetcher = get(),
            extractor = get(),
            clipWebPage = get(),
            findSection = get(),
            clipSection = get(),
            describeSection = get(),
            localCalendar = get(),
            clock = get()
        )
    }

    single<VaultImporter> { SyncVaultImporter(vaultSyncs = get()) }

    // One for the app, as the runner is: the chat's moves reach the window of their vault (code review 2026-12-11).
    single { ChatVaultChanges() }

    singleOf(::VaultActionRunner) bind ActionRunner::class

    viewModel { parameters ->
        WorkspaceViewModel(
            vaultPath = parameters.get(),
            tools = get()
        )
    }

    viewModelOf(::OnboardingViewModel)
}
