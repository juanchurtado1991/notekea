package app.notekea.editor.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.CardLine

/** Reads a note's [text] line by line to tell which ones open a block of [NoteBlocks]. */
internal class BlockReader(
    private val text: CharSequence,
    private val isDeck: Boolean,
    private val written: Int? = null
) {
    // Fences as every other reader takes them: only a fence of the same character, as long, closes one.
    private val fences = FenceTracker()

    /** Reads the line from [start] to [end], after the one [before] it. */
    fun read(before: LineRead, start: Int, end: Int): LineRead {
        val wasOpen = fences.isOpen

        val textStart = (start until end).firstOrNull {
            !text[it].isWhitespace()
        }

        val isHeading = isHeading(text = text, start = start, end = end)

        val isCard =
            isDeck &&
                !isHeading &&
                start != written &&
                isCard(text = text, start = start, end = end)

        val isFile = !wasOpen && NoteCard.isEmbed(text = text, start = start, end = end)

        val isFenceWritten =
            !wasOpen &&
                start == written &&
                opensFence(start = start, end = end)

        // The fence being typed has no end yet: the rest of the note is not its code.
        if (!isFenceWritten) fences.read(text = text, start = start, end = end)

        // A fence in a quote or a list item is part of it.
        val isFence =
            !wasOpen &&
                fences.isOpen &&
                MarkdownBlocks.isFenceChar(char = text[start])

        val isDivider = !wasOpen && isDivider(before = before, start = start, end = end)

        // Nothing else is in the line of one of these, so what follows it is another block.
        val isWhole =
            isFile ||
                isDivider ||
                isFenceWritten ||
                (isCard && !wasOpen)

        val isAlone = isWhole || isFence

        val isAfterText = before.hasContent && (
            before.isAfterBlank ||
                isHeading ||
                before.isAfterAlone
            )

        // An indented line after a blank one goes on with the list item or the code above it.
        val opens =
            textStart == start &&
                (isAfterText || (isAlone && start > 0)) &&
                !wasOpen &&
                !(isCard && before.isAfterCard)

        return LineRead(
            opensBlock = opens,
            hasContent = before.hasContent || textStart != null,
            isAfterBlank = textStart == null,
            isAfterCard = if (textStart == null) before.isAfterCard else isCard && !wasOpen,
            isAfterAlone = isWhole ||
                (
                    wasOpen &&
                        !fences.isOpen &&
                        before.isFenceAlone
                    ),
            isAfterHeading = isHeading && !wasOpen,
            isFenceAlone = if (wasOpen) before.isFenceAlone else isFence
        )
    }

    private fun opensFence(start: Int, end: Int): Boolean {
        val isCandidate = start < end && MarkdownBlocks.isFenceChar(char = text[start])
        if (!isCandidate) return false
        val line = text.substring(startIndex = start, endIndex = end)
        return MarkdownSyntax.FENCE_LINE.containsMatchIn(input = line)
    }

    /** Whether the line is a divider: dashes right under a paragraph's line make a setext title of it instead. */
    private fun isDivider(before: LineRead, start: Int, end: Int): Boolean {
        val isCandidate = start < end && MarkdownBlocks.isRuleChar(char = text[start])
        if (!isCandidate) return false
        val line = text.substring(startIndex = start, endIndex = end)

        val isUnderText =
            before.hasContent &&
                !before.isAfterBlank &&
                !before.isAfterAlone &&
                !before.isAfterHeading

        val isTitleMark =
            isUnderText &&
                MarkdownBlocks.setextLevelOf(line = line) > 0 &&
                isSetextText(start = start)

        if (isTitleMark) return false
        return NoteCard.isDivider(line = line.trimEnd())
    }

    // Whether the line that ends right before [start] is a setext title's words: no table's row ([TableRow.isInTable]),
    // its own paragraph ([MarkdownBlocks.isOwnParagraph]).
    private fun isSetextText(start: Int): Boolean {
        val linesUp = linesAbove(start = start)

        val isText = MarkdownBlocks.isSetextText(
            line = linesUp.firstOrNull().orEmpty(),
            isTableRow = TableRow.isInTable(linesUp = linesUp)
        )

        return isText && MarkdownBlocks.isOwnParagraph(linesUp = linesUp)
    }

    // The lines that end before [start], the nearest first.
    private fun linesAbove(start: Int): Sequence<String> = generateSequence(seed = start) {
        if (it <= 0) {
            null
        } else {
            text.lastIndexOf(
                char = '\n',
                startIndex = it - 2
            ) + 1
        }
    }.zipWithNext { end, lineStart ->
        text.substring(
            startIndex = lineStart,
            endIndex = end - 1
        )
    }

    // Read on every key: only a line with the card's mark is copied to be read.
    private fun isCard(text: CharSequence, start: Int, end: Int): Boolean {
        var isMarked = text.startsWith(prefix = SCHEDULE_START, startIndex = start)
        var index = start

        while (!isMarked && index < end - 1) {
            isMarked = text[index] == CARD_MARK && text[index + 1] == CARD_MARK
            index++
        }

        if (!isMarked) return false
        val line = text.substring(startIndex = start, endIndex = end)
        return CardLine.of(line = line) != null || CardLine.isSchedule(line = line)
    }

    /** A line of one to six `#` and a space, as the outline reads headings: it opens a block with no blank line. */
    private fun isHeading(text: CharSequence, start: Int, end: Int): Boolean {
        val marks = LineMarks.of(line = text.substring(startIndex = start, endIndex = end))
        val isTitled = marks.textStart > marks.headingLevel

        return marks.isSectionHeading &&
            marks.indent.isEmpty() &&
            isTitled
    }

    private companion object {
        const val CARD_MARK = ':'
        const val SCHEDULE_START = "<!--SR:"
    }
}
