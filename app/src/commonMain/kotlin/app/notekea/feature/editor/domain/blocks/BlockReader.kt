package app.notekea.feature.editor.domain.blocks

import app.notekea.core.common.lineStartAt
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.cards.CardLine

internal class BlockReader(
    private val text: CharSequence,
    private val isDeck: Boolean,
    private val written: Int? = null
) {
    private val fences = FenceTracker()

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

        val isFence =
            !wasOpen &&
                fences.isOpen &&
                MarkdownBlocks.isFenceChar(text[start])

        val isDivider = !wasOpen && isDivider(before, start, end)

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

    /** Dashes right under a paragraph line make a setext heading, not a divider. */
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

    private fun lineBefore(start: Int): String {
        val end = (start - 1).coerceAtLeast(0)
        return text.substring(text.lineStartAt(end), end)
    }

    // Read on every key, so only a line with the card's mark is copied.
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
