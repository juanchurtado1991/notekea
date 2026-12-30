package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createUnderFreeName

class CreateFolderUseCase(private val noteFileOperations: NoteFileOperations) {
    suspend operator fun invoke(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): Outcome<RelativePath, NotesError> = createUnderFreeName(
        noteFileOperations,
        vaultPath,
        folder,
        baseName,
        ""
    ) { path -> noteFileOperations.createFolder(vaultPath, path) }
}
