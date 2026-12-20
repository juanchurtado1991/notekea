package app.notekea.chat.domain.finish

import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * The dates, figures and names an answer lost: written in the loop's conclusion and in what was found, missing from
 * the answer written from them. Figures are compared by their digits (1,550 and 1.550 are one), a date by its day
 * as well; a name is a word written with a capital inside a sentence ("Stone" of "the vendor Stone & Co").
 */
internal object AnswerFacts {
    /**
     * The dates and figures of [conclusion] that [found] writes as well and [answer] does not. A name the [task] says
     * is no loss: asked about "the Lisbon trip", an answer without "Lisbon" is not written again.
     */
    fun lost(
        conclusion: String,
        found: List<String>,
        answer: String,
        task: String = ""
    ): List<String> {
        val backed = digitsOf(facts = factsOf(text = found.joinToString(separator = "\n")))

        val written = FACT
            .findAll(input = answer)
            .map { it.value }
            .toList()

        // Every number the answer writes, one digit too and its zeros trimmed, for a day: "5 de octubre".
        val said = written.map { it.trimStart('0') }
        val saidDigits = digitsOf(facts = written)

        val facts = factsOf(text = conclusion).filter { fact ->
            val isBacked = digitsOf(fact = fact) in backed
            isBacked && !isSaid(fact = fact, said = said, saidDigits = saidDigits)
        }

        // Names and tasks are words: an answer in another language than its conclusion translates them, and would
        // be written again for nothing.
        val isAlike = isSameLanguage(conclusion = conclusion, answer = answer)
        if (!isAlike) return facts.distinct()

        val names = namesLost(conclusion = conclusion, found = found, answer = answer, task = task)
        val tasks = tasksLost(conclusion = conclusion, found = found, answer = answer)

        return (facts + names + tasks).distinct()
    }

    // The names a search's reply lists, an item each ("- Budget 2026: …"): the words before the item's first ": ".
    private fun hitsOf(entry: String): List<String> = entry.lines().mapNotNull { line ->
        LineMarks
            .of(line = line)
            .bulletText
            ?.takeIf {
                HIT_END in it
            }
            ?.substringBefore(delimiter = HIT_END)
            ?.takeIf {
                NAME_END !in it
            }
    }

    /**
     * The notes read or searched up, of [found], that [conclusion] tells of and [answer] does not name, the date of a
     * name aside.
     */
    fun notesLost(conclusion: String, found: List<String>, answer: String): List<String> {
        val concluded = told(answer = conclusion)

        // A note may be told of from the search that found it, never read.
        return found
            .flatMap { entry ->
                if (entry.startsWith(prefix = "search ")) {
                    hitsOf(entry = entry)
                } else {
                    READ
                        .findAll(input = entry)
                        .map {
                            it.groupValues[1]
                        }
                        .toList()
                }
            }
            .map { it.replace(regex = NAME_DATE, replacement = "") }
            .filter { it.length >= MIN_NAME }
            .distinct()
            .filter { name ->
                isNamed(name = name, text = concluded) && !isNamed(name = name, text = answer)
            }
    }

    // Whether [text] writes [name] whole: "mañana" says no Ana.
    private fun isNamed(name: String, text: String): Boolean = Regex(
        pattern = "(?<![\\p{L}\\p{N}])${Regex.escape(literal = name)}(?![\\p{L}\\p{N}])",
        option = RegexOption.IGNORE_CASE
    ).containsMatchIn(input = text)

    /** Whether [sources] write every name, date and figure [answer] does. */
    fun isBacked(answer: String, sources: List<String>): Boolean {
        val written = sources.joinToString(separator = "\n").lowercase()
        val digits = digitsOf(facts = factsOf(text = written))
        val names = NAME.findAll(input = answer).map { it.groupValues[1].lowercase() }

        return names.all { it in written } &&
            factsOf(text = answer).all { digitsOf(fact = it) in digits }
    }

