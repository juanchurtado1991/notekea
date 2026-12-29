package app.notekea.sync.data

import app.notekea.core.domain.files.FileLimits
import co.touchlab.kermit.Logger
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.File

/**
 * Files no Git host takes (GitHub refuses any over [FileLimits.MAX_SYNCED_BYTES]): one is left out of the repository,
 * in its own exclude file, before it is committed; once committed, every push would be refused. It stays in the vault,
 * only not synced, and waits in [LeftOutNotice] for the person to be told.
 */
internal object LargeFiles {
    private val logger = Logger.withTag("Sync")

    /**
     * Leaves out of [git] the files among [changed], new or already in it, that are over [maxBytes]; their paths. One
     * the remote already holds that large stays: its host takes it, and leaving it out would delete it everywhere.
     */
    fun leaveOut(git: Git, changed: Set<String>, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): List<String> {
        val workTree = git.repository.workTree

        val over = changed.filter {
            isOver(File(workTree, it), maxBytes)
        }

        if (over.isEmpty()) return emptyList()

        val taken = takenByRemote(git, over, maxBytes)

        val large = over - taken
        if (large.isEmpty()) return emptyList()

        untrack(git, large)

        JGitExclude.add(git, large)

        LeftOutNotice.add(git.repository.directory, large)

        logger.w { "Left out of sync, over the size a Git host takes: ${large.size} file(s)" }

        return large
    }

    fun isOver(file: File, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): Boolean = file.length() > maxBytes

    // An exclude never untracks a file: one the repository already holds leaves its index, so this commit drops it
    // there and the other devices stop getting it.
    private fun untrack(git: Git, paths: List<String>) {
        val index = git.repository.readDirCache()

        val tracked = paths.filter {
            index.getEntry(it) != null
        }

        if (tracked.isEmpty()) return

        val remove = git.rm().setCached(true)

        tracked.forEach { remove.addFilepattern(it) }

        remove.call()
    }

    // The paths the remote's branch, as last fetched, holds over the limit: a host that took them takes them again.
    private fun takenByRemote(git: Git, paths: List<String>, maxBytes: Long): Set<String> {
        val repository = git.repository

        val tree = repository.resolve("${JGitBranches.REMOTE_REFS}${repository.branch}^{tree}") ?: return emptySet()

        return repository.newObjectReader().use { reader ->
            paths.filterTo(mutableSetOf()) { path ->
                TreeWalk
                    .forPath(reader, path, tree)
                    ?.use {
                        reader.getObjectSize(it.getObjectId(0), Constants.OBJ_BLOB) > maxBytes
                    } == true
            }
        }
    }
}
