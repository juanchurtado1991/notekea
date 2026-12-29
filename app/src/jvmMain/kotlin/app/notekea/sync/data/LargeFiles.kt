package app.notekea.sync.data

import app.notekea.core.domain.files.FileLimits
import co.touchlab.kermit.Logger
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.File

/**
 * Files no Git host takes (GitHub refuses any over [FileLimits.MAX_SYNCED_BYTES]): one is left out of the repository,
 * in its own exclude file, before it is committed; once committed, every push would be refused. It stays in the vault,
 * only not synced, and waits in [LeftOutNotice] for the person to be told. One the repository already holds stays there
 * as it last fitted, assumed unchanged in the index ([mark]).
 */
internal object LargeFiles {
    private const val UNKNOWN = 0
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

    /** Those of [leftOut] that going to [commit] would write over or take away: the ones it or the index holds. */
    fun reachedBy(git: Git, commit: ObjectId?): Set<String> {
        val left = leftOut(git)
        val index = git.repository.readDirCache()
        val inCommit = commit?.let { sizesIn(git, it.name, left).keys }.orEmpty()
        return inCommit + left.filter { index.getEntry(it) != null }
    }

    /**
     * Has Git take each file left out for unchanged while it is over the limit, and no longer: by its size now, as
     * another Git may have dropped the mark. The files that stay out.
     */
    fun mark(git: Git): Set<String> {
        val excluded = JGitExclude.leftOut(git)
        if (excluded.isEmpty()) return emptySet()
        val large = leftOut(git)
        val kept = large.toSet() - takenByRemote(git, large, FileLimits.MAX_SYNCED_BYTES)
        val index = git.repository.lockDirCache()

        try {
            excluded.mapNotNull { index.getEntry(it) }.forEach {
                it.isAssumeValid = it.pathString in kept
                // An add wrote the film's size and date beside the content of the last version: without the mark, Git
                // would take the film for that version, and write over it.
                it.setLength(UNKNOWN)
            }

            index.write()
            check(index.commit()) { NOT_MARKED }
        } finally {
            index.unlock()
        }

        return kept
    }

    /**
     * A file left out that is gone (renamed, moved or deleted) comes back as it last fitted: the other devices still
     * have that version, and its going would delete it there with nothing in its place.
     */
    fun bringBackGone(git: Git) {
        val index = git.repository.readDirCache()

        val gone = JGitExclude.leftOut(git).filter {
            index.getEntry(it) != null && !File(git.repository.workTree, it).exists()
        }

        if (gone.isNotEmpty()) git.checkout().addPaths(gone).call()
    }

    // The paths the remote's branch, as last fetched, holds over the limit: a host that took them takes them again.
    private fun takenByRemote(git: Git, paths: List<String>, maxBytes: Long): Set<String> =
        sizesIn(git, "${JGitBranches.REMOTE_REFS}${git.repository.branch}", paths).filterValues { it > maxBytes }.keys

    /** The size of each of [paths] that [commit] holds. */
    private fun sizesIn(git: Git, commit: String, paths: List<String>): Map<String, Long> {
        val repository = git.repository
        val tree = repository.resolve("$commit^{tree}") ?: return emptyMap()

        return repository.newObjectReader().use { reader ->
            paths
                .mapNotNull { path ->
                    TreeWalk
                        .forPath(reader, path, tree)
                        ?.use { path to reader.getObjectSize(it.getObjectId(0), Constants.OBJ_BLOB) }
                }.toMap()
        }
    }
}
