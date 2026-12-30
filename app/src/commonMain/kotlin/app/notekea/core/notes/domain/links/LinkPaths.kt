package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

private const val CURRENT = "."
private const val ENCODED_BYTE_LENGTH = 3
private const val ENCODED_SPACE = "%20"

// "%" is encoded first so the others' "%" is not re-encoded.
private val ENCODED = linkedMapOf(
    "%" to "%25",
    " " to ENCODED_SPACE,
    "#" to "%23",
    "(" to "%28",
    ")" to "%29",
    "|" to "%7C"
)
private const val HEX_RADIX = 16
private const val LABEL_ESCAPE = "\\"

private val WIKI_BREAKING = setOf('#', '^', '|', '[', ']')

private val LABEL_BREAKING = setOf('[', ']', '|')
private const val PARENT = ".."
private const val SPACE = " "
private val PERCENT_RUN = Regex("(?:%[0-9A-Fa-f]{2})+")

fun percentDecoded(target: String): String = PERCENT_RUN.replace(target) { run ->
    run
        .value
        .chunked(size = ENCODED_BYTE_LENGTH)
        .map {
            it
                .drop(n = 1)
                .toInt(HEX_RADIX)
                .toByte()
        }.toByteArray()
        .decodeToString()
}

fun mayName(text: String, names: List<String>): Boolean {
    val keys = names.map { nameKeyOf(it) }

    fun isIn(text: String): Boolean {
        val key = nameKeyOf(text)
        return keys.any { it in key }
    }

    return isIn(text) || isIn(percentDecoded(text))
}

fun spacesEncoded(target: String): String = ENCODED
    .entries
    .fold(target) { text, (plain, encoded) ->
        text.replace(plain, encoded)
    }

fun isWikiLinkable(target: String): Boolean = target.none {
    it in WIKI_BREAKING
}

fun markdownLink(
    label: String,
    target: RelativePath,
    source: RelativePath,
    fragment: String = ""
): String {
    val path = relativeTo(source.folder, target)

    val text = label
        .map {
            if (it in LABEL_BREAKING) LABEL_ESCAPE + it else it.toString()
        }.joinToString("")

    return "[$text](${spacesEncoded(path)}$fragment)"
}

fun resolvedFrom(folder: RelativePath, target: String): RelativePath? {
    val segments = mutableListOf<String>()
    val parts = folder.value.split(RelativePath.SEPARATOR) + target.split(RelativePath.SEPARATOR)

    parts.filter { it.isNotEmpty() }.forEach { segment ->
        when (segment) {
            CURRENT -> Unit
            PARENT -> segments.removeLastOrNull() ?: return null
            else -> segments += segment
        }
    }

    return RelativePath(segments.joinToString(RelativePath.SEPARATOR))
}

fun wikiPath(target: String, source: RelativePath): RelativePath? {
    val written = RelativePath.withoutMarkdownExtension(target.trim())

    return resolvedFrom(if (isRelativeWiki(written)) source.folder else RelativePath.ROOT, written)
}

fun isRelativeWiki(target: String): Boolean {
    val first = target.trim().substringBefore(RelativePath.SEPARATOR)
    return first == CURRENT || first == PARENT
}

fun relativeWiki(folder: RelativePath, target: RelativePath): String {
    val path = RelativePath.withoutMarkdownExtension(relativeTo(folder, target))
    return if (path.startsWith(PARENT)) path else CURRENT + RelativePath.SEPARATOR + path
}

fun relativeTo(folder: RelativePath, target: RelativePath): String {
    val from = folder
        .value
        .split(RelativePath.SEPARATOR)
        .filter { it.isNotEmpty() }

    val to = target.value.split(RelativePath.SEPARATOR)

    val shared = from
        .zip(to)
        .takeWhile { (a, b) -> a == b }
        .size

    val climbs = List(from.size - shared) { PARENT }

    return (climbs + to.drop(shared)).joinToString(RelativePath.SEPARATOR)
}
