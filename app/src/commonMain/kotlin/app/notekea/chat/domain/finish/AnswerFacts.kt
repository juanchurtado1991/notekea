package app.notekea.chat.domain.finish

import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.turn.Found
import app.notekea.core.domain.WholeWord
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The dates, figures and names an answer lost: written in the loop's conclusion and in what was found, missing from
 * the answer written from them. What the request itself writes is no loss: asked about "the Lisbon trip" or "November
 * 2026", an answer need not say it again. Figures are compared by their digits (1,550 and 1.550 are one), a date by its
 * day as well. Which words are names is for [AnswerNames] to say.
 */
internal object AnswerFacts {
    /**
     * The dates, figures and tasks of [conclusion] that [found] writes as well and neither [answer] nor the request
     * [asked] does.
     */
    fun lost(
        conclusion: String,
        found: List<Found>,
        answer: String,
        asked: String
    ): List<String> {
        val told = Found.textsOf(found).joinToString("\n")
        val backed = digitsOf(factsOf(told))

        // Every number the answer writes, one digit too and its zeros trimmed, for a day: "5 de octubre".
        val said = figuresOf(answer).map { it.trimStart('0') }
        val saidDigits = figuresSaidIn(answer) + figuresSaidIn(asked)

        val facts = factsOf(text = conclusion).filter { fact ->
            val isBacked = digitsOf(fact = fact) in backed
            isBacked && !isSaid(fact, said, saidDigits)
        }

        // Tasks are words: an answer in another language than its conclusion translates them, and would be written
        // again for nothing.
        val isAlike = isSameLanguage(conclusion, answer)
        val tasks = if (isAlike) tasksLost(conclusion, found, answer, asked) else emptyList()

        return (facts + tasks).distinct()
    }

    /**
     * The words of [conclusion] with a capital inside a sentence that [found] writes as well and [answer] does not,
     * which may be names: a vendor, Stone & Co, is not left out of the answer. One the request [asked] says is no loss.
     */
    fun capitalsLost(
        conclusion: String,
        found: List<Found>,
        answer: String,
        asked: String
    ): List<String> {
        if (!isSameLanguage(conclusion, answer)) return emptyList()

        val backed = Found.textsOf(found).joinToString("\n")
        val said = answer.lowercase()

        val named = wordsSaidIn(asked)

        return CAPITAL
            .findAll(input = conclusion)
            .map { it.value }
            .filter { word ->
                val isSaid = word.lowercase() in said || word.lowercase() in named
                word in backed && !isSaid
            }.distinct()
            .toList()
    }

    /** Whether [text] writes each word of [name] itself: "Luis" is no proof of "Luisa", nor she of him. */
    fun isNameIn(name: String, text: String): Boolean = TextFolder.missingIn(text, name).isEmpty()

    /**
     * The notes read or searched up, of [found], that [conclusion] tells of and [answer] does not name, the date of a
     * name aside.
     */
    fun notesLost(conclusion: String, found: List<Found>, answer: String): List<String> {
        val concluded = told(conclusion)

        // A note may be told of from the search that found it, never read.
        return found
            .flatMap { it.result.notes }
            .map { it.replace(NAME_DATE, "") }
            .filter { it.length >= MIN_NAME }
            .distinct()
            .filter { name ->
                WholeWord.isIn(concluded, name) && !WholeWord.isIn(answer, name)
            }
    }

    /** Whether [written] writes every date and figure [answer] does. */
    fun isFigured(answer: String, written: String): Boolean {
        val digits = digitsOf(factsOf(written))
        val values = FigureValues.allIn(written)

        // The same amount may be written another way: 2.5 of a note's "2 1/2".
        return factsOf(text = answer).all { fact ->
            val value = FigureValues.valueOf(fact)
            digitsOf(fact = fact) in digits || (value != null && values.any { FigureValues.isSame(it, value) })
        }
    }

    // The tasks of a note read that the answer tells of, the conclusion says every word of and the answer none. A
    // note the answer leaves out keeps its tasks out, or written again they land under another note. One the request
    // says every word of is no loss.
    private fun tasksLost(
        conclusion: String,
        found: List<Found>,
        answer: String,
        asked: String
    ): List<String> {
        val told = conclusion.lowercase()
        val said = answer.lowercase()
        val named = wordsSaidIn(asked)

        return found
            .filter { it.isOf(ReadTool.NAME) }
            .flatMap(transform = ::tasksOf)
            .distinct()
            .filter { (task, note) ->
                val words = wordsOf(task)
                val isTold = words.isNotEmpty() && words.all { it in told }
                val isNoteSaid = nameKeyOf(note) in nameKeyOf(told(said))

                isTold &&
                    isNoteSaid &&
                    !named.containsAll(words) &&
                    words.none { it in said }
            }.map { (task, note) -> "$task (a task of $note)" }
    }

