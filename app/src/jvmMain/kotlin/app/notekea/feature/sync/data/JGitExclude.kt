package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.eclipse.jgit.api.Git

/** The person may write in exclude too: only paths after a line of Notekea's are ever taken back. */
internal object JGitExclude {
    private const val FILE = "info/exclude"
    private const val NEW_FILE = "exclude.notekea-tmp"
    private const val NEW_LINE = "\n"
    private const val VAULT_ROOT = "/"
    private const val ESCAPED = "\\\\$1"
    private const val UNESCAPED = "$1"
    private val SPECIAL = Regex("([\\\\*?\\[\\]!#]| (?= *$))")

    // A line cannot hold one, and "?" is any character.
    private val LINE_BREAK = Regex("[\r\n]")
    private const val ANY = "?"
    private val ESCAPE = Regex("\\\\(.)")

    // Files a sync cannot take, until it can.
    private val LEFT_OUT = Reason("# Left out by Notekea:")

    // Never shared from this computer, though the vault's rules may no longer say so.
    private val PRIVATE = Reason("# Kept on this computer by Notekea:")

    /** Gives back the paths not left out before. */
    fun add(git: Git, paths: List<String>): List<String> {
        val before = leftOut(git)
        ensure(git, paths, LEFT_OUT)
        return paths.filterNot { it in before }
    }

    fun leftOut(git: Git): Set<String> = patternsOf(git, LEFT_OUT).mapTo(mutableSetOf(), ::pathOf)

    fun keepPrivate(git: Git, paths: Collection<String>) = ensure(git, paths, PRIVATE)

    fun privatePatterns(git: Git): Set<String> = patternsOf(git, PRIVATE)

    fun release(git: Git, paths: Collection<String>) {
        val released = paths.mapTo(mutableSetOf(), ::patternOf)
        drop(git, PRIVATE) { it in released }
    }

    fun review(git: Git, isLeftOut: (path: String) -> Boolean) = drop(git, LEFT_OUT) { !isLeftOut(pathOf(it)) }

    /** Lines without a reason, for every vault. */
    fun ensure(git: Git, patterns: List<String>) = append(git, patterns - textOf(fileOf(git)).lines().toSet(), "")

    private fun patternOf(path: String): String = VAULT_ROOT + path.replace(SPECIAL, ESCAPED).replace(LINE_BREAK, ANY)

    private fun ensure(git: Git, paths: Collection<String>, reason: Reason) =
        append(git, paths.map(::patternOf) - patternsOf(git, reason), reason.mark + NEW_LINE)

    private fun append(git: Git, patterns: Collection<String>, mark: String) {
        if (patterns.isEmpty()) return
        val exclude = fileOf(git)
        write(exclude, textOf(exclude) + patterns.joinToString(NEW_LINE, NEW_LINE, NEW_LINE) { mark + it })
    }

    private fun drop(git: Git, reason: Reason, isDropped: (pattern: String) -> Boolean) {
        val exclude = fileOf(git)
        val written = textOf(exclude)
        val kept = reason.lines.replace(written) { if (isDropped(VAULT_ROOT + it.groupValues[1])) "" else it.value }
        if (kept != written) write(exclude, kept)
    }

    private fun patternsOf(git: Git, reason: Reason): Set<String> =
        reason.lines.findAll(textOf(fileOf(git))).mapTo(mutableSetOf()) { VAULT_ROOT + it.groupValues[1] }

    // Whole or not at all: cut half way, what the person keeps out would be synced.
    private fun write(exclude: File, text: String) {
        exclude.parentFile.mkdirs()
        val whole = File(exclude.parentFile, NEW_FILE)
        whole.writeText(text)
        Files.move(whole.toPath(), exclude.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    private fun textOf(exclude: File): String = if (exclude.isFile) exclude.readText() else ""

    private fun pathOf(pattern: String): String = pattern.removePrefix(VAULT_ROOT).replace(ESCAPE, UNESCAPED)

    private fun fileOf(git: Git): File = File(git.repository.directory, FILE)

    private class Reason(val mark: String) {
        val lines = Regex("(?m)^${Regex.escape(mark)}\\R$VAULT_ROOT(.+)\\R?")
    }
}
