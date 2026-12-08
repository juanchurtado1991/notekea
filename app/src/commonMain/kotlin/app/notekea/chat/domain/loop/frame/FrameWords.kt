package app.notekea.chat.domain.loop.frame

import app.notekea.core.notes.domain.TextFolder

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
        }
        .map { TextFolder.fold(text = it) }
        .toSet()

    /**
     * [text] without the word for a note itself, in the app's two languages, unless one of [names] is that word ("my
     * Notes"): "that note" found "Related notes" by its name (the user suite of 2026-12-08). Other words are kept.
     */
    fun withoutNoteWord(text: String, names: Collection<String>): String {
        val isNamed = names.any { name ->
            NOTE_WORDS.any {
                isSame(
                    one = it,
                    other = TextFolder.fold(text = name)
                )
            }
        }

        if (isNamed) return text

        return WORD
            .replace(input = text) { match ->
                val word = TextFolder.fold(text = match.value)
                if (NOTE_WORDS.any { isSame(one = it, other = word) }) "" else match.value
            }
            .replace(regex = SPACES, replacement = " ")
            .trim()
    }

    /** The words of three letters [text] writes in any case: one names a note only as a word of its path, "lab". */
    fun shortOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { it.length == NAME }
        .map { TextFolder.fold(text = it) }
        .toSet()

    /** The words [text] joins with hyphens, whole and folded: "e-bike" is no "bike". */
    fun compoundsOf(text: String): Set<String> = CODE
        .findAll(input = text)
        .map { TextFolder.fold(text = it.value) }
        .filter { word ->
            '-' in word && word.all { it.isLetter() || it == '-' }
        }
        .toSet()

    /** The full names [text] writes: two words or more in a row, each with a capital ("Isabella Cruz"), folded. */
    fun fullNamesOf(text: String): List<List<String>> = FULL_NAME
        .findAll(input = text)
        .map { name ->
            WORD
                .findAll(input = name.value)
                .map { TextFolder.fold(text = it.value) }
                .toList()
        }
        .toList()

    /** The names [text] writes: its words of three letters or more with a capital, and its numbers and codes whole. */
    fun namesOf(text: String): Set<String> = writtenNamesOf(text = text)
        .map { TextFolder.fold(text = it) }
        .toSet()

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

        val initials = words.filter { isInitials(word = it) }

        return (capitalized + writtenCodesOf(text = text) + initials).distinct()
    }

    /** The initials [text] writes, two capitals: "JM" names Bed 3 JM and Bed 7 JM, a word of no other length. */
    fun initialsOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { isInitials(word = it) }
        .map { TextFolder.fold(text = it) }
        .toSet()

    /** The numbers and codes [text] writes, each whole: "11:00" is not "09:00", nor "2026-038" another of 2026. */
    fun codesOf(text: String): Set<String> = writtenCodesOf(text = text)
        .map { TextFolder.fold(text = it) }
        .toSet()

    private fun writtenCodesOf(text: String): List<String> = CODE
        .findAll(input = text)
        .map { it.value }
        .filter { code ->
            code.any { it.isDigit() }
        }
        .toList()

    private fun isInitials(word: String): Boolean =
        word.length == INITIALS && word.all { it.isUpperCase() }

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
        if (!isAlike(one = one, other = other)) return false
        val (shorter, longer) = if (one.length <= other.length) one to other else other to one
        return longer == shorter || longer.removePrefix(prefix = shorter) in ENDINGS
    }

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
                longer.startsWith(prefix = shorter)

        return isLong || (shorter.length >= NAME && isPlural)
    }

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private val FULL_NAME = Regex(pattern = "\\p{Lu}\\p{L}{2,}(?:\\s+\\p{Lu}\\p{L}{2,})+")
    private val CODE = Regex(pattern = "[\\p{L}\\p{N}]+(?:[-:./,][\\p{L}\\p{N}]+)*")
    private val NUMBER = Regex(pattern = "(?<![\\p{L}\\p{N}])\\p{N}+(?![\\p{L}\\p{N}])")

    private val NOTE_WORDS = setOf("note", "nota")
    private val SPACES = Regex(pattern = "\\s+")

    private const val LONG = 4
    private const val NAME = 3
    private const val INITIALS = 2
    private const val INFLECTION = 2
    private val ENDINGS = setOf("s", "es", "d", "ed", "r", "er")
}
