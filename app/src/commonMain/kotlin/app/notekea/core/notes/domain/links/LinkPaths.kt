package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/*
 * Path arithmetic for Markdown links: decoding and encoding their targets, resolving them from a folder ("../" and
 * "./" included) and writing a path relative to a folder. Obsidian encodes spaces in Markdown links (`%20`); what
 * would break a link's target (`#`, parentheses, `%`) is encoded too.
 */

private const val CURRENT = "."
private const val ENCODED_BYTE_LENGTH = 3
private const val ENCODED_SPACE = "%20"

// What would end a Markdown link's target early, be read as part of it or split a table's cell: "%" first, so
// the others' own "%" is not encoded again. A note renamed "C# (draft)" keeps every link to it.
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

// A wiki link's target ends at these: a heading, a block, an alias or the link's own brackets.
private val WIKI_BREAKING = setOf('#', '^', '|', '[', ']')

// What would end a Markdown link's text early, or split a table's cell.
private val LABEL_BREAKING = setOf('[', ']', '|')
private const val PARENT = ".."
private const val SPACE = " "
private val PERCENT_RUN = Regex("(?:%[0-9A-Fa-f]{2})+")

/** Decodes each run of `%XX` as UTF-8; everything else, malformed sequences included, stays. */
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

/**
 * Whether [text] may link to or write one of [names]: as it is, or encoded in a Markdown link (`My%20Note.md`). A quick
 * look before its links are read, by [nameKeyOf] as they are resolved.
 */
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

/** None of [target]'s characters ends a wiki link's target. */
fun isWikiLinkable(target: String): Boolean = target.none {
    it in WIKI_BREAKING
}

/**
 * A Markdown link for a name a wiki link cannot hold: [target]'s path relative to [source]'s folder, encoded, then
 * [fragment], the label's brackets and bars escaped.
 */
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

/** Null when [target] climbs above the vault. */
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

/** From [source]'s folder for `./` or `../`, else from the root; without `.md`; null when it climbs above the vault. */
fun wikiPath(target: String, source: RelativePath): RelativePath? {
    val written = RelativePath.withoutMarkdownExtension(target.trim())

    return resolvedFrom(
        if (isRelativeWiki(written)) source.folder else RelativePath.ROOT,
        written
    )
}

/** Whether a wiki [target] is read from the linking note's folder (`./` or `../`), so it names one place only. */
fun isRelativeWiki(target: String): Boolean {
    val first = target.trim().substringBefore(RelativePath.SEPARATOR)
    return first == CURRENT || first == PARENT
}

/** [target] as a relative wiki link of a note in [folder] names it: `./C` or `../B/C`. */
fun relativeWiki(folder: RelativePath, target: RelativePath): String {
    val path = RelativePath.withoutMarkdownExtension(relativeTo(folder, target))
    return if (path.startsWith(PARENT)) path else CURRENT + RelativePath.SEPARATOR + path
}

/** With `../` for every folder to climb. */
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
