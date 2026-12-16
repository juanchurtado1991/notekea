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

        val cited = lines.mapIndexed { index, line ->
            val isCode = fences.read(text = line)
            val isLeft = isCode || index < properties
            if (isLeft) line else citedOf(line = line, read = read)
        }

        return tablesCited(lines = cited, read = read).joinToString(separator = "\n")
    }

    // A table that links nothing has the page that backs most of its rows, two at least, linked under it: seventeen
    // plants of one page were a table with no source (held-out web 5, 2026-12-15).
    private fun tablesCited(
        lines: List<String>,
        read: List<Pair<ReadPage, List<Set<String>>>>
    ): List<String> {
        val table = mutableListOf<String>()

        return (lines + "").flatMap { line ->
            if (line.trimStart().startsWith(prefix = "|")) {
                table += line
                return@flatMap listOf(line)
            }

            val page = tablePageOf(rows = table, read = read)
            table.clear()
            if (page == null) listOf(line) else listOf("", "[${page.host}](${page.address})", line)
        }.dropLast(n = 1)
    }

    private fun tablePageOf(
        rows: List<String>,
        read: List<Pair<ReadPage, List<Set<String>>>>
    ): ReadPage? {
        if (rows.any { "http" in it }) return null

        return rows
            .mapNotNull { backingOf(line = it, read = read) }
            .groupingBy { it }
            .eachCount()
            .filterValues { it >= MIN_ROWS }
            .maxByOrNull { it.value }
            ?.key
    }

    /**
     * [text] with the link of the page that backs it whole under it, when it links none: opening hours listed a day a
     * line, or the titles of three books, say too little in each line to cite it (the first batch's web 4 and 6,
     * 2026-12-15). A table stays as it is, as a line under it would end it.
     */
    fun underOf(text: String, pages: List<ReadPage>): String {
        val isTable = text.trimEnd().lines().last().trimStart().startsWith(prefix = "|")

        val isLeft =
            "http" in text ||
                isTable ||
                pages.isEmpty()

        if (isLeft) return text

        val read = pages.distinctBy { it.address }.map {
            it to windowsOf(text = it.text)
        }

        val page = backingOf(line = text, read = read) ?: return text
        return "${text.trimEnd()}\n\n[${page.host}](${page.address})"
    }

    // A line that names a page's site already says where it is from; one that is the site's name alone links it.
    private fun citedOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): String {
        val lower = line.lowercase()

        val isNamed = read.any { (page, _) ->
            page.host in lower
        }

        val alone = read.firstOrNull { (page, _) ->
            SITE
                .matchEntire(input = lower)
                ?.groupValues
                ?.get(1) == page.host
        }

        if (alone != null) {
            val (page, _) = alone

            return line.replace(
                oldValue = page.host,
                newValue = "[${page.host}](${page.address})",
                ignoreCase = true
            )
        }

        if (isNamed || !isClaim(line = line)) return line
        val page = backingOf(line = line, read = read) ?: return line
        return "${line.trimEnd()} ([${page.host}](${page.address}))"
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

    // Its figures and its words of four letters or more, in order, the ones that say what it is about; each word by
    // its first letters, so "pinch" is the page's "pinching" (suite3 web 5, batch 17w, 2026-12-13). "Germination:
    // 6-14 days (at 80°F)" has little but its figures to be known by (the first batch's web 1, 2026-12-15).
    private fun wordsOf(text: String): List<String> = WORD
        .findAll(
            input = LIST_NUMBER.replace(
                input = text.lowercase(),
                replacement = ""
            )
        )
        .map { it.value }
        .filter {
            it.length >= LONG || it.first().isDigit()
        }
        .map { it.take(n = STEM) }
        .toList()

    private val TASK = Regex(pattern = "^(?:[-*+]|\\d+[.)])\\s+\\[.]\\s")
    private val BLOCK_ID = Regex(pattern = "\\s\\^[\\w-]+$")

    // A line that is one site's name alone, in a list or not.
    private val SITE = Regex(pattern = "\\s*(?:[-*+]\\s+|\\d+[.)]\\s+)?([\\w.-]+\\.\\w{2,})\\s*")

    private const val FENCE = "---"
    private const val MIN_ROWS = 2
    private const val WORDS = 3
    private const val LONG = 4
    private const val WINDOW = 40
    private const val STEM = 5
    private const val SHARED = 4
    private const val SHARE_PARTS = 3
    private const val SHARE = 2
    private val WORD = Regex(pattern = "\\p{L}+|\\d+")
    private val LIST_NUMBER = Regex(pattern = "(?m)^\\s*\\d+[.)]\\s")
}
