package app.notekea.core.documents.data

import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentPart
import app.notekea.core.documents.domain.DocumentPartKind
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.StringPatterns
import org.xml.sax.Attributes
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler

/**
 * Tika's XHTML of a document as Markdown: headings, paragraphs, list items and tables as a person would write them,
 * a `## Page n` before each page of a PDF and `## Slide n` before each slide, `## Sheet` and its name before each
 * sheet of a workbook, and the [DocumentPart] of each, so a citation knows the page it is on. A cell is one line of its
 * row: whatever it holds (paragraphs, a list, another table) is parted by spaces. A table whose rows have one cell
 * each only lays the page out, and what it holds is written as if it were not there; a workbook's never does.
 */
internal class MarkdownContentHandler(
    private val format: DocumentFormat,
    private val maxChars: Int
) : DefaultHandler() {
    private val text = StringBuilder()
    private val line = StringBuilder()
    private val parts = mutableListOf<DocumentPart>()
    private val row = mutableListOf<String>()
    private var heading = 0
    private var isListItem = false
    private var rowsInTable = 0
    private var openCells = 0
    private var pages = 0
    private var slides = 0
    private var sheets = 0
    private var isSheetTitle = false
    private var isInHead = false

    // The element being read inside a table, which is held until it ends: only then is it known to be one.
    private var held: Element? = null
    private var heldChars = 0

    /** Whether the text reached [maxChars]: the parse was stopped there, and the parts end within it. */
    var isFull = false
        private set

    fun result(): DocumentText {
        held?.let { writeHeld(it.outermost) }
        flush()
        closeLastPart()

        val written = text.toString().trimEnd() + "\n"

        // The trimmed end may be shorter than where the last part closed.
        return DocumentText(
            written,
            parts.map {
                it.copy(range = it.range.first until minOf(it.range.last + 1, written.length))
            }
        )
    }

    override fun startElement(
        uri: String?,
        localName: String?,
        qName: String?,
        attributes: Attributes?
    ) {
        val name = (localName ?: qName).orEmpty().lowercase()
        val css = attributes?.getValue(CLASS).orEmpty()
        val parent = held
        val isHeld = parent != null || (name == TABLE && format != DocumentFormat.EXCEL)

        if (isHeld) held = Element(name, css, parent) else open(name, css)
    }

    override fun endElement(uri: String?, localName: String?, qName: String?) {
        val ended = held ?: return close((localName ?: qName).orEmpty().lowercase())
        if (ended.parent == null) writeHeld(ended) else held = ended.parent
    }

    private fun writeHeld(table: Element) {
        held = null
        heldChars = 0
        write(table)
    }

    // In a table that only lays the page out ([isLaidOut]), the table, its rows and its cells are plain blocks.
    private fun write(element: Element, isLaidOut: Boolean = false) {
        val isLayout = if (element.name == TABLE) element.isLayout else isLaidOut
        val isPlain = isLayout && element.name in TABLE_PARTS
        val name = if (isPlain) DIV else element.name

        open(name, element.css.takeUnless { isPlain }.orEmpty())

        element.children.forEach {
            if (it is Element) write(it, isLayout) else write(it.toString())
        }

        close(name)
    }

    private fun open(name: String, css: String) {
        when {
            name in CELLS -> startCell()

            openCells > 0 -> if (isBlock(name)) space()

            name == DIV &&
                css == PAGE &&
                format == DocumentFormat.PDF -> part(DocumentPartKind.PAGE)

            name == DIV && css == SLIDE -> part(DocumentPartKind.SLIDE)

            name == DIV &&
                (css == SHEET || css == PAGE) &&
                format == DocumentFormat.EXCEL -> isSheetTitle = true

            name == HEAD -> isInHead = true

            isHeading(name) -> start(name[1].digitToInt())

            name == LIST_ITEM -> startItem()

            name == ROW -> row.clear()

            isBlock(name) -> flush()
        }
    }

    private fun close(name: String) {
        when {
            name in CELLS -> {
                endCell()
            }

            openCells > 0 -> {
                if (isBlock(name)) space()
            }

            name == HEAD -> {
                isInHead = false
            }

            isHeading(name) -> {
                endHeading()
            }

            name == TABLE -> {
                endTable()
            }

            name == ROW -> {
                endRow()
            }

            name == LIST_ITEM -> {
                flush()
                isListItem = false
            }

            isBlock(name) -> {
                flush()
            }
        }
    }

    private fun isHeading(name: String): Boolean =
        name.length == 2 && name[0] == 'h' && name[1].isDigit()

    private fun isBlock(name: String): Boolean = name in BLOCKS || isHeading(name)

    override fun characters(ch: CharArray, start: Int, length: Int) {
        if (isInHead) return
        val piece = String(ch, start, length).replace(StringPatterns.WHITESPACE, " ")
        val parent = held ?: return write(piece)
        parent.children += piece
        if (piece.isNotBlank()) heldChars += length
        stopIfFull(heldChars)
    }

    private fun write(piece: String) {
        val isSpaceAgain = piece.isBlank() && (line.isEmpty() || line.endsWith(' '))
        if (isSpaceAgain) return
        line.append(piece)
        stopIfFull(line.length)
    }

    // A long document stops being read at the limit, so it is never held whole; what was read is then written.
    private fun stopIfFull(waiting: Int) {
        if (isFull || text.length + waiting <= maxChars) return
        isFull = true
        throw SAXException(FULL)
    }

    private fun start(level: Int) {
        flush()
        heading = level.coerceIn(1, MAX_HEADING)
    }

    private fun endHeading() {
        val title = line.toString().trim()
        line.clear()

        if (isSheetTitle) {
            isSheetTitle = false
            part(DocumentPartKind.SHEET, title)
        } else if (title.isNotEmpty()) {
            // A document's own headings sit under the page or slide headings.
            val level = if (parts.isEmpty()) heading else heading + 2
            paragraph("#".repeat(n = level.coerceAtMost(MAX_HEADING)) + " " + title)
        }

        heading = 0
    }

    private fun startItem() {
        flush()
        isListItem = true
    }

    private fun startCell() {
        if (openCells == 0) line.clear() else space()
        openCells++
    }

    private fun endCell() {
        openCells--
        if (openCells > 0) return space()

        row += line
            .toString()
            .trim()
            .replace(oldValue = "|", newValue = "\\|")
            .also { line.clear() }
    }

    private fun space() {
        val isApart = line.isEmpty() || line.endsWith(' ')
        if (!isApart) line.append(' ')
    }

    private fun endTable() {
        flush()
        if (rowsInTable > 0) text.append('\n')
        rowsInTable = 0
    }

    private fun endRow() {
        val isEmptyRow = row.isEmpty() || row.all { it.isEmpty() }
        if (isEmptyRow) return

        text
            .append("| ")
            .append(row.joinToString(" | "))
            .append(" |\n")

        if (rowsInTable == 0) {
            text
                .append("|")
                .append(" --- |".repeat(row.size))
                .append('\n')
        }

        rowsInTable++
        row.clear()
    }

    /** Starts a new page, slide or sheet: the last one ends here. */
    private fun part(kind: DocumentPartKind, title: String? = null) {
        flush()
        closeLastPart()

        val number = when (kind) {
            DocumentPartKind.PAGE -> ++pages
            DocumentPartKind.SLIDE -> ++slides
            DocumentPartKind.SHEET -> ++sheets
            DocumentPartKind.SECTION -> parts.size + 1
        }

        val name = title ?: "${LABELS.getValue(kind)} $number"

        val heading = when (kind) {
            DocumentPartKind.SHEET -> "## ${LABELS.getValue(kind)}: $name"
            else -> "## $name"
        }

        val needsBreak = text.isNotEmpty() && !text.endsWith("\n\n")
        if (needsBreak) text.append('\n')
        val start = text.length
        text.append(heading).append("\n\n")

        parts += DocumentPart(
            kind,
            number,
            name,
            start until start
        )
    }

    private fun closeLastPart() {
        val last = parts.lastOrNull() ?: return
        parts[parts.lastIndex] = last.copy(range = last.range.first until text.length)
    }

    private fun flush() {
        val value = line.toString().trim()
        line.clear()
        if (value.isEmpty()) return
        paragraph(if (isListItem) "- $value" else value)
    }

    private fun paragraph(value: String) {
        text.append(value).append(if (isListItem) "\n" else "\n\n")
    }

    /** An element inside a table, with its texts and elements in order. */
    private class Element(
        val name: String,
        val css: String,
        val parent: Element?
    ) {
        val children = mutableListOf<Any>()

        init {
            parent?.children?.add(this)
        }

        val outermost: Element
            get() = parent?.outermost ?: this

        val isLayout: Boolean
            get() = all(ROWS).all { it.all(CELLS).size <= 1 }

        /** Its elements named one of [names], a table's inside it left to that table. */
        private fun all(names: Set<String>): List<Element> = children.filterIsInstance<Element>().flatMap {
            when (it.name) {
                in names -> listOf(it)
                TABLE -> emptyList()
                else -> it.all(names)
            }
        }
    }

    private companion object {
        const val FULL = "The document is longer than Notekea reads"
        const val CLASS = "class"
        const val DIV = "div"
        const val PAGE = "page"
        const val SLIDE = "slide-content"
        const val SHEET = "sheet"
        const val HEAD = "head"
        const val LIST_ITEM = "li"
        const val TABLE = "table"
        const val ROW = "tr"
        const val MAX_HEADING = 6
        val CELLS = setOf("td", "th")
        val ROWS = setOf(ROW)
        val TABLE_PARTS = CELLS + ROWS + TABLE

        val BLOCKS = setOf(
            "p",
            "div",
            "blockquote",
            "pre",
            "br",
            "ul",
            "ol",
            LIST_ITEM,
            TABLE,
            ROW,
            "section",
            "article"
        )
        val LABELS = mapOf(
            DocumentPartKind.PAGE to "Page",
            DocumentPartKind.SLIDE to "Slide",
            DocumentPartKind.SHEET to "Sheet",
            DocumentPartKind.SECTION to "Section"
        )
    }
}
