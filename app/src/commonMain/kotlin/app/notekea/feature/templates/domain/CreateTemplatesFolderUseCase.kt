package app.notekea.feature.templates.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createMissingFolders
import app.notekea.core.notes.domain.settings.VaultSettingsReader

/** Written whole, never created empty first: the watcher lists a new file at once and would insert nothing. */
class CreateTemplatesFolderUseCase(
    private val vaultSettingsReader: VaultSettingsReader,
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    suspend operator fun invoke(
        vaultPath: String,
        exampleName: String,
        exampleText: String
    ): Outcome<RelativePath, NotesError> {
        val settings = vaultSettingsReader.templatesOrDefault(vaultPath)

        val folder = RelativePath(settings.folder)

        createMissingFolders(
            noteFileOperations,
            vaultPath,
            folder
        )?.let {
            return it
        }

        val example = noteFileOperations.placeOf(vaultPath, folder.child(exampleName + RelativePath.MARKDOWN_EXTENSION))

        val hasExample = noteFileOperations.exists(vaultPath, example)

        if (hasExample) return Outcome.Success(example)

        return noteContentStore
            .write(
                vaultPath = vaultPath,
                path = example,
                content = exampleText
            ).map { example }
    }
}
