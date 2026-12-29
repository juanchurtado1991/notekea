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
 * only not synced, and waits in [LeftOutNotice] for the person to be told. One the repository already holds stays there
 * as it last fitted, assumed unchanged in the index ([mark]).
 */
internal object LargeFiles {
    private const val NOT_MARKED = "The files too large to sync could not be marked"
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

        JGitExclude.add(git, large)
        unstage(git, large)
        mark(git)

        LeftOutNotice.add(git.repository.directory, large)

        logger.w { "Left out of sync, over the size a Git host takes: ${large.size} file(s)" }

        return large
    }

    fun isOver(file: File, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): Boolean = file.length() > maxBytes

    // One staged by another Git goes back to its last version, or out of the index when it has none.
    private fun unstage(git: Git, paths: List<String>) {
        val index = git.repository.readDirCache()
        val staged = paths.filter { index.getEntry(it) != null }
        if (staged.isEmpty()) return

        val reset = git.reset()
        staged.forEach { reset.addPath(it) }
        reset.call()
    }

    /** The files left out for their size now, whether the repository holds an earlier version or none. */
    fun leftOut(git: Git): List<String> = JGitExclude.leftOut(git).filter { isOver(File(git.repository.workTree, it)) }

    /**
     * Has Git take each file left out for unchanged while it is over the limit, and no longer: by its size now, as
     * another Git may have dropped the mark.
     */
    fun mark(git: Git) {
        val left = JGitExclude.leftOut(git)
        if (left.isEmpty()) return
        val index = git.repository.lockDirCache()

        try {
            left.mapNotNull { index.getEntry(it) }.forEach {
                it.isAssumeValid = isOver(File(git.repository.workTree, it.pathString))
            }

            index.write()
            check(index.commit()) { NOT_MARKED }
        } finally {
            index.unlock()
        }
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
