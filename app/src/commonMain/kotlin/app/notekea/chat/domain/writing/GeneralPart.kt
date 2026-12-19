package app.notekea.chat.domain.writing

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.notes.domain.TextFolder

/**
 * What a note written from notes holds that the notes do not, which the request asked for, set apart under a heading
 * (the developer's choice, 2026-12-09: "crea una nota con la receta de arepas de queso" had no cheese).
 */
internal object GeneralPart {
    // The mark as the model writes it, a sign more or less: "@general@@" was left in a note (practice 11, 2026-12-15).
    private val MARK = Regex(pattern = "@+${WritePrompt.GENERAL_MARK.trim('@')}@+")

    /**
     * [text] cut at [MARK]: what the notes back, and what they do not, null when there is none; every mark taken
     * out. A note that would be general knowledge alone is all checked against the notes.
     */
    fun split(text: String): Pair<String, String?> {
        val parts = text.split(MARK)
        val backed = parts.first().trimEnd()

        val general = parts
            .drop(n = 1)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(separator = "\n")
            .takeIf { it.isNotEmpty() }

        val isGeneralAlone = backed.isBlank() && general != null
        return if (isGeneralAlone) general.orEmpty() to null else backed to general
    }

    /**
     * Whether [general] is about what [request] asks and the notes lack: a word of the request that neither the
     * [sources] nor the part from them ([backed]) write, and [general] does ("queso" for cheese arepas).
     */
    fun isAsked(general: String, backed: String, request: String, sources: List<String>): Boolean {
        val held = wordsOf(text = sources.joinToString(separator = " ") + " " + backed)

        val lacked = wordsOf(text = request).filterNot { word ->
            held.any { isSame(it, word) }
        }

        val written = wordsOf(text = general)

        return lacked.any { word ->
            written.any { isSame(it, word) }
        }
    }

    // One word, or its plural: "queso" and "quesos".
    private fun isSame(one: String, other: String): Boolean {
        val (short, long) = if (one.length <= other.length) one to other else other to one
        return long.startsWith(prefix = short) && long.length - short.length <= PLURAL_LETTERS
    }

    private fun wordsOf(text: String): Set<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .filter { it.length >= MIN_LETTERS }
        .toSet()

    private val WORD = Regex(pattern = "\\p{L}+")
    private const val MIN_LETTERS = 4
    private const val PLURAL_LETTERS = 2

    /** [general] under its heading, in the language of [request], to follow the part from the notes. */
    fun headed(general: String, request: String): String {
        val heading = HEADINGS[SpokenLanguage.of(text = request)] ?: HEADING
        return "\n\n## $heading\n\n$general"
    }

    private const val HEADING = "Not from your notes"

    private val HEADINGS = mapOf(
        "Spanish" to "No viene de tus notas",
        "French" to "Ne vient pas de vos notes",
        "Portuguese" to "Não vem das suas notas"
    )
}
