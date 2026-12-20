package app.notekea.cards.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.CardLine
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck

/**
 * The cards of a note as Obsidian's Spaced Repetition plugin writes them, so both apps read and schedule the same
 * cards: a note with the tag `#flashcards`, a card per `Question::Answer` line outside code, its schedule in
 * `<!--SR:!YYYY-MM-DD,interval,ease-->` at the end of the line or on the line below.
 */
object CardFormat {
    const val TAG = "#" + StudyDeck.TAG

    private const val HEADING = "\n## Flashcards\n\n"
    private const val SEPARATOR = CardLine.SEPARATOR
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

        val lines = text.lines()
        val fences = FenceTracker()

        return lines.mapIndexedNotNull { index, line ->
            val inCode = fences.read(text = line)
            if (inCode || SEPARATOR !in line) return@mapIndexedNotNull null

            cardOf(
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
        val lines = text.lines().toMutableList()
        val due = card.due ?: return text
        val comment = "<!--SR:!${due.iso},${card.interval},${card.ease}-->"
        val below = lines.getOrNull(index = card.line + 1)

        if (below != null && below.trim().let { SCHEDULE.matches(input = it) }) {
            lines[card.line + 1] = comment
        } else {
            lines[card.line] = SCHEDULE.replace(
                input = lines[card.line],
                replacement = ""
            ).trimEnd() + " " + comment
        }

        return lines.joinToString(separator = "\n")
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

    /** [card] as it is in [text] now: at its line, or found by its question when the note moved on; null when gone. */
    fun located(text: String, card: StudyCard): StudyCard? {
        val current = cardsOf(note = card.note, text = text)

        return current.firstOrNull {
            it.line == card.line && it.question == card.question
        }
            ?: current.firstOrNull { it.question == card.question }
    }

    /**
     * [text] with [card] written as [with] on its line, where it starts again as a new card: its schedule, on its line
     * or below, goes with the old wording, and the line keeps its indent, its quote marks and its list's marker.
     */
    fun replaced(text: String, card: StudyCard, with: ProposedCard): String {
        val lines = text.lines().toMutableList()
        val line = lines[card.line]
        val marks = LineMarks.of(line = line)
        val lead = line.take(n = marks.blockStart)
        val mark = if (marks.isListItem) marks.marker + " " else ""

        lines[card.line] = lead + mark + lineOf(
            card = with,
            marks = lead + mark
        )

        val below = lines.getOrNull(index = card.line + 1)
        val isScheduleBelow = below != null && SCHEDULE.matches(input = below.trim())
        if (isScheduleBelow) lines.removeAt(index = card.line + 1)
        return lines.joinToString(separator = "\n")
    }

    // A card's line after [marks]: its question and answer, and its sentence in a comment the plugin keeps and shows
    // nothing of.
    private fun lineOf(card: ProposedCard, marks: String = ""): String =
        CardLine.written(question = card.question, answer = card.answer, marks = marks) + " " +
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

    private fun cardOf(
        note: RelativePath,
        index: Int,
        line: String,
        text: String,
        below: String?
    ): StudyCard? {
        val schedule = SCHEDULE.find(input = line) ?: below?.trim()?.let {
            SCHEDULE.matchEntire(input = it)
        }

        val source = SOURCE
            .find(input = line)
            ?.groupValues
            ?.get(1)
            ?.trim()

        val card = CardLine.of(line = line) ?: return null

        val values = schedule
            ?.groupValues
            ?.drop(n = 1)
            ?.map { it.toInt() }

        return StudyCard(
            note = note,
            line = index,
            question = card.question,
            answer = card.answer,
            due = values?.let {
                CalendarDate(
                    year = it[0],
                    month = it[1],
                    day = it[2]
                )
            },
            interval = values?.get(3) ?: 0,
            ease = values?.get(4) ?: CardSchedule.START_EASE,
            source = source,
            isOutdated = source != null && !isQuoted(sentence = source, text = text)
        )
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
