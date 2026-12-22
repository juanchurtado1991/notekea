package app.notekea.sync.data

import org.eclipse.jgit.api.Git
import java.io.File

/**
 * Paths of the vault left out of its repository through `.git/info/exclude`, which is never committed. The person may
 * write there too: each path Notekea leaves out follows a [MARK] line, and only those are ever taken back.
 */
internal object JGitExclude {
    private const val FILE = "info/exclude"
    private const val MARK = "# Left out by Notekea:"
    private const val NEW_LINE = "\n"
    private const val VAULT_ROOT = "/"
    private const val ESCAPED = "\\\\$1"
    private const val UNESCAPED = "$1"
    private val SPECIAL = Regex("([\\\\*?\\[\\]!#])")
    private val ESCAPE = Regex("\\\\(.)")
    private val MARKED = Regex("(?m)^$MARK\\R$VAULT_ROOT(.+)\\R?")

    /** Adds [paths], relative to the vault, as patterns that match each of them and nothing else. */
    fun add(git: Git, paths: List<String>) = ensure(
        git,
        paths.map { VAULT_ROOT + it.replace(SPECIAL, ESCAPED) },
        MARK + NEW_LINE
    )

    /** Adds those of [patterns] that are not there yet, each after [mark]. */
    fun ensure(git: Git, patterns: List<String>, mark: String = "") {
        val exclude = fileOf(git)
        val lines = if (exclude.isFile) exclude.readLines() else emptyList()
        val missing = patterns - lines.toSet()
        if (missing.isEmpty()) return

        exclude.parentFile.mkdirs()
        exclude.appendText(missing.joinToString(NEW_LINE, NEW_LINE, NEW_LINE) { mark + it })
    }

    /** Takes back what [add] left out and [isLeftOut] no longer holds for. */
    fun review(git: Git, isLeftOut: (file: File) -> Boolean) {
        val exclude = fileOf(git)
        if (!exclude.isFile) return

        val written = exclude.readText()

        val kept = MARKED.replace(written) {
            val path = it.groupValues[1].replace(ESCAPE, UNESCAPED)
            if (isLeftOut(File(git.repository.workTree, path))) it.value else ""
        }

        if (kept != written) exclude.writeText(kept)
    }

    private fun fileOf(git: Git): File = File(git.repository.directory, FILE)
}
