package app.notekea.chat.domain.frame

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.WholeWord
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The words the frame's candidates are matched by (`FrameCandidates`): letters and digits, accents folded, of four
 * letters or more, or of three when written with a capital (a name: Ana, Leo). Two words are the same word when one
 * starts the other, two letters longer at most, and the shorter has four letters or more: "cita" and "citas".
 */
internal object FrameWords {
    fun of(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter {
            it.length >= LONG || (it.length >= NAME && it.first().isUpperCase())
        }.map { TextFolder.fold(it) }
        .toSet()

    /** Every word of [text], however short, with its codes and the words it joins whole; no "s" of "Ana's". */
    fun everyOf(text: String): Set<String> = EVERY_WORD
        .findAll(input = text)
        .map { TextFolder.fold(it.value) }
        .toSet() + compoundsOf(text) + codesOf(text)

    /** The words of [text] that may tell a thing: the long ones and names, initials, joined words and codes. */
    fun tellingOf(text: String): Set<String> = of(text) + initialsOf(text) + compoundsOf(text) + codesOf(text)

    /** [text] without the word for a note itself, in the app's two languages ("that note" is "that"). */
    fun withoutNoteWord(text: String): String = WORD
        .replace(input = text) { match ->
            val word = TextFolder.fold(match.value)
            if (holds(NOTE_WORDS, word)) "" else match.value
        }.replace(StringPatterns.WHITESPACE, " ")
        .trim()

    /** The words of three letters [text] writes in any case: one names a note only as a word of its path, "lab". */
    fun shortOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { it.length == NAME }
        .map { TextFolder.fold(it) }
        .toSet()

    /** Whether the notes at [one] and [other] share their name: Home/Budget and Work/Budget. */
    fun isNamesake(one: RelativePath, other: RelativePath): Boolean =
        nameKeyOf(one.nameWithoutExtension) == nameKeyOf(other.nameWithoutExtension)

    /** The words [text] joins with hyphens, whole and folded: "e-bike" is no "bike". */
    fun compoundsOf(text: String): Set<String> = CODE
        .findAll(input = text)
        .map { TextFolder.fold(it.value) }
        .filter { word ->
            '-' in word && word.all { it.isLetter() || it == '-' }
        }.toSet()

    /** The names [text] writes: its words of three letters or more with a capital, and its numbers and codes whole. */
    fun namesOf(text: String): Set<String> = writtenNamesOf(text = text)
        .map { TextFolder.fold(it) }
        .toSet()

    /** The words [text] writes without a capital. */
    fun smallOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { it.first().isLowerCase() }
        .map { TextFolder.fold(it) }
        .toSet()

    /** The names of a request, [text]: [namesOf], but for the first word of a sentence, as any is written so there. */
    fun namesSaidIn(text: String): Set<String> = namesOf(withoutOpeners(text))

    /** [text] without the first word of each sentence, a code but for: "Mark the invoice as paid" names no Mark. */
    fun withoutOpeners(text: String): String = OPENER.replace(text, " ")

    /**
     * The names [text] writes, as [namesOf] finds them, with their capitals: a text made of them reads again as names,
     * "Tom" and "IBM" too, which folded are no words of four letters.
     */
    fun writtenNamesOf(text: String): List<String> {
        val words = WORD
            .findAll(input = text)
            .map { it.value }
            .toList()

        val capitalized = words.filter {
            it.length >= NAME && it.first().isUpperCase()
        }

        val initials = words.filter { isInitials(it) }

        return (capitalized + writtenCodesOf(text) + initials).distinct()
    }

    /** The initials [text] writes, two capitals: "JM" names Bed 3 JM and Bed 7 JM, a word of no other length. */
    fun initialsOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { isInitials(it) }
        .map { TextFolder.fold(it) }
        .toSet()

    /** The numbers and codes [text] writes, each whole: "11:00" is not "09:00", nor "2026-038" another of 2026. */
    fun codesOf(text: String): Set<String> = writtenCodesOf(text = text)
        .map { TextFolder.fold(it) }
        .toSet()

    private fun writtenCodesOf(text: String): List<String> = CODE
        .findAll(input = text)
        .map { it.value }
        .filter { code ->
            code.any { it.isDigit() }
        }.toList()

    private fun isInitials(word: String): Boolean = word.length == INITIALS && word.all { it.isUpperCase() }

    /** The numbers [text] writes, as written: a number names a note only exactly, "47" is no "470". */
    fun numbersOf(text: String): Set<String> = NUMBER
        .findAll(input = text)
        .map { it.value }
        .toSet()

    /**
     * Whether [one] and [other] are the same word: [isAlike], by an ending of number, tense or doer only. "plan" is
     * no "planta".
     */
    fun isSame(one: String, other: String): Boolean {
        if (!isAlike(one, other)) return false
        val (shorter, longer) = if (one.length <= other.length) one to other else other to one
        return longer == shorter || longer.removePrefix(prefix = shorter) in ENDINGS
    }

    /** Whether one of [words] is the same word as [word]. */
    fun holds(words: Collection<String>, word: String): Boolean = words.any { isSame(it, word) }

    /**
     * Whether one of [one] and [other] starts the other, two letters longer at most: the tools' looser match, as the
     * notes on a topic and the lines a tally counts are found by it.
     */
    fun isAlike(one: String, other: String): Boolean {
        if (one == other) return true

        // A number names only itself: "1044" is no "104412", as [numbersOf] says.
        val isNumbers = one.all { it.isDigit() } && other.all { it.isDigit() }
        if (isNumbers) return false

        val (shorter, longer) = if (one.length <= other.length) one to other else other to one

        // An inflection, not another word: "call" is no "callouts".
        val isInflection = longer.length - shorter.length <= INFLECTION

        // A word of three letters is the same only as its plural: "the Fraser job" is in Jobs, and "car" no "card".
        val isPlural = longer == "${shorter}s" || longer == "${shorter}es"

        val isLong =
            shorter.length >= LONG &&
                isInflection &&
                longer.startsWith(shorter)

        return isLong || (shorter.length >= NAME && isPlural)
    }

    private val WORD = Regex("[\\p{L}\\p{N}]+")
    private val EVERY_WORD = Regex("(?<!['’])[\\p{L}\\p{N}]+|[\\p{L}\\p{N}]{2,}")
    private val CODE = Regex("[\\p{L}\\p{N}]+(?:[-:./,][\\p{L}\\p{N}]+)*+")
    private val OPENER = Regex("(?:^|[.!?:;\\n])[\\s\\p{P}]*\\p{L}\\p{Ll}*(?![\\p{L}\\p{N}-])")
    private val NUMBER = Regex("${WholeWord.START}\\p{N}+${WholeWord.END}")

    // Words, as a note may be called "Notes": only what the word means tells "that note" from a name.
    private val NOTE_WORDS = setOf("note", "nota")

    private const val LONG = 4
    private const val NAME = 3
    private const val INITIALS = 2
    private const val INFLECTION = 2

    // Endings, no words: they only let "recipes" name Recipe, and a language without them matches the word whole.
    private val ENDINGS = setOf("s", "es", "d", "ed", "r", "er")
}