    // The answer past its links: Kickoff's "[[Notekea launch]] tracks it" tells nothing of Notekea launch (20y).
    private fun told(answer: String): String = answer.replace(
        MarkdownPatterns.WIKI_LINK,
        ""
    )

    // The tasks of one note read, each with its name.
    private fun tasksOf(read: Found): List<Pair<String, String>> = read
        .text
        .lines()
        .map(LineMarks::of)
        .filter { it.isCheckbox && it.text.isNotBlank() }
        .flatMap { task -> read.result.notes.map { task.text.trim() to it } }

    // A task's own words of four letters or more, past whose it is ("Ana: draft the announcement").
    private fun wordsOf(task: String): List<String> = WORD
        .findAll(input = task.substringAfter(": ").lowercase())
        .map { it.value }
        .toList()

    // At least a third of the conclusion's own words, four letters or more, said in the answer.
    private fun isSameLanguage(conclusion: String, answer: String): Boolean {
        val told = WORD
            .findAll(input = conclusion.lowercase())
            .map { it.value }
            .toSet()

        val said = answer.lowercase()
        return told.isNotEmpty() && told.count { it in said } * SHARE_OF >= told.size
    }

    // A figure said with the same digits, or a date said whole or as its day ("30 de octubre" for 2026-10-30): the
    // answer is in the person's language, its dates in its words.
    private fun isSaid(fact: String, said: List<String>, saidDigits: Set<String>): Boolean {
        val day = DATE
            .matchEntire(fact)
            ?.groupValues
            ?.last()
            ?.trimStart('0')

        val isDay = day != null && day in said
        return digitsOf(fact = fact) in saidDigits || isDay
    }

    private fun figuresOf(text: String): List<String> = FACT
        .findAll(input = text)
        .map { it.value }
        .toList()

    // The digits of the figures [text] writes, and of the year, month and day of its whole dates: 2026-11-15 says the
    // 2026 of "in November 2026".
    private fun figuresSaidIn(text: String): Set<String> {
        val figures = figuresOf(text)
        val parts = figures.mapNotNull { DATE.matchEntire(it) }.flatMap { it.groupValues.drop(1) }
        return digitsOf(figures + parts)
    }

    // Each word of [text] whole: "mañana" says no Ana.
    private fun wordsSaidIn(text: String): Set<String> = SAID
        .findAll(input = text.lowercase())
        .map { it.value }
        .toSet()

    // A date written whole (2026-10-30), or a figure of two digits or more (450, 2000, 9:30), each as a whole token:
    // one digit alone is a list's number or a count said in words as often.
    private fun factsOf(text: String): List<String> = figuresOf(text).filter { fact ->
        fact.count { it.isDigit() } >= MIN_DIGITS
    }

    private fun digitsOf(fact: String): String = fact.filter { it.isDigit() }

    private fun digitsOf(facts: List<String>): Set<String> = facts.mapTo(HashSet()) { digitsOf(it) }

    private val FACT = Regex("(?<![\\w.,:])(${CalendarDate.ISO_PATTERN}|\\d+(?:[.,:]\\d+)*+)(?![\\d-]|[.,:]\\d)")

    private val DATE = Regex("(\\d{4})-(\\d{2})-(\\d{2})")

    // A word of three letters or more begun with a capital after a word begun with a small letter: never a sentence's
    // first word nor a heading's. It only says when the names are worth asking for, as German gives every noun one.
    private val CAPITAL = Regex("(?<=\\p{Ll}\\p{L}{0,40} )\\p{Lu}\\p{L}{2,}")
    private val NAME_DATE = Regex("^${CalendarDate.ISO_PATTERN}\\s*")
    private const val MIN_NAME = 3
    private const val MIN_DIGITS = 2
    private const val SHARE_OF = 3

    private val WORD = Regex("\\p{L}{4,}")
    private val SAID = Regex("\\p{L}+")
}
