package app.notekea.chat.domain.plan

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.notes.domain.TextFolder

/**
 * What a note written from notes holds that the notes do not, which the request asked for, set apart under a heading
 * (the developer's choice, 2026-12-09: "crea una nota con la receta de arepas de queso" had no cheese).
 */
internal object GeneralPart {
    private const val MARK = WritePrompt.GENERAL_MARK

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
     * Whether [general] is about what [request] asks and the [sources] lack: a word of the request, not in them, it
     * writes too ("queso" for cheese arepas). The plot added to a summary nobody asked to extend is not (2026-12-09).
     */
    fun isAsked(general: String, request: String, sources: List<String>): Boolean {
        val held = wordsOf(text = sources.joinToString(separator = " "))
        val lacked = wordsOf(text = request) - held

        return lacked.any {
            it in wordsOf(text = general)
        }
    }

    private fun wordsOf(text: String): Set<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .filter { it.length >= MIN_LETTERS }
        .toSet()

    private val WORD = Regex(pattern = "\\p{L}+")
    private const val MIN_LETTERS = 4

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
