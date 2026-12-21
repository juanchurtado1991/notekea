package app.notekea.cards.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.CardLine
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck

/**
 * The cards of a note tagged `#flashcards` as Obsidian's Spaced Repetition plugin writes them: a `Question::Answer`
 * line outside code (two for `Question:::Answer`), its `<!--SR:…-->` schedule on the line or below. Only the card's
 * lines change, their line breaks (`\r\n` too) kept.
 */
object CardFormat {
    const val TAG = "#" + StudyDeck.TAG

    private const val HEADING = "\n## Flashcards\n\n"
    private const val SEPARATOR = CardLine.SEPARATOR
    private const val LINE_BREAK = StringPatterns.NEW_LINE
    private const val CARRIAGE_RETURN = "\r"
    private val SCHEDULE = CardLine.SCHEDULE

    // The sentence a card comes from, before its schedule: on its own line it would cost the card its schedule in
    // the plugin, which skips the line after a comment.
    private const val SOURCE_OPEN = "<!--source: "
    private const val SOURCE_CLOSE = "-->"
    private val SOURCE = CardLine.SOURCE
    private const val MIN_SENTENCE = 12

    /** The cards of the note at [note] with [text]; none in a note without the deck's tag ([TAG]). */
    fun cardsOf(note: RelativePath, text: String): List<StudyCard> {
        if (!StudyDeck.isTagged(text = text)) return emptyList()

        val lines = text.split(LINE_BREAK).map { contentOf(line = it) }
        val fences = FenceTracker()

        return lines.flatMapIndexed { index, line ->
            val inCode = fences.read(text = line)
            if (inCode || SEPARATOR !in line) return@flatMapIndexed emptyList()

            cardsOn(
                note = note,
                index = index,
                line = line,
                below = lines.getOrNull(index = index + 1),
                text = text
            )
        }
    }

    /** [text] with [card]'s schedule written on its line, in place of the one it had. */
    fun scheduled(text: String, card: StudyCard): String {
        val lines = text.split(LINE_BREAK).toMutableList()
        val due = card.due ?: return text
        val below = lines.getOrNull(index = card.line + 1)?.let { contentOf(line = it).trim() }
        val isScheduleBelow = below != null && SCHEDULE.matches(input = below)
        val at = if (isScheduleBelow) card.line + 1 else card.line
        val line = contentOf(line = lines[at])

        // The other side's part of a two-way card's comment is kept: a second comment beside it breaks the card for
        // the plugin.
        val comment = CardScheduleComment.written(
            comment = SCHEDULE.find(input = line)?.value,
            card = card,
            due = due
        )

        val written = if (isScheduleBelow) {
            comment
        } else {
            SCHEDULE.replace(input = line, replacement = "").trimEnd() + " " + comment
        }

        lines[at] = written + endOf(line = lines[at])
        return lines.joinToString(separator = LINE_BREAK)
    }

    /**
     * New cards to add at a note's end, under a heading and the tag the plugin looks for, a blank line between them
     * (lines one under another read as one paragraph), each with its sentence in a comment.
     */
    fun blockOf(cards: List<ProposedCard>): String {
        val lines = cards.joinToString(separator = "\n\n") { lineOf(card = it) }
        return "\n" + HEADING + TAG + "\n\n" + lines + "\n"
    }

    /**
     * What a card written by hand adds at the end of [text]: its line, under the cards' heading and tag when the note
     * has no deck yet, so the plugin and Study find it.
     */
    fun handAdded(text: String, question: String, answer: String): String {
        val line = CardLine.written(question = question, answer = answer)
        val isLineStart = text.isEmpty() || text.endsWith(suffix = "\n")
        val start = if (isLineStart) "" else "\n"
        if (!StudyDeck.isTagged(text = text)) return start + HEADING + TAG + "\n\n" + line + "\n"

        // Apart from the card above it, as the chat's are.
        val gap = if (text.endsWith(suffix = "\n\n")) "" else "\n"
        return start + gap + line + "\n"
    }

    /**
     * [card] as it is in [text] now: at its line, else found by its question and answer when the note moved on, else
     * the card at its line that asks the same (its answer edited); null when gone. By its question alone, another card
     * that asks the same would get the schedule.
     */
    fun located(text: String, card: StudyCard): StudyCard? {
        val current = cardsOf(note = card.note, text = text).filter { it.side == card.side }
        val same = current.filter { it.question == card.question }

        return same.firstOrNull {
            it.line == card.line && it.answer == card.answer
        }
            ?: same.firstOrNull { it.answer == card.answer }
            ?: same.firstOrNull { it.line == card.line }
    }

    /**
     * [text] with [card] written as [with] on its line, where it starts again as a new card: its schedule, on its line
     * or below, goes with the old wording, and the line keeps its indent, its quote marks and its list's marker. A
     * two-way card stays one, both its sides new.
     */
    fun replaced(text: String, card: StudyCard, with: ProposedCard): String {
        val lines = text.split(LINE_BREAK).toMutableList()
        val line = contentOf(line = lines[card.line])
        val marks = LineMarks.of(line = line)
        val lead = line.take(n = marks.blockStart)
        val mark = if (marks.isListItem) marks.marker + " " else ""

        val wording = lineOf(
            card = with,
            marks = lead + mark,
            isTwoWay = CardLine.of(line = line)?.isTwoWay == true
        )

        lines[card.line] = lead + mark + wording + endOf(line = lines[card.line])

        val below = lines.getOrNull(index = card.line + 1)
        val isScheduleBelow = below != null && SCHEDULE.matches(input = below.trim())
        if (isScheduleBelow) lines.removeAt(index = card.line + 1)
        return lines.joinToString(separator = LINE_BREAK)
    }

