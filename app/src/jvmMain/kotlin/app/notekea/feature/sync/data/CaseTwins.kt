package app.notekea.feature.sync.data

import app.notekea.core.common.files.nameKeyOf
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId

/** Names differing only in case would overwrite each other on macOS and Windows, losing one on commit. */
internal object CaseTwins {
    private const val SAME_NAME = "On this computer these names are the same, give one of them another:"

    fun isCaseTold(git: Git): Boolean = !File(git.repository.directory, Constants.HEAD.lowercase()).exists()

    fun refuse(git: Git, theirs: ObjectId, ours: ObjectId?) {
        val here = GitTree.filesOf(git.repository, ours)
        val there = GitTree.filesOf(git.repository, theirs)
        val shared = GitTree.filesOf(git.repository, ours?.let { JGitPending.baseOf(git, it, theirs) })
        val merged = kept(here, there, shared) + kept(there, here, shared)

        val twins = merged.groupBy(::nameKeyOf).values.filter { it.size > 1 }
        check(twins.isEmpty()) { "$SAME_NAME ${twins.flatten().sorted().joinToString()}" }
    }

    private fun kept(
        side: Map<String, GitFile>,
        other: Map<String, GitFile>,
        shared: Map<String, GitFile>
    ): Set<String> = side.filter { (path, content) -> path in other || content != shared[path] }.keys
}
