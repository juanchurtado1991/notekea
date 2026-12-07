package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck

/**
 * The cards of a note as Obsidian's Spaced Repetition plugin writes them, so both apps read and schedule the same
 * cards: a note with the tag `#flashcards`, a card per `Question::Answer` line outside code, its schedule in
 * `<!--SR:!YYYY-MM-DD,interval,ease-->` at the end of the line or on the line below.
 */
object CardFormat {
    const val TAG = "#" + StudyDeck.TAG

    // The tag in the text in any case ("#Flashcards"), or among the note's properties ("tags: [flashcards]",
    // "- flashcards"): a deck tagged there had no cards (the code review of 2026-11-13).
    private val DECK = Regex(
        pattern = "#flashcards\\b|^\\s*(tags:.*|-\\s*)\\bflashcards\\b",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )
    private const val HEADING = "\n## Flashcards\n\n"
    private const val SEPARATOR = "::"
    private const val FENCE = "```"
    private val SCHEDULE = Regex(pattern = "<!--SR:!(\\d{4})-(\\d{2})-(\\d{2}),(\\d+),(\\d+)-->")

    // The sentence a card comes from, before its schedule: on its own line it would cost the card its schedule in
    // the plugin, which skips the line after a comment (its parser, read 2026-11-26).
    private const val SOURCE_OPEN = "<!--source: "
    private const val SOURCE_CLOSE = "-->"
    private val SOURCE = Regex(pattern = "<!--source:(.*?)-->")
    private const val MIN_SENTENCE = 12

    /** The cards of the note at [note] with [text]; none in a note without the deck's tag ([TAG]). */
    fun cardsOf(note: RelativePath, text: String): List<StudyCard> {
        if (!DECK.containsMatchIn(input = text)) return emptyList()

        val lines = text.lines()
        var inCode = false

        return lines.mapIndexedNotNull { index, line ->
            if (line.trimStart().startsWith(prefix = FENCE)) inCode = !inCode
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
     * (lines one under another read as one paragraph, 2026-12-07), each with its sentence in a comment.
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
        val line = clean(question) + SEPARATOR + clean(answer)
        val isLineStart = text.isEmpty() || text.endsWith(suffix = "\n")
        val start = if (isLineStart) "" else "\n"
        if (!DECK.containsMatchIn(input = text)) return start + HEADING + TAG + "\n\n" + line + "\n"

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
     * or below, goes with the old wording, and the line keeps its indent and list mark.
     */
    fun replaced(text: String, card: StudyCard, with: ProposedCard): String {
        val lines = text.lines().toMutableList()
        val line = lines[card.line]
        val lead = line.takeWhile { it.isWhitespace() }
        val mark = if (line.trimStart().startsWith(prefix = "- ")) "- " else ""
        lines[card.line] = lead + mark + lineOf(card = with)
        val below = lines.getOrNull(index = card.line + 1)
        val isScheduleBelow = below != null && SCHEDULE.matches(input = below.trim())
        if (isScheduleBelow) lines.removeAt(index = card.line + 1)
        return lines.joinToString(separator = "\n")
    }

    // A card's line: its question and answer, and its sentence in a comment the plugin keeps and shows nothing of.
    private fun lineOf(card: ProposedCard): String =
        clean(card.question) + SEPARATOR + clean(card.answer) + " " +
            SOURCE_OPEN + clean(card.sentence).replace(
                oldValue = "--",
                newValue = "-"
            ) + SOURCE_CLOSE

    /** Whether [line] is a card's or its schedule's, as [cardsOf] reads a note. */
    fun isCardLine(
        line: String
    ): Boolean = SEPARATOR in line || SCHEDULE.matches(input = line.trim())

    /** Whether [text] is long enough to be a card's sentence, told from another when looked for in its note. */
    fun isSentence(text: String): Boolean = plain(text = text).length >= MIN_SENTENCE

    /** Whether [sentence] is written in [text], case, spaces and marks aside, the cards' own comments left out. */
    fun isQuoted(sentence: String, text: String): Boolean {
        val written = plain(text = SOURCE.replace(input = text, replacement = ""))
        return isSentence(text = sentence) && plain(text = sentence) in written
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

        val content = SOURCE.replace(
            input = SCHEDULE.replace(input = line, replacement = ""),
            replacement = ""
        ).trim()

        val question = content
            .substringBefore(delimiter = SEPARATOR)
            .trim()
            .removePrefix(prefix = "- ")
            .trim()

        val answer = content.substringAfter(delimiter = SEPARATOR).trim()
        val isHalf = question.isEmpty() || answer.isEmpty()
        if (isHalf) return null

        val values = schedule
            ?.groupValues
            ?.drop(n = 1)
            ?.map { it.toInt() }

        return StudyCard(
            note = note,
            line = index,
            question = question,
            answer = answer,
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

    private fun clean(text: String): String = text
        .replace(SEPARATOR, ":")
        .replace('\n', ' ')
        .trim()
}
