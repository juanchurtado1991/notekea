package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.ignore.IgnoreNode

/**
 * What Notekea promises to keep on this computer. Git puts the vault's own `.gitignore` before the lines the app adds,
 * so whatever commits asks here too.
 */
internal class NeverShared(git: Git) {
    private val rules = IgnoreNode().apply {
        val kept = JGitExclude.privatePaths(git).map(JGitExclude::patternOf)
        parse((ALWAYS + kept).joinToString("\n").byteInputStream())
    }

    fun has(path: String): Boolean {
        val folders = path.indices.filter { path[it] == SEPARATOR }.map(path::take)
        return folders.any { rules.checkIgnored(it, true) == true } || rules.checkIgnored(path, false) == true
    }

    fun shareableOf(status: Status): Set<String> = status.untracked.filterNotTo(mutableSetOf(), ::has)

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
