package app.notekea.chat.domain.plan

import app.notekea.core.domain.markdown.FenceTracker

/**
 * A note written from web pages has each line that says something cite its page, by the code: the 12B left a
 * callout of conflicts with no link (held-out web 5, batch 17b, 2026-12-12). Only a line a page backs is cited.
 */
internal object PageCited {
    /** [text] with each line that links nothing given the link of the one page of [pages] holding its words. */
    fun of(text: String, pages: List<ReadPage>): String {
        if (pages.isEmpty()) return text

        val read = pages
            .distinctBy { it.address }
            .map { page ->
                page to wordsOf(text = page.text)
            }

        val fences = FenceTracker()

        return text.lines().joinToString(separator = "\n") { line ->
            val isCode = fences.read(text = line)
            citedOf(line = line, isCode = isCode, read = read)
        }
    }

    // A line that names a page's site already says where it is from: the sources listed under the note link it.
    private fun citedOf(
        line: String,
        isCode: Boolean,
        read: List<Pair<ReadPage, Set<String>>>
    ): String {
        val isNamed = read.any { (page, _) ->
            hostOf(page = page) in line.lowercase()
        }

        val isLeft =
            isCode ||
                isNamed ||
                !isClaim(line = line)

        if (isLeft) return line

        val page = backingOf(line = line, read = read) ?: return line
        return "${line.trimEnd()} ([${hostOf(page = page)}](${page.address}))"
    }

    // A line of its own words: not a heading, a table's row, a tag line, nor one that links already.
    private fun isClaim(line: String): Boolean {
        val trimmed = line.trim()
        val isFrame = trimmed.startsWith(prefix = "#") || trimmed.startsWith(prefix = "|")
        val isLinked = "http" in trimmed || "[[" in trimmed
        val isLong = wordsOf(text = trimmed).size >= WORDS

        return !isFrame &&
            !isLinked &&
            isLong
    }

    // The page holding two thirds of the line's words, the one that holds most of them when more than one does.
    private fun backingOf(line: String, read: List<Pair<ReadPage, Set<String>>>): ReadPage? {
        val words = wordsOf(text = line)

        return read
            .map { (page, held) ->
                page to words.count(predicate = held::contains)
            }
            .filter { (_, count) ->
                count * SHARE_PARTS >= words.size * SHARE
            }
            .maxByOrNull { (_, count) -> count }
            ?.first
    }

    private fun hostOf(page: ReadPage): String = page
        .address
        .substringAfter(delimiter = "://")
        .substringBefore(delimiter = '/')
        .removePrefix(prefix = "www.")

    // Its words of four letters or more, the ones that say what it is about.
    private fun wordsOf(text: String): Set<String> = WORD
        .findAll(input = text.lowercase())
        .map { it.value }
        .filter { it.length >= LONG }
        .toSet()

    private const val WORDS = 3
    private const val LONG = 4
    private const val SHARE_PARTS = 3
    private const val SHARE = 2
    private val WORD = Regex(pattern = "\\p{L}+")
}
