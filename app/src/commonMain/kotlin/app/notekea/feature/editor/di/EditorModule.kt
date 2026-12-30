package app.notekea.feature.editor.di

import app.notekea.feature.editor.data.SettingsEditorPreferencesStore
import app.notekea.feature.editor.domain.attachments.AttachFileUseCase
import app.notekea.feature.editor.domain.note.EditorPreferencesStore
import app.notekea.feature.editor.domain.note.GetNoteStatsUseCase
import app.notekea.feature.editor.domain.note.ObserveNoteOnDiskUseCase
import app.notekea.feature.editor.domain.note.RenameAndUpdateLinksUseCase
import app.notekea.feature.editor.domain.note.SaveNoteUseCase
import app.notekea.feature.editor.presentation.attachments.AttachmentTools
import app.notekea.feature.editor.presentation.noteinfo.NoteInfoTools
import app.notekea.feature.editor.presentation.properties.PropertyTools
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val editorModule = module {
    single<EditorPreferencesStore> {
        SettingsEditorPreferencesStore(settings = get(), dispatchers = get())
    }

    factoryOf(::PropertyTools)
    factoryOf(::NoteInfoTools)
    factoryOf(::GetNoteStatsUseCase)
    factoryOf(::AttachFileUseCase)
    factoryOf(::AttachmentTools)
    factoryOf(::ObserveNoteOnDiskUseCase)
    factoryOf(::SaveNoteUseCase)
    factoryOf(::RenameAndUpdateLinksUseCase)

    viewModel { parameters ->
        EditorViewModel(
            vaultPath = parameters.get(),
            noteContentStore = get(),
            noteFileOperations = get(),
            saveNote = get(),
            observeNoteOnDisk = get(),
            renameEntry = get(),
            attachmentTools = get(),
            fillTemplate = get(),
            propertyTools = get(),
            noteInfoTools = get(),
            keepUnsavedText = get(),
            draftStore = get(),
            handCards = get()
        )
    }
}
