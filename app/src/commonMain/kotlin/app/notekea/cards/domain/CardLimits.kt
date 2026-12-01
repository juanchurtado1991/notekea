package app.notekea.cards.domain

import app.notekea.core.notes.domain.TextFolder

/**
 * The limits a card's answer keeps from its sentence: "300 USD" from "hasta 300 USD cada año" is wrong. A limit is a
 * word of quantity near a figure the answer copies: "drove up to the viewpoint" limits nothing.
 */
internal object CardLimits {
    /** The limits of [sentence], near what [answer] copies from it, that [answer] leaves out. */
    fun droppedIn(answer: String, sentence: String): List<String> {
        val said = wordsOf(text = sentence)
        val answered = wordsOf(text = answer)

        val copied = said.indices.filter {
            said[it] in answered && said[it].any { char -> char.isDigit() }
        }

        val written = " ${answered.joinToString(separator = " ")} "

        return LIMITS
            .filter { limit ->
                // "máximo" kept is "como máximo" kept: a shorter limit inside it counts.
                LIMITS.none { kept ->
                    " $kept " in " $limit " && " $kept " in written
                }
            }
            .filter { limit ->
                startsOf(limit = limit, words = said).any { start -> isNear(start, copied) }
            }
    }

    // Where [limit], of one word or more, starts in [words].
    private fun startsOf(limit: String, words: List<String>): List<Int> {
        val parts = limit.split(' ')

        return words.indices.filter { start ->
            parts.indices.all {
                words.getOrNull(start + it) == parts[it]
            }
        }
    }

    private fun isNear(start: Int, copied: List<Int>): Boolean = copied.any {
        kotlin.math.abs(it - start) <= NEAR
    }

    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .toList()

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+(?:[.,][\\p{N}]+)*")
    private const val NEAR = 3

    // An exception to the rule of no word lists, chosen by the developer (2026-11-30): the words of limit are a closed
    // part of each language, not words of any task. Folded, as the words they meet; "por" limits nothing in "pago por
    // transferencia".
    private val LIMITS = listOf(
        "hasta", "cada", "maximo", "minimo", "al menos", "como maximo", "como minimo", "menos de", "mas de",
        "up to", "each", "every", "per", "at most", "at least", "no more than", "less than", "more than"
    )
}
