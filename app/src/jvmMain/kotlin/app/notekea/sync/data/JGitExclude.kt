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
    fun add(git: Git, paths: List<String>) {
        // One the person wrote is not taken for Notekea's: only a marked one is followed by its size.
        val missing = paths - leftOut(git).toSet()
        append(git, missing.map { MARK + NEW_LINE + VAULT_ROOT + it.replace(SPECIAL, ESCAPED) })
    }

    /** Adds those of [patterns] that are not there yet. */
    fun ensure(git: Git, patterns: List<String>) {
        val exclude = fileOf(git)
        val lines = if (exclude.isFile) exclude.readLines() else emptyList()
        append(git, patterns - lines.toSet())
    }

    private fun append(git: Git, entries: List<String>) {
        if (entries.isEmpty()) return
        val exclude = fileOf(git)
        exclude.parentFile.mkdirs()
        exclude.appendText(entries.joinToString(NEW_LINE, NEW_LINE, NEW_LINE))
    }

    /** The paths [add] left out and [review] has not taken back. */
    fun leftOut(git: Git): List<String> {
        val exclude = fileOf(git)
        return if (exclude.isFile) MARKED.findAll(exclude.readText()).map(::pathOf).toList() else emptyList()
    }

    /** Takes back what [add] left out and [isLeftOut] no longer holds for. */
    fun review(git: Git, isLeftOut: (path: String) -> Boolean) {
        val exclude = fileOf(git)
        if (!exclude.isFile) return

        val written = exclude.readText()

        val kept = MARKED.replace(written) {
            if (isLeftOut(pathOf(it))) it.value else ""
        }

        if (kept != written) exclude.writeText(kept)
    }

    private fun pathOf(marked: MatchResult): String = marked.groupValues[1].replace(ESCAPE, UNESCAPED)

    private fun fileOf(git: Git): File = File(git.repository.directory, FILE)
}
