package app.notekea.chat.eval

import java.io.File

/**
 * What a probe's conversation lost of the vault it started with (the goal of 2026-12-08: zero data lost): files gone
 * and not moved, notes emptied, properties removed, lines taken out. Read with the conversation's expectation, as a
 * change asked for removes a line too.
 */
internal object VaultAudit {
    private val PROPERTY = Regex(pattern = "(?m)^([A-Za-z][\\w -]*):")

    // Read from Git once for a run: a conversation's copy starts as it.
    private val committed by lazy { CommittedVault.committed() }

    fun of(vault: File): String = said(
        committed = committed,
        now = vault
            .walkTopDown()
            .filter { it.isFile }
            .associate {
                it.relativeTo(vault).invariantSeparatorsPath to it.readBytes()
            }
    )

    /** The losses of [now] against [committed], both by path, said in a line; "nothing lost" when there are none. */
    fun said(committed: Map<String, ByteArray>, now: Map<String, ByteArray>): String {
        val moved = now.values.map { it.decodeToString() }.toSet()

        val gone = committed
            .filter { (path, bytes) ->
                path !in now && bytes.decodeToString() !in moved
            }
            .keys

        val texts = committed
            .filterKeys {
                it.endsWith(suffix = ".md") && it in now
            }
            .mapValues { (path, bytes) ->
                bytes.decodeToString() to now.getValue(path).decodeToString()
            }

        val emptied = texts.filter { (_, it) ->
            it.first.isNotBlank() && it.second.isBlank()
        }.keys

        val properties = texts
            .mapValues { (_, it) ->
                keysOf(text = it.first) - keysOf(text = it.second)
            }
            .filterValues { it.isNotEmpty() }

        val lines = texts
            .mapValues { (_, it) -> removedOf(before = it.first, after = it.second) }
            .filterValues { it > 0 }

        val losses = listOfNotNull(
            gone.takeIf { it.isNotEmpty() }?.let { "gone $it" },
            emptied.takeIf { it.isNotEmpty() }?.let { "emptied $it" },
            properties.takeIf { it.isNotEmpty() }?.let { "properties removed $it" },
            lines.takeIf { it.isNotEmpty() }?.let { "lines removed $it" }
        )

        return losses.joinToString(separator = "; ").ifEmpty { "nothing lost" }
    }

    // The keys of a note's front matter.
    private fun keysOf(text: String): Set<String> {
        val front = text
            .takeIf { it.startsWith("---") }
            ?.substringAfter("---")
            ?.substringBefore("\n---")

        return front?.let {
            PROPERTY
                .findAll(input = it)
                .map { match ->
                    match.groupValues[1]
                }
                .toSet()
        }.orEmpty()
    }

    // Lines counted each time they are written: one of two alike taken out is a line removed.
    private fun removedOf(before: String, after: String): Int {
        val left = linesOf(text = after).groupingBy { it }.eachCount()
        val written = linesOf(text = before).groupingBy { it }.eachCount()

        return written.entries.sumOf { (line, count) ->
            (count - left.getOrElse(line) { 0 }).coerceAtLeast(0)
        }
    }

    private fun linesOf(text: String): List<String> = text
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}
