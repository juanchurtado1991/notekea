package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultListing
import kotlinx.coroutines.withContext
import okio.FileMetadata
import okio.FileNotFoundException
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import kotlin.time.Instant

/**
 * [NoteScanner] on Okio, listing notes and every other visible file. The vault folder must be listable; a subfolder
 * that cannot be listed is shown empty instead of failing the whole scan. Metadata is read without following symbolic
 * links, so links are neither folders nor notes.
 */
class OkioNoteScanner(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : NoteScanner {
    override suspend fun scan(vaultPath: String): Outcome<VaultListing, NotesError> = withContext(
        dispatchers.io
    ) {
        listRoot(vaultPath = vaultPath).map { listingOf(it) }
    }

    override suspend fun stat(
        vaultPath: String,
        path: RelativePath
    ): NoteFile? = withContext(dispatchers.io) {
        val isVisibleNote = path.isMarkdown && !path.isHidden

        val metadata = if (isVisibleNote) {
            metadataOrNull(
                vaultPath.toPath() / path.value
            )
        } else {
            null
        }

        metadata?.takeIf { it.isRegularFile }?.let { noteFileOf(path, it) }
    }

    override suspend fun statAttachment(
        vaultPath: String,
        path: RelativePath
    ): NoteFile? = withContext(dispatchers.io) {
        val isVisible = !path.isMarkdown && !path.isHidden

        val metadata = if (isVisible) {
            metadataOrNull(
                vaultPath.toPath() / path.value
            )
        } else {
            null
        }

        metadata?.takeIf { it.isRegularFile }?.let { noteFileOf(path, it) }
    }

    private fun collect(
        folder: RelativePath,
        entries: List<Path>,
        folders: MutableSet<RelativePath>,
        files: MutableList<NoteFile>,
        attachments: MutableList<NoteFile>
    ) {
        entries.forEach { entry ->
            val path = folder.child(entry.name)
            if (path.isHidden) return@forEach
            val metadata = metadataOrNull(entry) ?: return@forEach

            if (metadata.isDirectory) {
                folders += path

                collect(
                    path,
                    listOrEmpty(entry),
                    folders,
                    files,
                    attachments
                )
            } else if (metadata.isRegularFile) {
                val target = if (path.isMarkdown) files else attachments
                target += noteFileOf(path, metadata)
            }
        }
    }

    private fun listingOf(rootEntries: List<Path>): VaultListing {
        val folders = mutableSetOf<RelativePath>()
        val files = mutableListOf<NoteFile>()
        val attachments = mutableListOf<NoteFile>()

        collect(
            RelativePath.ROOT,
            rootEntries,
            folders,
            files,
            attachments
        )

        return VaultListing(folders, files, attachments)
    }

    private fun listOrEmpty(folder: Path): List<Path> = fileSystem
        .listOrNull(
            folder
        ).orEmpty()

    private fun listRoot(vaultPath: String): Outcome<List<Path>, NotesError> = try {
        val root = resolvedRoot(vaultPath)

        if (root != null && metadataOrNull(path = root)?.isDirectory == true) {
            Outcome.Success(fileSystem.list(root))
        } else {
            Outcome.Failure(NotesError.VaultMissing(vaultPath))
        }
    } catch (_: IOException) {
        Outcome.Failure(NotesError.PermissionDenied(vaultPath))
    }

    /** The vault folder itself may be a symbolic link (only links inside it are skipped); null when it is missing. */
    private fun resolvedRoot(vaultPath: String): Path? {
        val root = vaultPath.toPath()
        val metadata = fileSystem.metadataOrNull(root) ?: return null
        if (metadata.symlinkTarget == null) return root

        return try {
            fileSystem.canonicalize(root)
        } catch (_: FileNotFoundException) {
            null
        }
    }

    private fun metadataOrNull(path: Path): FileMetadata? = try {
        fileSystem.metadataOrNull(path)?.takeIf { it.symlinkTarget == null }
    } catch (_: IOException) {
        null
    }

    private fun noteFileOf(path: RelativePath, metadata: FileMetadata): NoteFile = NoteFile(
        path,
        metadata.size,
        metadata.lastModifiedAtMillis?.let {
            Instant.fromEpochMilliseconds(it)
        }
    )
}
