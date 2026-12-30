package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.attachments.AttachmentFolder
import app.notekea.core.notes.domain.files.CreateNoteUseCase
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createMissingFolders
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.wikiPath
import app.notekea.core.notes.domain.settings.VaultSettingsReader

class FollowLinkUseCase(
    private val createNote: CreateNoteUseCase,
    private val noteFileOperations: NoteFileOperations,
    private val validateFileName: ValidateFileNameUseCase,
    private val vaultSettingsReader: VaultSettingsReader
) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Set<RelativePath>,
        attachments: Set<RelativePath>,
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

        val attachmentFolder = AttachmentFolder(vaultSettingsReader.attachmentFolderPath(vaultPath))
        val resolved = LinkResolver(notes, attachments, attachmentFolder).closest(link, source)

        return when {
            resolved != null -> {
                Outcome.Success(FollowedLink(resolved, false))
            }

            kind != LinkKind.WIKI || EmbedTarget.isFile(target) -> {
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
        val path = wikiPath(target, source) ?: return Outcome.Failure(NotesError.InvalidName)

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
                createMissingFolders(noteFileOperations, vaultPath, folder)
                    ?: openOrCreate(vaultPath, folder, path.name)
            }
        }
    }

    // The vault as known may be behind the disk: at the start, or when another program just made the note.
    private suspend fun openOrCreate(
        vaultPath: String,
        folder: RelativePath,
        name: String
    ): Outcome<FollowedLink, NotesError> {
        val place = noteFileOperations.placeOf(vaultPath, folder.child(name + RelativePath.MARKDOWN_EXTENSION))
        val isThere = noteFileOperations.exists(vaultPath, place)
        if (isThere) return Outcome.Success(FollowedLink(place, false))

        return createNote(vaultPath, folder, name).map { FollowedLink(it, true) }
    }

    private companion object {
        const val HIDDEN_PREFIX = "."
    }
}
