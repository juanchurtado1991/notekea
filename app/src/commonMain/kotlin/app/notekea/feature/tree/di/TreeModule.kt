package app.notekea.feature.tree.di

import app.notekea.feature.tree.data.SettingsBookmarkStore
import app.notekea.feature.tree.data.SettingsTreePreferencesStore
import app.notekea.feature.tree.data.SqlDelightNoteMetadataCache
import app.notekea.feature.tree.domain.bookmarks.BookmarkStore
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.CreateFolderUseCase
import app.notekea.feature.tree.domain.files.DuplicateNoteUseCase
import app.notekea.feature.tree.domain.files.FollowLinkUseCase
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase
import app.notekea.feature.tree.domain.tree.FlattenTreeUseCase
import app.notekea.feature.tree.domain.tree.TreePreferencesStore
import app.notekea.feature.tree.domain.watch.NoteMetadataCache
import app.notekea.feature.tree.domain.watch.ObserveVaultTreeUseCase
import app.notekea.feature.tree.presentation.tags.TagPickerViewModel
import app.notekea.feature.tree.presentation.viewmodel.DailyNoteTools
import app.notekea.feature.tree.presentation.viewmodel.NewNoteTools
import app.notekea.feature.tree.presentation.viewmodel.VaultTreeViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val treeModule = module {
    single<NoteMetadataCache> { SqlDelightNoteMetadataCache(database = get(), dispatchers = get()) }

    single<TreePreferencesStore> {
        SettingsTreePreferencesStore(settings = get(), dispatchers = get())
    }

    single<BookmarkStore> { SettingsBookmarkStore(settings = get(), dispatchers = get()) }

    factoryOf(::OpenDailyNoteUseCase)
    factoryOf(::ApplyTemplateUseCase)
    factoryOf(::DailyNoteTools)
    factoryOf(::NewNoteTools)
    factoryOf(::CreateFolderUseCase)
    factoryOf(::DuplicateNoteUseCase)
    factoryOf(::MoveEntryUseCase)

    factoryOf(::FlattenTreeUseCase)
    factoryOf(::FollowLinkUseCase)
    factoryOf(::ObserveVaultTreeUseCase)

    viewModel { parameters ->
        VaultTreeViewModel(
            vaultPath = parameters.get(),
            platformConventions = get(),
            observeVaultTree = get(),
            flattenTree = get(),
            newNotes = get(),
            createFolder = get(),
            renameEntry = get(),
            trash = get(),
            fileRevealer = get(),
            fileOpener = get(),
            days = get(),
            bookmarkStore = get(),
            updateLinksAfterRename = get(),
            followLink = get(),
            treePreferencesStore = get(),
            noteTextCache = get()
        )
    }

    viewModel { TagPickerViewModel() }
}
