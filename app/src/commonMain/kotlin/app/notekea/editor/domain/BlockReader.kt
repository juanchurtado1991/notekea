package app.notekea.editor.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.CardLine

/** Reads a note's [text] line by line to tell which lines open a block of [NoteBlocks]. */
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

        val isHeading = isHeading(text, start, end)

        val isCard =
            isDeck &&
                !isHeading &&
                start != written &&
                isCard(text, start, end)

        val isFile = !wasOpen && NoteCard.isEmbed(text, start, end)

        val isFenceWritten =
            !wasOpen &&
                start == written &&
                opensFence(start, end)

        // The fence being typed has no end yet: the rest of the note is not its code.
        if (!isFenceWritten) fences.read(text, start, end)

        // A fence in a quote or a list item is part of it.
        val isFence =
            !wasOpen &&
                fences.isOpen &&
                MarkdownBlocks.isFenceChar(text[start])

        val isDivider = !wasOpen && isDivider(before, start, end)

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
            opens,
            before.hasContent || textStart != null,
            textStart == null,
            if (textStart == null) before.isAfterCard else isCard && !wasOpen,
            isWhole ||
                (
                    wasOpen &&
                        !fences.isOpen &&
                        before.isFenceAlone
                ),
            isHeading && !wasOpen,
            if (wasOpen) before.isFenceAlone else isFence
        )
    }

    private fun opensFence(start: Int, end: Int): Boolean {
        val isCandidate = start < end && MarkdownBlocks.isFenceChar(text[start])
        if (!isCandidate) return false
        val line = text.substring(start, end)
        return MarkdownSyntax.FENCE_LINE.containsMatchIn(line)
    }

    /** Whether the line is a divider; dashes right under a paragraph line make it a setext heading instead. */
    private fun isDivider(before: LineRead, start: Int, end: Int): Boolean {
        val isCandidate = start < end && MarkdownBlocks.isRuleChar(text[start])
        if (!isCandidate) return false
        val line = text.substring(start, end)

        val isUnderText =
            before.hasContent &&
                !before.isAfterBlank &&
                !before.isAfterAlone &&
                !before.isAfterHeading

        val isTitleMark =
            isUnderText &&
                MarkdownBlocks.setextLevelOf(line = line) > 0 &&
                MarkdownBlocks.isSetextText(lineBefore(start))

        if (isTitleMark) return false
        return NoteCard.isDivider(line.trimEnd())
    }

    // The line that ends right before [start].
    private fun lineBefore(start: Int): String {
        val end = (start - 1).coerceAtLeast(0)

        val lineStart = text.lastIndexOf(
            char = '\n',
            startIndex = end - 1
        ) + 1

        return text.substring(lineStart, end)
    }

    // Read on every key: only a line with the card's mark is copied to be read.
    private fun isCard(text: CharSequence, start: Int, end: Int): Boolean {
        var isMarked = text.startsWith(CardLine.SCHEDULE_OPEN, start)
        var index = start

        while (!isMarked && index < end - 1) {
            isMarked = text[index] == CARD_MARK && text[index + 1] == CARD_MARK
            index++
        }

        if (!isMarked) return false
        val line = text.substring(start, end)
        return CardLine.of(line = line) != null || CardLine.isSchedule(line)
    }

    /** A line of one to six `#` and a space, as the outline reads headings; it opens a block without a blank line. */
    private fun isHeading(text: CharSequence, start: Int, end: Int): Boolean {
        val marks = LineMarks.of(text.substring(start, end))
        val isTitled = marks.textStart > marks.headingLevel

        return marks.isSectionHeading &&
            marks.indent.isEmpty() &&
            isTitled
    }

    private companion object {
        const val CARD_MARK = ':'
    }
}
