package app.notekea.feature.sync.data

import app.notekea.core.common.files.FileLimits
import co.touchlab.kermit.Logger
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.treewalk.TreeWalk

/** Over-limit files are left out before committing: once committed, every push is refused. */
internal object LargeFiles {
    private val logger = Logger.withTag("Sync")

    /** A large file the remote already holds stays, as leaving it out would delete it everywhere. */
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

    // An exclude never untracks: a tracked file is removed from the index too.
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
