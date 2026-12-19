package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.notes.domain.TextFolder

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

        val read = readOf(pages = pages)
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

    /**
     * [text] with each table that links nothing given, under it, the links of the pages that back more than half of its
     * rows: seventeen plants of one page were a table with no source (held-out web 5, 2026-12-15). Never where a line
     * after it links already, nor in code.
     */
    fun tablesOf(text: String, pages: List<ReadPage>): String {
        val read = readOf(pages = pages)
        val lines = text.lines()
        val fences = FenceTracker()

        val isRow = lines.map { line ->
            val isCode = fences.read(text = line)
            !isCode && line.trimStart().startsWith(prefix = "|")
        }

        return lines
            .flatMapIndexed { index, line ->
                val isLast = isRow[index] && isRow.getOrNull(index = index + 1) != true
                if (!isLast) return@flatMapIndexed listOf(line)

                val from = isRow.subList(
                    fromIndex = 0,
                    toIndex = index
                ).lastIndexOf(element = false) + 1

                val after = lines.drop(n = index + 1)
                val isLinked = "http" in after.firstOrNull { it.isNotBlank() }.orEmpty()

                val links = linksOf(
                    table = lines.subList(
                        fromIndex = from,
                        toIndex = index + 1
                    ),
                    read = read
                )

                if (isLinked || links.isEmpty()) return@flatMapIndexed listOf(line)

                val space = listOf("").takeIf {
                    after.firstOrNull()?.isNotBlank() == true
                }.orEmpty()

                listOf(line, "", links.joinToString(separator = ", ")) + space
            }
            .joinToString(separator = "\n")
    }

    // The links of the pages that back the rows of [table], the one that backs most first; none when they back half
    // of them or fewer.
    private fun linksOf(
        table: List<String>,
        read: List<Pair<ReadPage, List<Set<String>>>>
    ): List<String> {
        val rows = table.drop(n = HEADER_ROWS)
        if (table.any { "http" in it }) return emptyList()

        val backing = rows.mapNotNull { backingOf(line = it, read = read) }
        if (backing.size * 2 <= rows.size) return emptyList()

        return backing
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { (page, _) -> "[${page.host}](${page.address})" }
    }

    private fun readOf(pages: List<ReadPage>): List<Pair<ReadPage, List<Set<String>>>> = pages
        .distinctBy { it.address }
        .map { page ->
            page to windowsOf(text = page.text)
        }

    /**
     * [text] with the link of the page that backs it whole under it, when it links none and is no table, which a line
     * under it would end: a line of opening hours says too little to be cited alone (the first batch's web 4 and 6,
     * 2026-12-15). A page [read] in the turn backs it by its figures too, the ones the person's [task] writes aside.
     */
    fun underOf(
        text: String,
        pages: List<ReadPage>,
        read: List<ReadPage> = emptyList(),
        task: String = ""
    ): String {
        val isTable = text.trimEnd().lines().last().trimStart().startsWith(prefix = "|")

        val isLeft =
            "http" in text ||
                isTable ||
                pages.isEmpty()

        if (isLeft) return text

        val page = backingOf(line = text, read = readOf(pages = pages))
            ?: figuredOf(text = text, pages = read, task = task)
            ?: namedOf(text = text, pages = read, task = task)
            ?: return text

        return "${text.trimEnd()}\n\n[${page.host}](${page.address})"
    }

    // The one page that writes every figure of [text], two or more: the words of a page in another language back
    // none, as cooking times read in Spanish and added in English had no link (practice web 3, 2026-12-16).
    private fun figuredOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val figures = figuresOf(text = text) - figuresOf(text = task)
        if (figures.size < FIGURES) return null

        return pages
            .distinctBy { it.address }
            .singleOrNull { page -> figuresOf(text = page.text).containsAll(elements = figures) }
    }

    // The one page that writes the few words of [text] as they are, a book's title found for a list ("La quinta
    // estación", practice web, 2026-12-18); none when the person's [task] writes them.
    private fun namedOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val line = LineEdit.textOf(line = text.trim()).trim('[', ']', '*', '"')
        val said = TextFolder.fold(text = line).lowercase()
        val isName = '\n' !in said && said.trim().count { it == ' ' } >= 1
        val isOwn = said in TextFolder.fold(text = task).lowercase()
        if (!isName || isOwn) return null

        return pages
            .distinctBy { it.address }
            .singleOrNull {
                said in TextFolder.fold(text = it.text).lowercase()
            }
    }

    private fun figuresOf(text: String): Set<String> = FIGURE
        .findAll(input = text)
        .map { it.value }
        .toSet()

    // A line that names a page's site already says where it is from.
    private fun citedOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): String {
        val lower = line.lowercase()

        val isNamed = read.any { (page, _) ->
            page.host in lower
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

    private const val FENCE = "---"

    // A table's names and the line under them.
    private const val HEADER_ROWS = 2
    private const val WORDS = 3
    private const val LONG = 4
    private const val WINDOW = 40

    // Figures of two digits or more, enough of them to tell a page by.
    private val FIGURE = Regex(pattern = "\\d{2,}")
    private const val FIGURES = 2
    private const val STEM = 5
    private const val SHARED = 4
    private const val SHARE_PARTS = 3
    private const val SHARE = 2
    private val WORD = Regex(pattern = "\\p{L}+|\\d+")
    private val LIST_NUMBER = Regex(pattern = "(?m)^\\s*\\d+[.)]\\s")
}
