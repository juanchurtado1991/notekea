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
import java.nio.file.StandardCopyOption
import kotlin.io.path.CopyActionResult
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyTo
import kotlin.io.path.copyToRecursively
import kotlinx.coroutines.withContext

/**
 * Windows erases, and says it worked, what its bin cannot take (no bin on the drive, too large, bin turned off). So a
 * copy waits in the vault's .trash until the bin has grown by just this entry: at worst the note is in both, never in
 * none.
 */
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
                askFor(File(vaultPath, path.value), vaultTrash.freeTarget(vaultPath, path).toFile())
            }
        }

        if (location == TrashLocation.SYSTEM_TRASH) return Outcome.Success(location)

        // Of a folder erased in part, what is left goes beside the copy: it may hold a newer text.
        val moved = vaultTrash.moveToTrash(vaultPath, path)
        return location?.let { Outcome.Success(it) } ?: moved
    }

    /** Null when the entry is whole where it was. */
    private fun askFor(entry: File, spare: File): TrashLocation? {
        val before = contentOfBin(entry)
        if (before == null || !entry.exists()) return null

        val isCopied = isCopied(entry, spare)
        if (isCopied) askWindows(entry.path)

        // Another program may recycle something in the same moment: only one entry more, with its bytes, is this one.
        val withEntry = RecycleBinContent(before.entries + 1, before.bytes + bytesOf(spare))

        val location = when {
            isCopied && !entry.exists() && contentOfBin(entry) == withEntry -> TrashLocation.SYSTEM_TRASH
            isCopied && !isWhole(entry, spare) -> TrashLocation.VAULT_TRASH_FOLDER
            else -> null
        }

        if (location != TrashLocation.VAULT_TRASH_FOLDER) {
            spare.deleteRecursively()
            // Only an empty folder is deleted this way.
            spare.parentFile.delete()
        }

        return location
    }

    private fun bytesOf(entry: File): Long = entry.walk().filter { it.isFile }.sumOf { it.length() }

    private fun isWhole(entry: File, spare: File): Boolean = spare
        .walk()
        .all { entry.resolve(it.relativeTo(spare)).exists() }

    @OptIn(ExperimentalPathApi::class)
    private fun isCopied(entry: File, spare: File): Boolean = try {
        spare.parentFile.mkdirs()

        entry.toPath().copyToRecursively(spare.toPath(), followLinks = false) { source, target ->
            source.copyTo(target, StandardCopyOption.COPY_ATTRIBUTES, LinkOption.NOFOLLOW_LINKS)
            CopyActionResult.CONTINUE
        }

        true
    } catch (_: IOException) {
        false
    }
}
