package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.text.MarkdownLineStripper

internal object PageCited {
    fun of(text: String, pages: List<ReadPage>): String {
        if (pages.isEmpty()) return text

        val read = readOf(pages)
        val lines = text.lines()
        val properties = propertiesEnd(lines)
        val fences = FenceTracker()

        return lines
            .mapIndexed { index, line ->
                val isCode = fences.read(line)
                val isLeft = isCode || index < properties
                if (isLeft) line else citedOf(line, read)
            }.joinToString("\n")
    }

    fun tablesOf(text: String, pages: List<ReadPage>): String {
        val read = readOf(pages)
        val lines = text.lines()
        val fences = FenceTracker()

        val isRow = lines.map { line ->
            val isCode = fences.read(line)
            !isCode && LineMarks.of(line).isTableRow
        }

        return lines
            .flatMapIndexed { index, line ->
                val isLast = isRow[index] && isRow.getOrNull(index = index + 1) != true
                if (!isLast) return@flatMapIndexed listOf(line)

                val from = isRow
                    .subList(fromIndex = 0, toIndex = index)
                    .lastIndexOf(element = false) + 1

                val after = lines.drop(index + 1)
                val isLinked = "http" in after.firstOrNull { it.isNotBlank() }.orEmpty()

                val links = linksOf(lines.subList(from, index + 1), read)

                if (isLinked || links.isEmpty()) return@flatMapIndexed listOf(line)

                val space = listOf("")
                    .takeIf {
                        after.firstOrNull()?.isNotBlank() == true
                    }.orEmpty()

                listOf(line, "", links.joinToString(", ")) + space
            }.joinToString("\n")
    }

    private fun linksOf(table: List<String>, read: List<Pair<ReadPage, List<Set<String>>>>): List<String> {
        val rows = table.drop(HEADER_ROWS)
        if (table.any { "http" in it }) return emptyList()

        val backing = rows.mapNotNull { backingOf(it, read) }
        if (backing.size * 2 <= rows.size) return emptyList()

        return backing
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { (page, _) -> "[${page.host}](${page.address})" }
    }

    fun readOf(pages: List<ReadPage>): List<Pair<ReadPage, List<Set<String>>>> = pages
        .distinctBy { it.address }
        .map { page ->
            page to windowsOf(wordsOf(page.text))
        }

    fun underOf(
        text: String,
        pages: List<ReadPage>,
        read: List<ReadPage> = emptyList(),
        task: String = ""
    ): String {
        val isTable = LineMarks.of(text.trimEnd().lines().last()).isTableRow

        val isLeft =
            "http" in text ||
                isTable ||
                pages.isEmpty()

        if (isLeft) return text

        val page = backingOf(text, readOf(pages))
            ?: figuredOf(text, read, task)
            ?: namedOf(text, read, task)
            ?: return text

        return "${text.trimEnd()}\n\n[${page.host}](${page.address})"
    }

    private fun figuredOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val figures = figuresOf(text = text) - figuresOf(task)
        if (figures.size < FIGURES) return null

        return pages
            .distinctBy { it.address }
            .singleOrNull { page -> figuresOf(text = page.text).containsAll(figures) }
    }

    private fun namedOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val line = STRIPPER
            .strip(text.trim(), emptyList())
            .text

        val title = runOf(line)
        val isName = '\n' !in line && line.split(' ').count { runOf(it).isNotBlank() } >= NAME_WORDS
        val isOwn = title in runOf(task)
        if (!isName || isOwn) return null

        return pages
            .distinctBy { it.address }
            .singleOrNull {
                title in runOf(it.text)
            }
    }

    private fun runOf(text: String): String = RUN_WORD
        .findAll(input = TextFolder.fold(EMOJI_FORM.replace(text, "")))
        .joinToString(" ", " ", " ") { it.value }

    private fun figuresOf(text: String): Set<String> = FIGURE
        .findAll(input = text)
        .map { it.value }
        .toSet()

    private fun citedOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): String {
        val lower = line.lowercase()

        val isNamed = read.any { (page, _) ->
            page.host in lower
        }

        if (isNamed || !isClaim(line)) return line
        val page = backingOf(line, read) ?: return line
        return "${line.trimEnd()} ([${page.host}](${page.address}))"
    }

    private fun propertiesEnd(lines: List<String>): Int = FrontmatterBlocks.closingLineOf(lines)?.plus(other = 1) ?: 0

    private fun isClaim(line: String): Boolean {
        val trimmed = line.trim()
        val marks = LineMarks.of(trimmed)
        val isBlock = BLOCK_ID.containsMatchIn(trimmed)

        val isFrame =
            marks.isHeadingOrTag ||
                marks.isTableRow ||
                marks.isTask ||
                isBlock

        val isLinked = "http" in trimmed || MarkdownPatterns.LINK.containsMatchIn(trimmed)
        val isLong = wordsOf(text = trimmed).size >= WORDS

        return !isFrame &&
            !isLinked &&
            isLong
    }

    // Four words at least, or short lines share them by chance; a stretch, since a long page holds any words.
    fun backingOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): ReadPage? {
        val words = wordsOf(line).toSet()

        return read
            .map { (page, windows) ->
                page to windows.maxOf { words.count(it::contains) }
            }.filter { (_, count) ->
                count >= SHARED && count * SHARE_PARTS >= words.size * SHARE
            }.maxByOrNull { (_, count) -> count }
            ?.first
    }

    fun windowsAt(text: String, at: Int): List<Set<String>> =
        windowsOf(wordsOf(text.take(at)).takeLast(WINDOW) + wordsOf(text.drop(at)).take(WINDOW))

    private fun windowsOf(words: List<String>): List<Set<String>> {
        if (words.size <= WINDOW) return listOf(words.toSet())

        return (0..words.size - WINDOW step WINDOW / 2).map { start ->
            words
                .subList(start, start + WINDOW)
                .toSet()
        } + listOf(words.takeLast(WINDOW).toSet())
    }

    // Words are cut to their first letters, so "pinch" matches "pinching".
    private fun wordsOf(text: String): List<String> = WORD
        .findAll(
            input = text
                .lowercase()
                .lines()
                .joinToString("\n") { LineMarks.of(it).text }
        ).map { it.value }
        .filter {
            it.length >= LONG || it.first().isDigit()
        }.map { it.take(STEM) }
        .toList()

    private val STRIPPER = MarkdownLineStripper()
    private const val NAME_WORDS = 2

    // A keycap emoji is removed before folding, which would drop its mark and leave the digit.
    private val EMOJI_FORM = Regex("[0-9#*]\uFE0F?\u20E3")

    private const val UNSPACED =
        "\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}\\p{IsThai}\\p{IsLao}\\p{IsKhmer}\\p{IsMyanmar}"

    // A word keeps its combining marks and name suffixes such as `C#`, `C++` or `100%`.
    private val RUN_WORD = Regex("[$UNSPACED]\\p{M}*|[\\p{Nd}\\p{M}[\\p{L}&&[^\\p{IsCommon}$UNSPACED]]]+[#+%]*")

    private val BLOCK_ID = Regex("\\s\\^[\\w-]+$")

    private const val HEADER_ROWS = 2
    private const val WORDS = 3
    private const val LONG = 4
    private const val WINDOW = 40

    private val FIGURE = Regex("\\d{2,}")
    private const val FIGURES = 2
    private const val STEM = 5
    private const val SHARED = 4
    private const val SHARE_PARTS = 3
    private const val SHARE = 2
    private val WORD = Regex("\\p{L}+|\\d+")
}
