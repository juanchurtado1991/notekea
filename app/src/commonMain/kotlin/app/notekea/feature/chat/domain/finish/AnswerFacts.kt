package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.WholeWord
import app.notekea.core.common.figures.FigureValues
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.turn.Found

internal object AnswerFacts {
    fun lost(
        conclusion: String,
        found: List<Found>,
        answer: String,
        asked: String
    ): List<String> {
        val told = Found.textsOf(found).joinToString("\n")
        val backed = digitsOf(factsOf(told))

        val said = figuresOf(answer).map { it.trimStart('0') }
        val saidDigits = figuresSaidIn(answer) + figuresSaidIn(asked)

        val facts = factsOf(text = conclusion).filter { fact ->
            val isBacked = digitsOf(fact = fact) in backed
            isBacked && !isSaid(fact, said, saidDigits)
        }

        val isAlike = isSameLanguage(conclusion, answer)
        val tasks = if (isAlike) tasksLost(conclusion, found, answer, asked) else emptyList()

        return (facts + tasks).distinct()
    }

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

    fun isNameIn(name: String, text: String): Boolean = TextFolder.missingIn(text, name).isEmpty()

    fun notesLost(conclusion: String, found: List<Found>, answer: String): List<String> {
        val concluded = told(conclusion)

        return found
            .flatMap { it.result.notes }
            .map { it.replace(NAME_DATE, "") }
            .filter { it.length >= MIN_NAME }
            .distinct()
            .filter { name ->
                WholeWord.isIn(concluded, name) && !WholeWord.isIn(answer, name)
            }
    }

    fun isFigured(answer: String, written: String): Boolean {
        val digits = digitsOf(factsOf(written))
        val values = FigureValues.allIn(written)

        return factsOf(text = answer).all { fact ->
            val value = FigureValues.valueOf(fact)
            digitsOf(fact = fact) in digits || (value != null && values.any { FigureValues.isSame(it, value) })
        }
    }

    // A note the answer leaves out keeps its tasks out, or a rewrite would list them under another note.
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

    // Links are removed: "[[Notekea launch]] tracks it" tells nothing about that note.
    private fun told(answer: String): String = answer.replace(MarkdownPatterns.WIKI_LINK, "")

    private fun tasksOf(read: Found): List<Pair<String, String>> = read
        .text
        .lines()
        .map(LineMarks::of)
        .filter { it.isCheckbox && it.text.isNotBlank() }
        .flatMap { task -> read.result.notes.map { task.text.trim() to it } }

    private fun wordsOf(task: String): List<String> = WORD
        .findAll(input = task.substringAfter(": ").lowercase())
        .map { it.value }
        .toList()

    // Same language means at least a third of the conclusion's words of four or more letters are in the answer.
    private fun isSameLanguage(conclusion: String, answer: String): Boolean {
        val told = WORD
            .findAll(input = conclusion.lowercase())
            .map { it.value }
            .toSet()

        val said = answer.lowercase()
        return told.isNotEmpty() && told.count { it in said } * SHARE_OF >= told.size
    }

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

    private fun figuresSaidIn(text: String): Set<String> {
        val figures = figuresOf(text)
        val parts = figures.mapNotNull { DATE.matchEntire(it) }.flatMap { it.groupValues.drop(1) }
        return digitsOf(figures + parts)
    }

    private fun wordsSaidIn(text: String): Set<String> = SAID
        .findAll(input = text.lowercase())
        .map { it.value }
        .toSet()

    private fun factsOf(text: String): List<String> = figuresOf(text).filter { fact ->
        fact.count { it.isDigit() } >= MIN_DIGITS
    }

    private fun digitsOf(fact: String): String = fact.filter { it.isDigit() }

    private fun digitsOf(facts: List<String>): Set<String> = facts.mapTo(HashSet()) { digitsOf(it) }

    private val FACT = Regex("(?<![\\w.,:])(${CalendarDate.ISO_PATTERN}|\\d+(?:[.,:]\\d+)*+)(?![\\d-]|[.,:]\\d)")

    private val DATE = Regex("(\\d{4})-(\\d{2})-(\\d{2})")

    // German capitalizes every noun, so this only tells when names are worth asking for.
    private val CAPITAL = Regex("(?<=\\p{Ll}\\p{L}{0,40} )\\p{Lu}\\p{L}{2,}")
    private val NAME_DATE = Regex("^${CalendarDate.ISO_PATTERN}\\s*")
    private const val MIN_NAME = 3
    private const val MIN_DIGITS = 2
    private const val SHARE_OF = 3

    private val WORD = Regex("\\p{L}{4,}")
    private val SAID = Regex("\\p{L}+")
}
