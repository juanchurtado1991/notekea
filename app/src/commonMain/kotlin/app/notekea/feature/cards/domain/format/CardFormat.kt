package app.notekea.feature.cards.domain.format

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.cards.CardLine
import app.notekea.core.notes.domain.cards.StudyDeck
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.cards.domain.making.ProposedCard
import app.notekea.feature.cards.domain.study.CardSchedule
import app.notekea.feature.cards.domain.study.CardScheduleComment
import app.notekea.feature.cards.domain.study.StudyCard

object CardFormat {
    const val TAG = "#" + StudyDeck.TAG

    private const val HEADING = "\n## Flashcards\n\n"
    private const val SEPARATOR = CardLine.SEPARATOR
    private const val LINE_BREAK = StringPatterns.NEW_LINE
    private const val CARRIAGE_RETURN = "\r"
    private val SCHEDULE = CardLine.SCHEDULE

    // On its own line this comment would cost the card its schedule: the plugin skips the line after a comment.
    private const val SOURCE_OPEN = "<!--source: "
    private const val SOURCE_CLOSE = "-->"
    private val SOURCE = CardLine.SOURCE
    private const val MIN_SENTENCE = 12

    fun cardsOf(note: RelativePath, text: String): List<StudyCard> {
        if (!StudyDeck.isTagged(text)) return emptyList()

        val lines = text.split(LINE_BREAK).map { contentOf(it) }
        val fences = FenceTracker()

        return lines.flatMapIndexed { index, line ->
            val inCode = fences.read(line)
            if (inCode || SEPARATOR !in line) return@flatMapIndexed emptyList()

            cardsOn(
                note,
                index,
                line,
                below = lines.getOrNull(index + 1),
                text = text
            )
        }
    }

    fun scheduled(text: String, card: StudyCard): String {
        val lines = text.split(LINE_BREAK).toMutableList()
        val due = card.due ?: return text
        val below = lines.getOrNull(card.line + 1)?.let { contentOf(it).trim() }
        val isScheduleBelow = below != null && SCHEDULE.matches(below)
        val at = if (isScheduleBelow) card.line + 1 else card.line
        val line = contentOf(lines[at])

        // Keep the other side's part of a two-way card: a second comment would break the card for the plugin.
        val comment = CardScheduleComment.written(
            comment = SCHEDULE.find(line)?.value,
            card = card,
            due = due
        )

        val written = if (isScheduleBelow) {
            comment
        } else {
            SCHEDULE.replace(input = line, replacement = "").trimEnd() + " " + comment
        }

        lines[at] = written + endOf(lines[at])
        return lines.joinToString(LINE_BREAK)
    }

    fun blockOf(cards: List<ProposedCard>): String {
        val lines = cards.joinToString("\n\n") { lineOf(it) }
        return "\n" + HEADING + TAG + "\n\n" + lines + "\n"
    }

    fun handAdded(text: String, question: String, answer: String): String {
        val line = CardLine.written(question, answer)
        val isLineStart = text.isEmpty() || text.endsWith("\n")
        val start = if (isLineStart) "" else "\n"
        if (!StudyDeck.isTagged(text)) return start + HEADING + TAG + "\n\n" + line + "\n"

        val gap = if (text.endsWith("\n\n")) "" else "\n"
        return start + gap + line + "\n"
    }

    /** Never match by question alone: another card asking the same would get the schedule. */
    fun located(text: String, card: StudyCard): StudyCard? {
        val current = cardsOf(note = card.note, text = text).filter { it.side == card.side }
        val same = current.filter { it.question == card.question }

        return same.firstOrNull {
            it.line == card.line && it.answer == card.answer
        }
            ?: same.firstOrNull { it.answer == card.answer }
            ?: same.firstOrNull { it.line == card.line }
    }

