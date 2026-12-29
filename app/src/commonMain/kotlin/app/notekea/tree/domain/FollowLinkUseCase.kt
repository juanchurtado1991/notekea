package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.AttachmentFolder
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.createMissingFolders
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.wikiPath

/**
 * Where a link clicked in a note leads, resolved among `notes` and `attachments` from the note `source`
 * ([LinkResolver]). A wiki link to a name several notes share opens the closest one; one to a missing note creates it
 * where the link says ([wikiPath]), unless it leaves the vault or cannot be a file. A Markdown link to a missing file,
 * or a wiki link to one ([EmbedTarget]), is reported instead.
 */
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
                Outcome.Success(
                    FollowedLink(resolved, false)
                )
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
                createMissingFolders(noteFileOperations, vaultPath, folder)
                    ?: createAt(vaultPath, folder, path.name)
            }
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