    // The names the conclusion writes and the found text backs, missing from the answer: a vendor the conclusion
    // names, such as Stone & Co, is not left out of the answer.
    private fun namesLost(
        conclusion: String,
        found: List<String>,
        answer: String,
        task: String
    ): List<String> {
        val backed = found.joinToString(separator = "\n")
        val said = answer.lowercase()

        // The newest message's own words, each whole: "mañana" says no Ana.
        val newest = task.substringAfterLast(delimiter = PastedText.GOES_ON)

        val asked = ASKED
            .findAll(input = PastedText.wordsOf(request = newest).lowercase())
            .map { it.value }
            .toSet()

        return NAME
            .findAll(input = conclusion)
            .map { match ->
                match.groupValues[1]
            }
            .filter { name ->
                val isBacked = name in backed
                val isSaid = name.lowercase() in said || name.lowercase() in asked
                isBacked && !isSaid
            }
            .toList()
    }

    // The tasks of a note read that the answer tells of, the conclusion says every word of and the answer none. A
    // note the answer leaves out keeps its tasks out, or written again they land under another note.
    private fun tasksLost(conclusion: String, found: List<String>, answer: String): List<String> {
        val told = conclusion.lowercase()
        val said = answer.lowercase()

        return found
            .flatMap(transform = ::tasksOf)
            .distinct()
            .filter { (task, note) ->
                val words = wordsOf(task = task)
                val isTold = words.isNotEmpty() && words.all { it in told }
                val isNoteSaid = note != null && note.lowercase() in told(answer = said)

                isTold &&
                    isNoteSaid &&
                    words.none { it in said }
            }
            .map { (task, note) -> "$task (a task of $note)" }
    }

    // The answer past its links: Kickoff's "[[Notekea launch]] tracks it" tells nothing of Notekea launch (20y).
    private fun told(answer: String): String = answer.replace(
        regex = MarkdownPatterns.WIKI_LINK,
        replacement = ""
    )

    // The tasks of one thing found, each with the note read, when it was a note read.
    private fun tasksOf(text: String): List<Pair<String, String?>> {
        val note = READ
            .find(input = text)
            ?.groupValues
            ?.get(1)

        return text
            .lines()
            .map(LineMarks::of)
            .filter {
                it.isCheckbox && it.text.isNotBlank()
            }
            .map {
                it.text.trim() to note
            }
    }

    // A task's own words of four letters or more, past whose it is ("Ana: draft the announcement").
    private fun wordsOf(task: String): List<String> = WORD
        .findAll(input = task.substringAfter(delimiter = ": ").lowercase())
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
            .matchEntire(input = fact)
            ?.groupValues
            ?.get(1)
            ?.trimStart('0')

        val isDay = day != null && day in said
        return digitsOf(fact = fact) in saidDigits || isDay
    }

    // A date written whole (2026-10-30), or a figure of two digits or more (450, 2000, 9:30), each as a whole token:
    // one digit alone is a list's number or a count said in words as often.
    private fun factsOf(text: String): List<String> = FACT
        .findAll(input = text)
        .map { it.value }
        .filter { fact ->
            fact.count { it.isDigit() } >= MIN_DIGITS
        }
        .toList()

    private fun digitsOf(fact: String): String = fact.filter { it.isDigit() }

    private fun digitsOf(facts: List<String>): Set<String> =
        facts.mapTo(destination = HashSet()) { digitsOf(fact = it) }

    private val FACT =
        Regex(pattern = "(?<![\\w.,:])(\\d{4}-\\d{2}-\\d{2}|\\d+(?:[.,:]\\d+)*)(?![\\d-]|[.,:]\\d)")

    private val DATE = Regex(pattern = "\\d{4}-\\d{2}-(\\d{2})")

    // A word of three letters or more begun with a capital after a word begun with a small letter: a name inside a
    // sentence, never a sentence's first word nor a heading's.
    private val NAME = Regex(pattern = "(?<=\\p{Ll}\\p{L}{0,40} )(\\p{Lu}\\p{L}{2,})")
    private val NAME_DATE = Regex(pattern = "^\\d{4}-\\d{2}-\\d{2}\\s*")
    private const val MIN_NAME = 3
    private const val MIN_DIGITS = 2
    private const val SHARE_OF = 3

    private const val HIT_END = ": "
    private const val NAME_END = ':'
    private val READ = Regex(pattern = "^read \"([^\"]+)\"")
    private val WORD = Regex(pattern = "\\p{L}{4,}")
    private val ASKED = Regex(pattern = "\\p{L}+")
}
