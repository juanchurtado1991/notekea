package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.WholeWord
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.TextFolder

internal object FrameWords {
    fun of(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter {
            it.length >= LONG || (it.length >= NAME && it.first().isUpperCase())
        }.map { TextFolder.fold(it) }
        .toSet()

    fun everyOf(text: String): Set<String> = EVERY_WORD
        .findAll(input = text)
        .map { TextFolder.fold(it.value) }
        .toSet() + compoundsOf(text) + codesOf(text)

    fun asWrittenIn(text: String, word: String): String = (WORD.findAll(input = text) + CODE.findAll(input = text))
        .map { it.value }
        .firstOrNull { TextFolder.fold(it) == word }
        ?: word

    fun tellingOf(text: String): Set<String> = of(text) + initialsOf(text) + compoundsOf(text) + codesOf(text)

    fun shortOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { it.length == NAME }
        .map { TextFolder.fold(it) }
        .toSet()

    fun isNamesake(one: RelativePath, other: RelativePath): Boolean =
        nameKeyOf(one.nameWithoutExtension) == nameKeyOf(other.nameWithoutExtension)

    fun compoundsOf(text: String): Set<String> = CODE
        .findAll(input = text)
        .map { TextFolder.fold(it.value) }
        .filter { word ->
            '-' in word && word.all { it.isLetter() || it == '-' }
        }.toSet()

    fun namesOf(text: String): Set<String> = writtenNamesOf(text = text)
        .map { TextFolder.fold(it) }
        .toSet()

    fun smallOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { it.first().isLowerCase() }
        .map { TextFolder.fold(it) }
        .toSet()

    fun namesSaidIn(text: String): Set<String> = namesOf(withoutOpeners(text))

    fun withoutOpeners(text: String): String = OPENER.replace(text, " ")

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

    fun initialsOf(text: String): Set<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .filter { isInitials(it) }
        .map { TextFolder.fold(it) }
        .toSet()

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

    fun numbersOf(text: String): Set<String> = NUMBER
        .findAll(input = text)
        .map { it.value }
        .toSet()

    fun holds(words: Collection<String>, word: String): Boolean = words.any { isAlike(it, word) }

    /** An inflection heuristic; numbers and codes match only themselves: "1044" is not "104412". */
    fun isAlike(one: String, other: String): Boolean {
        if (one == other) return true

        val (shorter, longer) = if (one.length <= other.length) one to other else other to one
        if (longer.any { it.isDigit() }) return false

        return shorter.length >= LONG &&
            longer.length - shorter.length <= INFLECTION &&
            longer.startsWith(shorter)
    }

    private val WORD = Regex("[\\p{L}\\p{N}]+")
    private val EVERY_WORD = Regex("(?<!['’])[\\p{L}\\p{N}]+|[\\p{L}\\p{N}]{2,}")
    private val CODE = Regex("[\\p{L}\\p{N}]+(?:[-:./,][\\p{L}\\p{N}]+)*+")
    private val OPENER = Regex("(?:^|[.!?:;\\n])[\\s\\p{P}]*\\p{L}\\p{Ll}*(?![\\p{L}\\p{N}-])")
    private val NUMBER = Regex("${WholeWord.START}\\p{N}+${WholeWord.END}")

    private const val LONG = 4
    private const val NAME = 3
    private const val INITIALS = 2
    private const val INFLECTION = 2
}
