package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId

/**
 * The lists of ignored files at Notekea's last commit, and those Git has committed or brought since. Whoever shortened
 * or deleted one, the person, their own Git or another program, what it kept out stays on this computer until the person
 * says otherwise: a whole folder where it kept out the folder, with what is written there later.
 */
internal class SeenRules(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val never by lazy { NeverShared(git) }
    private val leftOut by lazy { JGitExclude.leftOut(git) }
    private val seen by lazy {
        setOfNotNull(repository.resolve(SEEN), repository.resolve(Constants.HEAD)).mapNotNull(::rulesOf)
    }

    /** Before a commit asks NeverShared. */
    fun keepUncovered(status: Status) {
        if (status.untracked.isEmpty() || seen.isEmpty()) return
        val isUncovered = never.shareableOf(status).any { path -> seen.any { it.isIgnored(path) } }
        if (isUncovered) keep(seen, IgnoreRules.of(vault, repository), GitTree.stagedFilesOf(repository).keys)
    }

    /** Before a move changes the lists from [now] to [next]; [shared] are the files it brings or leaves. */
    fun keepUncovered(now: IgnoreRules, next: IgnoreRules, shared: Set<String>) = keep(seen + now, next, shared)

    private fun keep(before: List<IgnoreRules>, next: IgnoreRules, shared: Set<String>) {
        val uncovered = ignoredIn(vault, before).filter { isUncovered(it, next, shared) }.map(::pathOf)
        JGitExclude.keepPrivate(git, uncovered)
        PathNotice.KEPT_HERE.add(repository.directory, uncovered)
    }

    private fun ignoredIn(folder: File, rules: List<IgnoreRules>): List<File> = childrenOf(folder).flatMap { file ->
        when {
            rules.any { it.isIgnored(pathOf(file), isFolder(file)) } -> listOf(file)
            isFolder(file) -> ignoredIn(file, rules)
            else -> emptyList()
        }
    }

    private fun isUncovered(file: File, next: IgnoreRules, shared: Set<String>): Boolean {
        val path = pathOf(file)

        return when {
            next.isIgnored(path, isFolder(file)) -> false
            isFolder(file) -> childrenOf(file).any { isUncovered(it, next, shared) }
            else -> path !in shared && path !in leftOut && !never.has(path)
        }
    }

    private fun childrenOf(folder: File): List<File> {
        val children = folder.listFiles() ?: throw FolderUnreadable(pathOf(folder))
        return children.filter { it.name != Constants.DOT_GIT }
    }

    private fun isFolder(file: File): Boolean = Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    private fun pathOf(file: File): String = file.relativeTo(vault).invariantSeparatorsPath

    private fun rulesOf(commit: ObjectId): IgnoreRules? {
        val lists = GitTree.filesOf(repository, commit).filterKeys(IgnoreRules::isGitignore)
        if (lists.isEmpty()) return null
        return IgnoreRules(repository) { path -> lists[path]?.let { repository.open(it.blob).openStream() } }
    }

    companion object {
        private const val SEEN = "refs/notekea/seen"
        private const val REASON = "Notekea: the lists of ignored files seen"

        /** Only to a [commit] compared with them: one the person's own Git made meanwhile is still to be. */
        fun follow(git: Git, commit: ObjectId) {
            val seen = git.repository.exactRef(SEEN)?.objectId
            if (seen != commit) GitRefs.point(git.repository, SEEN, commit, REASON, seen)
        }
    }
}
