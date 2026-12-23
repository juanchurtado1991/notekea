package app.notekea.templates.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.createMissingFolders
import app.notekea.core.notes.domain.templates.TemplateSettings

/**
 * Creates the vault's templates folder ([TemplateSettings.folder]) with an example template named `exampleName` holding
 * `exampleText`; an example already there is kept. It is written whole, never created empty first: the vault's watcher
 * lists a new file at once, and an empty template would insert nothing. Returns the example's path.
 */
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

        val example = noteFileOperations.placeOf(
            vaultPath,
            folder.child(exampleName + RelativePath.MARKDOWN_EXTENSION)
        )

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
