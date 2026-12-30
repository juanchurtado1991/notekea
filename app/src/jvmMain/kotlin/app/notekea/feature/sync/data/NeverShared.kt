package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status

/**
 * What Notekea promises to keep on this computer. Git puts the vault's own `.gitignore` before the lines the app adds,
 * so whatever commits asks here too.
 */
internal class NeverShared(private val git: Git) {
    private val repository = git.repository
    private val reader = IgnoreReader(repository)
    private val kept = reader.nodeOf((ALWAYS + JGitExclude.privatePatterns(git)).joinToString("\n").toByteArray())

    fun has(path: String): Boolean {
        val folders = path.indices.filter { path[it] == SEPARATOR }.map(path::take)
        return folders.any { reader.isIgnored(kept, it, true) == true } || reader.isIgnored(kept, path, false) == true
    }

    /** By Notekea's promise or the vault's rules. One already shared is not, nor one left out only until it fits. */
    fun isPrivate(path: String): Boolean {
        if (has(path)) return true
        val isToShare = repository.readDirCache().getEntry(path) != null || path in JGitExclude.leftOut(git)
        return !isToShare && IgnoreRules.of(repository.workTree, repository).isIgnored(path)
    }

    /** Git's library takes for new what Git itself ignores. */
    fun shareableOf(status: Status): Set<String> {
        val rules = IgnoreRules.of(repository.workTree, repository)
        return status.untracked.filterNotTo(mutableSetOf()) { has(it) || rules.isIgnored(it) }
    }

    companion object {
        private const val SEPARATOR = '/'

        val ALWAYS = listOf(
            "*.notekea-tmp",
            ".trash/",
            ".obsidian/workspace.json",
            ".obsidian/workspace-mobile.json",
            ".DS_Store",
            ".*.icloud",
            "._*.tmp"
        )
    }
}
