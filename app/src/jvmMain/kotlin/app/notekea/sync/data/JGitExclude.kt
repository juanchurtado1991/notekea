package app.notekea.sync.data

import org.eclipse.jgit.api.Git
import java.io.File

/** Paths of the vault left out of its repository through `.git/info/exclude`, which is never committed. */
internal object JGitExclude {
    private const val FILE = "info/exclude"
    private const val NEW_LINE = "\n"
    private const val VAULT_ROOT = "/"
    private const val ESCAPED = "\\\\$1"
    private val SPECIAL = Regex("([\\\\*?\\[\\]!#])")

    /** Adds [paths], relative to the vault, as patterns that match each of them and nothing else. */
    fun add(git: Git, paths: List<String>) = ensure(
        git,
        paths.map { VAULT_ROOT + it.replace(SPECIAL, ESCAPED) }
    )

    /** Adds those of [patterns] that are not there yet. */
    fun ensure(git: Git, patterns: List<String>) {
        val exclude = File(git.repository.directory, FILE)
        val lines = if (exclude.isFile) exclude.readLines() else emptyList()
        val missing = patterns - lines.toSet()
        if (missing.isEmpty()) return

        exclude.parentFile.mkdirs()
        exclude.appendText(missing.joinToString(NEW_LINE, NEW_LINE, NEW_LINE))
    }
}
