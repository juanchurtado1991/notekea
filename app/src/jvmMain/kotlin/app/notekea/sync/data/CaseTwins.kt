package app.notekea.sync.data

import app.notekea.core.notes.domain.nameKeyOf
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import java.io.File

/**
 * Two files whose names differ only in case ("Ideas.md", "ideas.md"), which a repository holds and the disk of macOS
 * and Windows does not: the second would be written over the first, and the next commit would lose one of them.
 */
internal object CaseTwins {
    private const val SAME_NAME = "On this computer these names are the same, rename one where they are not:"

    /** Asked of the disk itself: every repository has its `HEAD`. */
    fun isCaseTold(git: Git): Boolean = !File(git.repository.directory, Constants.HEAD.lowercase()).exists()

    /** Stops when what [ours] and [theirs], which share [base], come to once merged has two such files. */
    fun refuse(git: Git, theirs: ObjectId, ours: ObjectId?, base: ObjectId?) {
        val known = pathsOf(git, base)
        val here = pathsOf(git, ours)
        val there = pathsOf(git, theirs)
        val merged = (here - known) + there.filter { it in here || it !in known }

        val twins = merged.groupBy(::nameKeyOf).values.filter { it.size > 1 }
        check(twins.isEmpty()) { "$SAME_NAME ${twins.flatten().sorted().joinToString()}" }
    }

    private fun pathsOf(git: Git, commit: ObjectId?): Set<String> =
        commit?.let { JGitPending.between(git, it, null) }.orEmpty()
}
