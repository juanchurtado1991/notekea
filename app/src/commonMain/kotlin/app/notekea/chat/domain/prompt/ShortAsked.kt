package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.plan.PastedText
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether a task says how short its answer must be, or what alone it gives. "solo dime si o no: la cocina ya está
 * terminada?" was concluded "No." and written in 33 words, with the budget (practice 9, 2026-12-16).
 */
internal object ShortAsked {
    private const val PIECES = "(words?|palabras?|sentences?|frases?|oracion(es)?|lines?|lineas?)"

    private const val NUMBER =
        "(one|a|two|three|four|five|six|seven|eight|nine|ten|a few|few|una?|dos|tres|cuatro|" +
            "cinco|seis|siete|ocho|nueve|diez|unas pocas|pocas|\\d{1,2})"

    private const val BOUND =
        "(max|maximum|at most|no more than|up to|maximo|como maximo|como mucho|no mas de)"

    private const val BRIEF = "briefly|brevemente|tl;?dr|short answer|respuesta corta"
    private val IS_BRIEF = Regex(pattern = "\\b($BRIEF)\\b")

    // A labelled word list, accents folded: a length in words, a sentence or a line, a yes or no, or "just the name".
    private val ASKED = Regex(
        pattern = "\\b(yes or no|si o no|" +
            "(in|en|with|con|use|usa) ((just|only|solo) )?" +
            "($BOUND )?$NUMBER ((short|single|sola) )?$PIECES|" +
            "$BOUND $NUMBER $PIECES|$NUMBER $PIECES $BOUND|(una sola|a single|one short) $PIECES|" +
            "(?<!not )(?<!no )(just|only|solo|solamente) " +
            "(the (name|number|date|total|title)s?|el (nombre|numero|total|titulo)|la fecha|dime|tell me|say)|" +
            "(name|number|date|nombre|numero|fecha) (only|nada mas)|" +
            "$BRIEF)\\b"
    )

    private const val RULE =
        "\n\nThe task says how short the answer is, or what alone it gives: write that and nothing beside " +
            "it, with no note named, no reason and no other figure unless the task asks for them."

    private const val BRIEF_RULE =
        "\n\nThe task asks for a short answer: write what matters most in two sentences at most, with no list; " +
            "a list the task asks for is given whole, each item as short as it can be."

    fun isIn(task: String): Boolean = ASKED.containsMatchIn(input = foldedOf(task = task))

    /** Said at the end of what [task]'s answer is written from, when it asks it short; empty when it does not. */
    fun ruleOf(task: String): String = when {
        IS_BRIEF.containsMatchIn(input = foldedOf(task = task)) -> BRIEF_RULE
        isIn(task = task) -> RULE
        else -> ""
    }

    private fun foldedOf(task: String): String {
        val newest = PastedText.wordsOf(
            request = task.substringAfterLast(delimiter = PastedText.GOES_ON)
        )

        return TextFolder.fold(text = newest).lowercase()
    }
}
