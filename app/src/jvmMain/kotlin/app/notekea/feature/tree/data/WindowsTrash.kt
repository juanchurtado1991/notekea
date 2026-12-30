package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.RecycleBinContent
import app.notekea.core.notes.data.WindowsRecycleBin
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.files.TrashLocation
import java.io.File
import java.io.IOException
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.CopyActionResult
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.PathWalkOption
import kotlin.io.path.copyTo
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.fileSize
import kotlin.io.path.isRegularFile
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlinx.coroutines.withContext

/**
 * Windows erases, and says it worked, what its bin cannot take (no bin on the drive, too large, bin turned off). So a
 * copy waits in the vault's .trash until the bin has grown by just this entry: at worst the note is in both, never in
 * none.
 */
@OptIn(ExperimentalPathApi::class)
class WindowsTrash(
    private val askWindows: (String) -> Unit,
    private val vaultTrash: VaultFolderTrash,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks,
    private val contentOfBin: (File) -> RecycleBinContent? = WindowsRecycleBin::contentFor
) : Trash {
    override suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError> {
        val location = locks.moving {
            withContext(dispatchers.io) {
                askFor(File(vaultPath, path.value), vaultTrash.freeTarget(vaultPath, path).toNioPath())
            }
        }

        if (location == TrashLocation.SYSTEM_TRASH) return Outcome.Success(location)

        // Of a folder erased in part, what is left goes beside the copy: it may hold a newer text.
        val moved = vaultTrash.moveToTrash(vaultPath, path)
        return location?.let { Outcome.Success(it) } ?: moved
    }

    /** Null when the entry is whole where it was. */
    private fun askFor(entry: File, spare: Path): TrashLocation? {
        val before = contentOfBin(entry)
        if (before == null || !entry.exists()) return null

        val copied = copy(entry.toPath(), spare)
        if (copied != null) askWindows(entry.path)

        val location = when {
            copied == null -> null
            !entry.exists() && contentOfBin(entry) == before.with(copied) -> TrashLocation.SYSTEM_TRASH
            copied.parts.any { !isThere(entry.toPath().resolve(it)) } -> TrashLocation.VAULT_TRASH_FOLDER
            else -> null
        }

        if (location != TrashLocation.VAULT_TRASH_FOLDER) remove(spare)
        return location
    }

    // Another program may recycle something in the same moment: only one entry more, with its bytes, is this one.
    private fun RecycleBinContent.with(copied: Copied) = RecycleBinContent(entries + 1, bytes + copied.bytes)

    private fun isThere(path: Path): Boolean = path.exists(LinkOption.NOFOLLOW_LINKS)

    // A link is copied, counted and deleted as a link: what it points to may be outside the vault.
    private fun copy(entry: Path, spare: Path): Copied? = try {
        spare.createParentDirectories()

        entry.copyToRecursively(spare, followLinks = false) { source, target ->
            source.copyTo(target, StandardCopyOption.COPY_ATTRIBUTES, LinkOption.NOFOLLOW_LINKS)
            CopyActionResult.CONTINUE
        }

        val parts = spare.walk(PathWalkOption.INCLUDE_DIRECTORIES).toList()
        val bytes = parts.filter { it.isRegularFile(LinkOption.NOFOLLOW_LINKS) }.sumOf { it.fileSize() }
        Copied(parts.map { it.relativeTo(spare) }, bytes)
    } catch (_: IOException) {
        null
    }

    private fun remove(spare: Path) {
        try {
            spare.deleteRecursively()
            // Only an empty folder is deleted this way.
            spare.parent.toFile().delete()
        } catch (_: IOException) {
            // The copy stays in .trash: one too many is better than none.
        }
    }

    private class Copied(val parts: List<Path>, val bytes: Long)
}
