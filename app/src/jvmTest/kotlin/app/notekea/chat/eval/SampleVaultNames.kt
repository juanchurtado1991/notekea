package app.notekea.chat.eval

import app.notekea.feature.chat.domain.actions.ActionContext
import java.io.File

/** What the Sample Vault names, as committed (local edits to `smoke-data` change no number), for a request. */
internal object SampleVaultNames {
    private const val ROOT = "smoke-data/vaults/Sample Vault/"

    private val files = git("ls-files", "-z", "--", ROOT)
        .split('\u0000')
        .filter { it.endsWith(".md") }
        .map { it.removePrefix(ROOT) }
        .sorted()

    private val folders = files
        .mapNotNull {
            it.substringBeforeLast(delimiter = '/', missingDelimiterValue = "").ifEmpty { null }
        }.distinct()

    private val notes = files.map { it.removeSuffix(".md") }

    private val frontmatter = files.map {
        git("show", "HEAD:$ROOT$it")
            .substringAfter(delimiter = "---\n")
            .substringBefore("\n---")
    }

    private val properties = frontmatter
        .flatMap { block ->
            PROPERTY
                .findAll(input = block)
                .map {
                    it.groupValues[1]
                }.toList()
        }.filter { it != "tags" }
        .distinct()

    private val tags = frontmatter
        .flatMap { block ->
            TAGS
                .find(block)
                ?.groupValues
                ?.get(1)
                ?.split(",")
                .orEmpty()
        }.map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    fun context(openNote: String?): ActionContext = ActionContext(
        "2026-11-10",
        openNote?.let { name ->
            notes.firstOrNull {
                it.endsWith("/$name") || it == name
            } ?: name
        },
        folders = folders,
        notes = notes,
        properties = properties,
        tags = tags,
        themes = listOf("workspace blue", "graphite", "sage", "lagoon", "iris", "rose", "clay", "honey")
    )

    private val PROPERTY get() = Regex("^([A-Za-z_]+):", RegexOption.MULTILINE)
    private val TAGS get() = Regex("tags: \\[([^]]*)]")

    private fun git(vararg arguments: String): String {
        val process = ProcessBuilder(listOf("git") + arguments).directory(File("..").canonicalFile).start()

        val output = process.inputStream.readBytes().decodeToString()

        check(process.waitFor() == 0) { "git ${arguments.first()} failed" }

        return output
    }
}