    // A card's line after [marks]: its question and answer, and its sentence in a comment the plugin keeps and shows
    // nothing of.
    private fun lineOf(card: ProposedCard, marks: String = "", isTwoWay: Boolean = false): String =
        CardLine.written(
            question = card.question,
            answer = card.answer,
            marks = marks,
            isTwoWay = isTwoWay
        ) + " " +
            SOURCE_OPEN + clean(card.sentence).replace(
                oldValue = "--",
                newValue = "-"
            ) + SOURCE_CLOSE

    /** Whether [line] is a card's or its schedule's, as [cardsOf] reads a note. */
    fun isCardLine(line: String): Boolean = SEPARATOR in line || CardLine.isSchedule(line = line)

    /** Whether [text] is long enough to be a card's sentence, told from another when looked for in its note. */
    fun isSentence(text: String): Boolean = plain(text = text).length >= MIN_SENTENCE

    /**
     * Whether [text] is a fact by its name, a card's sentence however short ("servings: 6"): a value that says
     * something, not a link, an address or a yes or no.
     */
    fun isNamedFact(text: String): Boolean {
        val value = CardPatterns
            .NAMED_FACT
            .matchEntire(input = text.trim())
            ?.groupValues
            ?.get(index = 1)
            ?: return false

        val unlinked = MarkdownPatterns.LINK.replace(input = value, replacement = "")
        val said = CardPatterns.ADDRESS.replace(input = unlinked, replacement = "")
        val isSaid = said.any { it.isLetterOrDigit() }
        return isSaid && !CardPatterns.isFlag(value = said)
    }

    /** Whether [sentence] is written in [text], case, spaces and marks aside, the cards' own comments left out. */
    fun isQuoted(sentence: String, text: String): Boolean {
        val unsourced = SOURCE.replace(input = text, replacement = "")
        if (isSentence(text = sentence)) return plain(text = sentence) in plain(text = unsourced)

        // A short fact is found by its whole words: "servings: 6" is not in "servings: 60".
        return isNamedFact(text = sentence) && " ${wordsOf(text = sentence)} " in " ${wordsOf(text = unsourced)} "
    }

    // The cards of a card's line: one, or a two-way card's two sides.
    private fun cardsOn(
        note: RelativePath,
        index: Int,
        line: String,
        text: String,
        below: String?
    ): List<StudyCard> {
        val card = CardLine.of(line = line) ?: return emptyList()

        val comment = SCHEDULE.find(input = line)?.value
            ?: below?.trim()?.takeIf { SCHEDULE.matches(input = it) }

        val parts = comment?.let { CardScheduleComment.partsOf(comment = it) }.orEmpty()

        val source = SOURCE
            .find(input = line)
            ?.groupValues
            ?.get(1)
            ?.trim()

        val forward = StudyCard(
            note = note,
            line = index,
            question = card.question,
            answer = card.answer,
            source = source,
            isOutdated = source != null && !isQuoted(sentence = source, text = text)
        ).scheduledBy(part = parts.getOrNull(index = StudyCard.FORWARD))

        // The plugin reads the parts in the sides' order, so the reverse side waits for the forward side's first
        // answer: answered first, its part would be read as the forward side's.
        if (!card.isTwoWay || parts.isEmpty()) return listOf(forward)

        val reverse = forward.copy(
            question = card.answer,
            answer = card.question,
            side = StudyCard.REVERSE,
            due = null,
            interval = 0,
            ease = CardSchedule.START_EASE
        ).scheduledBy(part = parts.getOrNull(index = StudyCard.REVERSE))

        return listOf(forward, reverse)
    }

    private fun StudyCard.scheduledBy(part: CardScheduleComment.Part?): StudyCard =
        if (part == null) this else copy(due = part.due, interval = part.interval, ease = part.ease)

    // A line without the `\r` of a `\r\n` break, which [endOf] gives back when it is written: split by lines(), an
    // answer would turn the whole note's `\r\n` into `\n`.
    private fun contentOf(line: String): String = line.removeSuffix(suffix = CARRIAGE_RETURN)

    private fun endOf(line: String): String = if (line.endsWith(suffix = CARRIAGE_RETURN)) {
        CARRIAGE_RETURN
    } else {
        StringPatterns.EMPTY
    }

    private fun plain(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    // As written, but for its case: a fact quoted is the note's own words, as a sentence is ([plain]).
    private fun wordsOf(text: String): String = CardPatterns
        .WORD
        .findAll(input = text.lowercase())
        .joinToString(separator = " ") { it.value }

    private fun clean(text: String): String = text
        .replace(SEPARATOR, ":")
        .replace('\n', ' ')
        .trim()
}
