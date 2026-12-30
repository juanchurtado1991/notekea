package app.notekea.feature.sync.data

import app.notekea.core.common.files.FileLimits
import co.touchlab.kermit.Logger
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.treewalk.TreeWalk

/**
 * Over-limit files are left out before committing: once committed, every push is refused. One that was synced while it
 * fitted stays in the repository as it last was, so the other devices keep that version.
 */
internal object LargeFiles {
    private val logger = Logger.withTag("Sync")

    /** One the remote already holds that large goes on being synced. */
    fun leaveOut(git: Git, changed: Set<String>, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): List<String> {
        val workTree = git.repository.workTree

        val over = changed.filter {
            isOver(File(workTree, it), maxBytes)
        }

        if (over.isEmpty()) return emptyList()

        val taken = takenByRemote(git, over, maxBytes)

        val large = over - taken
        if (large.isEmpty()) return emptyList()

        unstage(git, large)

        val untold = JGitExclude.add(git, large)
        if (untold.isEmpty()) return large

        LeftOutNotice.add(git.repository.directory, untold)

        logger.w { "Left out of sync, over the size a Git host takes: ${untold.size} file(s)" }

        return large
    }

    fun isOver(file: File, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): Boolean = file.length() > maxBytes

    // Staged by another Git, it would go in the next commit.
    private fun unstage(git: Git, paths: List<String>) {
        val index = git.repository.readDirCache()
        val committed = GitTree.filesOf(git.repository, git.repository.resolve(Constants.HEAD))
        val staged = paths.filter { index.getEntry(it)?.objectId != committed[it]?.blob }
        if (staged.isEmpty()) return

        val reset = git.reset()
        staged.forEach { reset.addPath(it) }
        reset.call()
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
