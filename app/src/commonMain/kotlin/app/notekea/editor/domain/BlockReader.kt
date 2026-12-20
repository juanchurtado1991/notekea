package app.notekea.editor.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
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

        val isContained = if (wasOpen) {
            before.isInItemOrQuote
        } else {
            isInItemOrQuote(before = before, start = start, end = end)
        }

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
            isFenceAlone = if (wasOpen) before.isFenceAlone else isFence,
            isInItemOrQuote = isContained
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

        val isUnderText = isParagraphGoingOn(before = before)

        val isTitleMark =
            isUnderText &&
                !before.isInItemOrQuote &&
                MarkdownBlocks.setextLevelOf(line = line) > 0 &&
                MarkdownBlocks.isSetextText(line = lineBefore(start = start))

        if (isTitleMark) return false
        return NoteCard.isDivider(line = line.trimEnd())
    }

    // Whether the line goes on with the paragraph of the line [before] it.
    private fun isParagraphGoingOn(before: LineRead): Boolean =
        before.hasContent &&
            !before.isAfterBlank &&
            !before.isAfterAlone &&
            !before.isAfterHeading

    private fun isInItemOrQuote(before: LineRead, start: Int, end: Int): Boolean =
        MarkdownBlocks.isInItemOrQuote(
            line = text.substring(startIndex = start, endIndex = end),
            isParagraphGoingOn = isParagraphGoingOn(before = before),
            wasInItemOrQuote = before.isInItemOrQuote
        )

    // The line that ends right before [start].
    private fun lineBefore(start: Int): String {
        val end = (start - 1).coerceAtLeast(minimumValue = 0)

        val lineStart = text.lastIndexOf(
            char = '\n',
            startIndex = end - 1
        ) + 1

        return text.substring(startIndex = lineStart, endIndex = end)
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
