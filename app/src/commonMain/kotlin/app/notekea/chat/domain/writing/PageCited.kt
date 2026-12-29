package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks

/**
 * A note written from web pages has each line that says something cite its page, by code, as the model leaves lines
 * unlinked; only a line a page backs is cited.
 */
internal object PageCited {
    /**
     * [text] with each unlinked line given the link of the page of [pages] that writes its words close together; a page
     * cited so is not listed again under its sources ([PageSources]).
     */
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

    /**
     * [text] with each unlinked table followed by the links of the pages that back more than half its rows; never where
     * a following line links already, nor in code.
     */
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
                    .subList(
                        fromIndex = 0,
                        toIndex = index
                    ).lastIndexOf(element = false) + 1

                val after = lines.drop(index + 1)
                val isLinked = "http" in after.firstOrNull { it.isNotBlank() }.orEmpty()

                val links = linksOf(
                    lines.subList(
                        from,
                        index + 1
                    ),
                    read
                )

                if (isLinked || links.isEmpty()) return@flatMapIndexed listOf(line)

                val space = listOf("")
                    .takeIf {
                        after.firstOrNull()?.isNotBlank() == true
                    }.orEmpty()

                listOf(line, "", links.joinToString(", ")) + space
            }.joinToString("\n")
    }

    // The links of the pages that back the rows of [table], the one that backs most first; none when they back half
    // of them or fewer.
    private fun linksOf(
        table: List<String>,
        read: List<Pair<ReadPage, List<Set<String>>>>
    ): List<String> {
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

    /** [pages] cut into the stretches a line is looked for in ([backingOf]). */
    fun readOf(pages: List<ReadPage>): List<Pair<ReadPage, List<Set<String>>>> = pages
        .distinctBy { it.address }
        .map { page ->
            page to windowsOf(page.text)
        }

    /**
     * [text] with the page that backs it whole linked under it, when it links none and is no table. A page [read] this
     * turn backs it by its figures too, those the person's [task] writes aside.
     */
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

    // The one page that writes every figure of [text], two or more: the words of a page in another language back
    // none, as cooking times read in Spanish are added in English.
    private fun figuredOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val figures = figuresOf(text = text) - figuresOf(task)
        if (figures.size < FIGURES) return null

        return pages
            .distinctBy { it.address }
            .singleOrNull { page -> figuresOf(text = page.text).containsAll(figures) }
    }

    // The one page that writes the few words of [text], a book's title found for a list ("La quinta estación"), as a
    // run of whole words; none when the person's [task] writes them.
    private fun namedOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val line = STRIPPER
            .strip(
                text.trim(),
                emptyList()
            ).text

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

    // The words of [text] with a space at each side, so a run of them is found whole in another; the marks and emoji
    // around them are no word's.
    private fun runOf(text: String): String = RUN_WORD
        .findAll(input = EMOJI_FORM.replace(TextFolder.fold(text), ""))
        .joinToString(" ", " ", " ") { it.value }

    private fun figuresOf(text: String): Set<String> = FIGURE
        .findAll(input = text)
        .map { it.value }
        .toSet()

    /** [line] given the link of the page [read] that says it; one that names its site already says where it is from. */
    fun citedOf(line: String, read: List<Pair<ReadPage, List<Set<String>>>>): String {
        val lower = line.lowercase()

        val isNamed = read.any { (page, _) ->
            page.host in lower
        }

        if (isNamed || !isClaim(line)) return line
        val page = backingOf(line, read) ?: return line
        return citing(line, page)
    }

    fun citing(line: String, page: ReadPage): String = "${line.trimEnd()} ([${page.host}](${page.address}))"

    // The line after the properties a note opens with, between two delimiter lines; 0 when it opens with none.
    private fun propertiesEnd(lines: List<String>): Int = FrontmatterBlocks.closingLineOf(lines)?.plus(other = 1) ?: 0

    /**
     * Whether no link may follow [line]: a heading, a table's row, a tag line, a task, whose date ends it, or a line a
     * block id ends ("^tip"), whose link would cut either off.
     */
    fun isFrame(line: String): Boolean {
        val trimmed = line.trim()
        val marks = LineMarks.of(trimmed)

        return marks.isHeadingOrTag ||
            marks.isTableRow ||
            marks.isTask ||
            BLOCK_ID.containsMatchIn(trimmed)
    }

    // A line of its own words that links nothing yet.
    private fun isClaim(line: String): Boolean {
        val trimmed = line.trim()
        val isLinked = "http" in trimmed || MarkdownPatterns.LINK.containsMatchIn(trimmed)
        val isLong = wordsOf(text = trimmed).size >= WORDS

        return !isFrame(line) &&
            !isLinked &&
            isLong
    }

    /**
     * The page with two thirds of the line's words in one stretch of it, the one with most when more than one has.
     * Four of them at least: words are cut to their first letters, so two of a short line ("companion planting",
     * "compact plant") would share them by chance.
     * A stretch, not the whole page: a long page on the subject holds any line's words somewhere.
     */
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

    // The page's words in stretches of [WINDOW] that overlap by half, so words close together share one.
    private fun windowsOf(text: String): List<Set<String>> {
        val words = wordsOf(text)
        if (words.size <= WINDOW) return listOf(words.toSet())

        return (0..words.size - WINDOW step WINDOW / 2).map { start ->
            words
                .subList(
                    start,
                    start + WINDOW
                ).toSet()
        } + listOf(words.takeLast(WINDOW).toSet())
    }

    // Its figures and its words of four letters or more, in order, the ones that say what it is about; each word by
    // its first letters, so "pinch" is the page's "pinching". "Germination: 6-14 days (at 80°F)" has little but its
    // figures to be known by.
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

    // A keycap (`1️⃣`) whole, no digit, and the selectors that say how the sign before them is drawn.
    private val EMOJI_FORM = Regex("[0-9#*]\uFE0F?\u20E3|[\uFE0E\uFE0F]")

    // Scripts whose words are written together, or with their particles (Korean): each character is a word.
    private const val UNSPACED =
        "\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}\\p{IsThai}\\p{IsLao}\\p{IsKhmer}\\p{IsMyanmar}"

    // A word with its combining marks (Devanagari's vowel signs) and the signs a name ends with (`C#`, `C++`, `100%`);
    // a letter of no script (`ℹ`) is a symbol.
    private val RUN_WORD = Regex(
        "[$UNSPACED]\\p{M}*|[\\p{Nd}\\p{M}[\\p{L}&&[^\\p{IsCommon}$UNSPACED]]]+[#+%]*"
    )

    private val BLOCK_ID = Regex("\\s\\^[\\w-]+$")

    // A table's names and the line under them.
    private const val HEADER_ROWS = 2
    private const val WORDS = 3
    private const val LONG = 4
    private const val WINDOW = 40

    // Figures of two digits or more, enough of them to tell a page by.
    private val FIGURE = Regex("\\d{2,}")
    private const val FIGURES = 2
    private const val STEM = 5
    private const val SHARED = 4
    private const val SHARE_PARTS = 3
    private const val SHARE = 2
    private val WORD = Regex("\\p{L}+|\\d+")
}
