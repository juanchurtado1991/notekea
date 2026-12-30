package app.notekea.feature.clips.data

import org.jsoup.nodes.Document

internal object PageDescription {
    private const val METAS = "meta[name=description], meta[property=og:description], meta[name=twitter:description]"
    private const val LINKED = "script[type=application/ld+json]"

    private const val SHELL_WORDS = 10
    private const val UNICODE = 5
    private const val HEX = 16

    // Possessive: a group repeated for every character of a long text would overflow the stack.
    private val LD_DESCRIPTION = Regex("\"description\"\\s*:\\s*\"((?:[^\"\\\\]++|\\\\.)*+)\"")
    private val ESCAPE = Regex("\\\\(u[0-9a-fA-F]{4}|.)")

    fun of(document: Document): List<String> {
        val shown = document
            .body()
            .text()
            .let(PageWords::of)

        val isShell = shown < SHELL_WORDS && document.select("form").isEmpty()
        if (!isShell) return emptyList()

        val metas = document.select(METAS).map { it.attr("content") }

        val linked = document
            .select(LINKED)
            .firstNotNullOfOrNull {
                LD_DESCRIPTION
                    .find(it.data())
                    ?.groupValues
                    ?.get(1)
            }?.let { decoded(it) }

        val all = (metas + listOfNotNull(linked))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }

        return all.filterIndexed { index, text ->
            all.take(n = index).none { it.contains(text, true) }
        }
    }

    private fun decoded(text: String): String = ESCAPE.replace(text) { match ->
        val escaped = match.groupValues[1]

        when {
            escaped.length == UNICODE -> {
                escaped
                    .drop(n = 1)
                    .toInt(HEX)
                    .toChar()
                    .toString()
            }

            escaped == "n" -> {
                "\n"
            }

            escaped == "t" -> {
                " "
            }

            else -> {
                escaped
            }
        }
    }
}
