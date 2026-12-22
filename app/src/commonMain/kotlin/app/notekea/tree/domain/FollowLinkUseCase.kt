package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.wikiPath

/**
 * Where a link clicked in a note leads, resolved among `notes` from the note `source` ([LinkResolver]). A wiki link
 * to a name several notes share opens the closest one; one to a missing note creates it where the link says
 * ([wikiPath]), unless it leaves the vault or cannot be a file. A Markdown link to a missing file is reported instead.
 */
class FollowLinkUseCase(
    private val createNote: CreateNoteUseCase,
    private val noteFileOperations: NoteFileOperations,
    private val validateFileName: ValidateFileNameUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Set<RelativePath>,
        source: RelativePath,
        target: String,
        kind: LinkKind
    ): Outcome<FollowedLink, NotesError> {
        val link = NoteLink(
            0,
            target.length,
            target,
            kind
        )

        val resolved = LinkResolver(notePaths = notes).closest(link, source)

        return when {
            resolved != null -> {
                Outcome.Success(
                    FollowedLink(resolved, false)
                )
            }

            kind != LinkKind.WIKI -> {
                Outcome.Failure(NotesError.EntryMissing(target))
            }

            else -> {
                create(vaultPath, target, source)
            }
        }
    }

    private suspend fun create(
        vaultPath: String,
        target: String,
        source: RelativePath
    ): Outcome<FollowedLink, NotesError> {
        val path = wikiPath(
            target,
            source
        ) ?: return Outcome.Failure(NotesError.InvalidName)

        val segments = path.value.split(RelativePath.SEPARATOR)
        val folder = path.folder

        return when {
            segments.any {
                !validateFileName(it)
            } -> {
                Outcome.Failure(NotesError.InvalidName)
            }

            segments.any {
                it.startsWith(HIDDEN_PREFIX)
            } -> {
                Outcome.Failure(NotesError.HiddenName)
            }

            else -> {
                when (val folders = createFolders(vaultPath, folder)) {
                    is Outcome.Failure -> {
                        folders
                    }

                    is Outcome.Success -> {
                        createAt(vaultPath, folder, path.name)
                    }
                }
            }
        }
    }

    /** Creates [folder] and the folders above it that do not exist. */
    private suspend fun createFolders(
        vaultPath: String,
        folder: RelativePath
    ): Outcome<Unit, NotesError> {
        val isFolderThere = folder.isRoot || noteFileOperations.exists(vaultPath, folder)

        if (isFolderThere) {
            return Outcome.Success(Unit)
        }

        val above = createFolders(vaultPath, folder.folder)

        return if (above is Outcome.Failure) {
            above
        } else {
            noteFileOperations.createFolder(
                vaultPath,
                folder
            )
        }
    }

    private suspend fun createAt(
        vaultPath: String,
        folder: RelativePath,
        name: String
    ): Outcome<FollowedLink, NotesError> = createNote(
        vaultPath = vaultPath,
        folder = folder,
        baseName = name
    ).map { FollowedLink(it, true) }

    private companion object {
        const val HIDDEN_PREFIX = "."
    }
}
