package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks

/**
 * A note written from web pages has each line that says something cite its page, by the code, as the model leaves
 * lines with no link. Only a line a page backs is cited.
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
     * rows, so a table from one page is not left with no source. Never where a line after it links already, nor in
     * code.
     */
    fun tablesOf(text: String, pages: List<ReadPage>): String {
        val read = readOf(pages = pages)
        val lines = text.lines()
        val fences = FenceTracker()

        val isRow = lines.map { line ->
            val isCode = fences.read(text = line)
            !isCode && LineMarks.of(line = line).isTableRow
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
     * under it would end: a line of opening hours says too little to be cited alone. A page [read] in the turn backs
     * it by its figures too, the ones the person's [task] writes aside.
     */
    fun underOf(
        text: String,
        pages: List<ReadPage>,
        read: List<ReadPage> = emptyList(),
        task: String = ""
    ): String {
        val isTable = LineMarks.of(line = text.trimEnd().lines().last()).isTableRow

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
    // none, as cooking times read in Spanish are added in English.
    private fun figuredOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val figures = figuresOf(text = text) - figuresOf(text = task)
        if (figures.size < FIGURES) return null

        return pages
            .distinctBy { it.address }
            .singleOrNull { page -> figuresOf(text = page.text).containsAll(elements = figures) }
    }

    // The one page that writes the few words of [text] as they are, a book's title found for a list ("La quinta
    // estación"), read as words: a link's shown text, no emphasis marks, nothing but a word's letters, digits and
    // marks at its ends ([titleOf]); none when the person's [task] writes them.
    private fun namedOf(text: String, pages: List<ReadPage>, task: String): ReadPage? {
        val line = titleOf(
            text = STRIPPER.strip(
                line = text.trim(),
                ranges = emptyList()
            ).text
        )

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

    // [text] from its first letter or digit to its last and the combining marks right after it (Devanagari's vowel
    // signs), as written between: quotes, brackets, bullets, stars and emoji around it left out with their selectors,
    // joiners and skin tones, keycaps and symbols shown as emoji ([EMOJI_FORM]) too, but a sign a name ends with: `#`
    // or `+` after a letter (`C#`, `C++`), `%` after a digit (`100%`), its selector after it too (`C#️`), never a
    // keycap's (`C#️⃣` is `C`).
    private fun titleOf(text: String): String {
        val forms = EMOJI_FORM.findAll(input = text).toList()
        val emoji = forms.flatMap { it.range }.toSet()

        val keycaps = forms
            .filter {
                it.value.last() == KEYCAP_MARK
            }
            .flatMap { it.range }
            .toSet()

        val words = text.indices.filter {
            text[it].isLetterOrDigit() && it !in emoji
        }

        val first = words.firstOrNull() ?: return ""
        val last = words.last()
        val signs = if (text[last].isDigit()) DIGIT_SIGNS else LETTER_SIGNS

        val marked = (last + 1..text.length).first {
            it == text.length ||
                text[it].category !in COMBINING ||
                it in emoji
        }

        val end = (marked..text.length).first {
            it == text.length ||
                text[it] !in signs ||
                it in keycaps
        }

        return text.substring(startIndex = first, endIndex = end)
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

    // The line after the properties a note opens with, between two delimiter lines; 0 when it opens with none.
    private fun propertiesEnd(lines: List<String>): Int =
        FrontmatterBlocks.closingLineOf(lines = lines)?.plus(other = 1) ?: 0

    // A line of its own words: not a heading, a table's row, a tag line, nor one that links already; nor a task,
    // whose date ends it, nor a line a block id ends ("^tip"), whose link would cut either off.
    private fun isClaim(line: String): Boolean {
        val trimmed = line.trim()
        val marks = LineMarks.of(line = trimmed)
        val isBlock = BLOCK_ID.containsMatchIn(input = trimmed)

        val isFrame =
            marks.isHeadingOrTag ||
                marks.isTableRow ||
                marks.isTask ||
                isBlock

        val isLinked = "http" in trimmed || MarkdownPatterns.LINK.containsMatchIn(input = trimmed)
        val isLong = wordsOf(text = trimmed).size >= WORDS

        return !isFrame &&
            !isLinked &&
            isLong
    }

    // The page with two thirds of the line's words in one stretch of it, the one with most when more than one has.
    // Four of them at least: words are cut to their first letters, so two of a short line ("companion planting",
    // "compact plant") would share them by chance.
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
    // its first letters, so "pinch" is the page's "pinching". "Germination: 6-14 days (at 80°F)" has little but its
    // figures to be known by.
    private fun wordsOf(text: String): List<String> = WORD
        .findAll(
            input = text
                .lowercase()
                .lines()
                .joinToString(separator = "\n") { LineMarks.of(line = it).text }
        )
        .map { it.value }
        .filter {
            it.length >= LONG || it.first().isDigit()
        }
        .map { it.take(n = STEM) }
        .toList()

    private val STRIPPER = MarkdownLineStripper()
    private const val LETTER_SIGNS = "#+"
    private const val DIGIT_SIGNS = "%"

    // A keycap's last mark, U+20E3: a digit, `#` or `*`, U+FE0F optional, then it (`1️⃣`, `#️⃣`); an emoji, never
    // a sign.
    private const val KEYCAP_MARK = '\u20E3'
    private const val KEYCAP_FORM = "[0-9#*]\uFE0F?\u20E3"

    // An emoji's own form, never a word's end: a keycap, a symbol shown as emoji by U+FE0F (`❤️`, `™️`, `‼️`, a
    // letter-like symbol such as `ℹ️`; never a letter, digit or mark, so `कहानी️` keeps its vowel sign), and the
    // selectors U+FE0F and U+FE0E alone.
    private const val SYMBOL = "[\\p{So}\\p{Sm}\\p{Sc}\\p{Sk}\\p{Po}\\p{InLetterlikeSymbols}]"
    private val EMOJI_FORM = Regex(pattern = "$KEYCAP_FORM|$SYMBOL\uFE0F|\uFE0F|\uFE0E")

    // Combining marks (`\p{M}`): a word's right after its letters (Devanagari's vowel signs).
    private val COMBINING = setOf(
        CharCategory.NON_SPACING_MARK,
        CharCategory.COMBINING_SPACING_MARK,
        CharCategory.ENCLOSING_MARK
    )

    private val BLOCK_ID = Regex(pattern = "\\s\\^[\\w-]+$")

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
}