    fun replaced(text: String, card: StudyCard, with: ProposedCard): String {
        val lines = text.split(LINE_BREAK).toMutableList()
        val line = contentOf(lines[card.line])
        val marks = LineMarks.of(line)
        val lead = line.take(marks.blockStart)
        val mark = if (marks.isListItem) marks.marker + " " else ""

        val wording = lineOf(
            with,
            lead + mark,
            CardLine.of(line = line)?.isTwoWay == true
        )

        lines[card.line] = lead + mark + wording + endOf(lines[card.line])

        val below = lines.getOrNull(card.line + 1)
        val isScheduleBelow = below != null && SCHEDULE.matches(below.trim())
        if (isScheduleBelow) lines.removeAt(card.line + 1)
        return lines.joinToString(LINE_BREAK)
    }

    private fun lineOf(card: ProposedCard, marks: String = "", isTwoWay: Boolean = false): String = CardLine.written(
        question = card.question,
        answer = card.answer,
        marks = marks,
        isTwoWay = isTwoWay
    ) + " " +
        SOURCE_OPEN + clean(card.sentence).replace("--", "-") + SOURCE_CLOSE

    fun isCardLine(line: String): Boolean = SEPARATOR in line || CardLine.isSchedule(line)

    fun isSentence(text: String): Boolean = TextFolder.lettersAndDigits(text).length >= MIN_SENTENCE

    fun isNamedFact(text: String): Boolean {
        val value = CardPatterns
            .NAMED_FACT
            .matchEntire(text.trim())
            ?.groupValues
            ?.get(index = 1)
            ?: return false

        val said = CardPatterns.saidOf(value)
        val isSaid = said.any { it.isLetterOrDigit() }
        return isSaid && !CardPatterns.isFlag(said)
    }

    fun isQuoted(sentence: String, text: String): Boolean {
        val unsourced = SOURCE.replace(text, "")
        if (isSentence(sentence)) return TextFolder.lettersAndDigits(sentence) in TextFolder.lettersAndDigits(unsourced)

        return isNamedFact(sentence) && " ${wordsOf(sentence)} " in " ${wordsOf(unsourced)} "
    }

    private fun cardsOn(
        note: RelativePath,
        index: Int,
        line: String,
        text: String,
        below: String?
    ): List<StudyCard> {
        val card = CardLine.of(line) ?: return emptyList()

        val comment = SCHEDULE.find(line)?.value
            ?: below?.trim()?.takeIf { SCHEDULE.matches(it) }

        val parts = comment?.let { CardScheduleComment.partsOf(it) }.orEmpty()

        val source = SOURCE
            .find(line)
            ?.groupValues
            ?.get(1)
            ?.trim()

        val forward = StudyCard(
            note = note,
            line = index,
            question = card.question,
            answer = card.answer,
            source = source,
            isOutdated = source != null && !isQuoted(source, text)
        ).scheduledBy(parts.getOrNull(StudyCard.FORWARD))

        // The plugin reads schedule parts in side order, so the reverse side waits for the forward side's first answer.
        if (!card.isTwoWay || parts.isEmpty()) return listOf(forward)

        val reverse = forward
            .copy(
                question = card.answer,
                answer = card.question,
                side = StudyCard.REVERSE,
                due = null,
                interval = 0,
                ease = CardSchedule.START_EASE
            ).scheduledBy(parts.getOrNull(StudyCard.REVERSE))

        return listOf(forward, reverse)
    }

    private fun StudyCard.scheduledBy(part: CardScheduleComment.Part?): StudyCard =
        if (part == null) this else copy(due = part.due, interval = part.interval, ease = part.ease)

    // Drop only the `\r`, restored on writing; lines() would turn every `\r\n` into `\n`.
    private fun contentOf(line: String): String = line.removeSuffix(CARRIAGE_RETURN)

    private fun endOf(line: String): String = if (line.endsWith(CARRIAGE_RETURN)) {
        CARRIAGE_RETURN
    } else {
        StringPatterns.EMPTY
    }

    private fun wordsOf(text: String): String = CardPatterns
        .WORD
        .findAll(input = text.lowercase())
        .joinToString(" ") { it.value }

    private fun clean(text: String): String = text
        .replace(SEPARATOR, ":")
        .replace('\n', ' ')
        .trim()
}
