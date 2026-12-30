package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** The person may write in exclude too: only paths after a [MARK] line are ever taken back. */
internal object JGitExclude {
    private const val FILE = "info/exclude"
    private const val NEW_FILE = "exclude.notekea-tmp"
    private const val MARK = "# Left out by Notekea:"
    private const val NEW_LINE = "\n"
    private const val VAULT_ROOT = "/"
    private const val ESCAPED = "\\\\$1"
    private const val UNESCAPED = "$1"
    private val SPECIAL = Regex("([\\\\*?\\[\\]!#])")
    private val ESCAPE = Regex("\\\\(.)")
    private val MARKED = Regex("(?m)^$MARK\\R$VAULT_ROOT(.+)\\R?")

    /** Gives back the paths not left out before. */
    fun add(git: Git, paths: List<String>): List<String> {
        val before = leftOut(git)
        ensure(git, paths.map(::patternOf), MARK + NEW_LINE)
        return paths.filterNot { it in before }
    }

    fun keepOut(git: Git, path: String) = ensure(git, listOf(patternOf(path)))

    fun takeBack(git: Git, path: String) {
        val exclude = fileOf(git)
        val pattern = patternOf(path)
        val lines = exclude.readLines()

        val kept = lines.filterIndexed { index, line ->
            line != pattern && (line != MARK || lines.getOrNull(index + 1) != pattern)
        }

        write(exclude, kept.joinToString(NEW_LINE, postfix = NEW_LINE))
    }

    fun leftOut(git: Git): Set<String> {
        val exclude = fileOf(git)
        if (!exclude.isFile) return emptySet()
        return MARKED.findAll(exclude.readText()).mapTo(mutableSetOf(), ::pathOf)
    }

    fun ensure(git: Git, patterns: List<String>, mark: String = "") {
        val exclude = fileOf(git)
        val lines = if (exclude.isFile) exclude.readLines() else emptyList()
        val missing = patterns - lines.toSet()
        if (missing.isEmpty()) return

        val written = if (exclude.isFile) exclude.readText() else ""
        write(exclude, written + missing.joinToString(NEW_LINE, NEW_LINE, NEW_LINE) { mark + it })
    }

    fun review(git: Git, isLeftOut: (path: String) -> Boolean) {
        val exclude = fileOf(git)
        if (!exclude.isFile) return

        val written = exclude.readText()

        val kept = MARKED.replace(written) {
            if (isLeftOut(pathOf(it))) it.value else ""
        }

        if (kept != written) write(exclude, kept)
    }

    // Whole or not at all: cut half way, what the person keeps out would be synced.
    private fun write(exclude: File, text: String) {
        exclude.parentFile.mkdirs()
        val whole = File(exclude.parentFile, NEW_FILE)
        whole.writeText(text)
        Files.move(whole.toPath(), exclude.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    private fun patternOf(path: String): String = VAULT_ROOT + path.replace(SPECIAL, ESCAPED)

    private fun pathOf(marked: MatchResult): String = marked.groupValues[1].replace(ESCAPE, UNESCAPED)

    private fun fileOf(git: Git): File = File(git.repository.directory, FILE)
}
