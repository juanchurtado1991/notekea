package app.notekea.chat.domain.plan

import app.notekea.core.domain.markdown.FenceTracker

/**
 * A note written from web pages has each line that says something cite its page, by the code: the 12B left a
 * callout of conflicts with no link (held-out web 5, batch 17b, 2026-12-12). Only a line a page backs is cited.
 */
internal object PageCited {
    /**
     * [text] with each line that links nothing given the link of the page of [pages] that writes its words close
     * together. A page cited so links in the note, so it is not listed again under its sources ([PageSources]).
     */
    fun of(text: String, pages: List<ReadPage>): String {
        if (pages.isEmpty()) return text

        val read = pages
            .distinctBy { it.address }
            .map { page ->
                page to windowsOf(text = page.text)
            }

        val lines = text.lines()
        val properties = propertiesEnd(lines = lines)
        val fences = FenceTracker()

        return lines
            .mapIndexed { index, line ->
                val isCode = fences.read(text = line)
                val isLeft = isCode || index < properties
                if (isLeft) line else citedOf(line = line, read = read)
            }
            .joinToString(separator = "\n")
    }

    // A line that names a page's site already says where it is from: the sources listed under the note link it.
    private fun citedOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): String {
        val lower = line.lowercase()

        val isNamed = read.any { (page, _) ->
            hostOf(page = page) in lower
        }

        if (isNamed || !isClaim(line = line)) return line
        val page = backingOf(line = line, read = read) ?: return line
        return "${line.trimEnd()} ([${hostOf(page = page)}](${page.address}))"
    }

    // The line after the properties a note opens with, between two "---"; 0 when it opens with none.
    private fun propertiesEnd(lines: List<String>): Int {
        if (lines.firstOrNull()?.trim() != FENCE) return 0

        val end = lines.drop(n = 1).indexOfFirst { line ->
            line.trim() == FENCE
        }

        return if (end < 0) 0 else end + 2
    }

    // A line of its own words: not a heading, a table's row, a tag line, nor one that links already; nor a task,
    // whose date ends it, nor a line a block id ends ("^tip"), whose link would cut either off (the review of
    // AnswerCited, 2026-12-13).
    private fun isClaim(line: String): Boolean {
        val trimmed = line.trim()
        val isTask = TASK.containsMatchIn(input = trimmed)
        val isBlock = BLOCK_ID.containsMatchIn(input = trimmed)

        val isFrame =
            trimmed.startsWith(prefix = "#") ||
                trimmed.startsWith(prefix = "|") ||
                isTask ||
                isBlock

        val isLinked = "http" in trimmed || "[[" in trimmed
        val isLong = wordsOf(text = trimmed).size >= WORDS

        return !isFrame &&
            !isLinked &&
            isLong
    }

    // The page with two thirds of the line's words in one stretch of it, the one with most when more than one has.
    // Four of them at least: words are cut to their first letters, so two of a short line ("companion planting",
    // "compact plant") would share them by chance (the review of the cut, 2026-12-13).
    // A stretch, not the whole page: a long page on the subject holds any line's words somewhere.
    private fun backingOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): ReadPage? {
        val words = wordsOf(text = line).toSet()

        return read
            .map { (page, windows) ->
                page to windows.maxOf { words.count(predicate = it::contains) }
            }
            .filter { (_, count) ->
                count >= SHARED && count * SHARE_PARTS >= words.size * SHARE
            }
            .maxByOrNull { (_, count) -> count }
            ?.first
    }

    // The page's words in stretches of [WINDOW] that overlap by half, so words close together share one.
    private fun windowsOf(text: String): List<Set<String>> {
        val words = wordsOf(text = text)
        if (words.size <= WINDOW) return listOf(words.toSet())

        return (0..words.size - WINDOW step WINDOW / 2).map { start ->
            words
                .subList(
                    fromIndex = start,
                    toIndex = start + WINDOW
                )
                .toSet()
        } + listOf(words.takeLast(n = WINDOW).toSet())
    }

    private fun hostOf(page: ReadPage): String = page
        .address
        .substringAfter(delimiter = "://")
        .substringBefore(delimiter = '/')
        .removePrefix(prefix = "www.")

    // Its words of four letters or more, in order, the ones that say what it is about; each by its first letters,
    // so "pinch" is the page's "pinching" (suite3 web 5, batch 17w, 2026-12-13).
    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = text.lowercase())
        .map { it.value }
        .filter { it.length >= LONG }
        .map { it.take(n = STEM) }
        .toList()

    private val TASK = Regex(pattern = "^(?:[-*+]|\\d+[.)])\\s+\\[.]\\s")
    private val BLOCK_ID = Regex(pattern = "\\s\\^[\\w-]+$")

    private const val FENCE = "---"
    private const val WORDS = 3
    private const val LONG = 4
    private const val WINDOW = 40
    private const val STEM = 5
    private const val SHARED = 4
    private const val SHARE_PARTS = 3
    private const val SHARE = 2
    private val WORD = Regex(pattern = "\\p{L}+")
}
