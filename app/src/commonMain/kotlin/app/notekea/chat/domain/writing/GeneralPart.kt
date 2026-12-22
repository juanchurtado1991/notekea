package app.notekea.chat.domain.writing

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.notes.domain.TextFolder

/** What a note written from notes holds that the notes do not but the request asked for, set apart under a heading. */
internal object GeneralPart {
    // The mark as the model writes it, a sign more or less, so "@general@@" is not left in a note.
    private val MARK = Regex("@+${WritePrompt.GENERAL_MARK.trim('@')}@+")

    /**
     * [text] cut at [MARK] into what the notes back and what they do not (null when none), every mark removed. A note
     * of general knowledge alone is all checked against the notes.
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
     * Whether [general] covers what [request] asks and the notes lack: a request word that neither the [sources] nor
     * the part from them ([backed]) write, and [general] does.
     */
    fun isAsked(general: String, backed: String, request: String, sources: List<String>): Boolean {
        val held = wordsOf(sources.joinToString(separator = " ") + " " + backed)

        val lacked = wordsOf(text = request).filterNot { word ->
            held.any { isSame(it, word) }
        }

        val written = wordsOf(general)

        return lacked.any { word ->
            written.any { isSame(it, word) }
        }
    }

    // One word, or its plural: "queso" and "quesos".
    private fun isSame(one: String, other: String): Boolean {
        val (short, long) = if (one.length <= other.length) one to other else other to one
        return long.startsWith(short) && long.length - short.length <= PLURAL_LETTERS
    }

    private fun wordsOf(text: String): Set<String> = TextFolder.words(text, MIN_LETTERS, false).toSet()

    private const val MIN_LETTERS = 4
    private const val PLURAL_LETTERS = 2

    /** [general] under its heading, in the language of [request], to follow the part from the notes. */
    fun headed(general: String, request: String): String {
        val heading = HEADINGS[SpokenLanguage.of(request)] ?: HEADING
        return "\n\n## $heading\n\n$general"
    }

    private const val HEADING = "Not from your notes"

    private val HEADINGS = mapOf(
        "Spanish" to "No viene de tus notas",
        "French" to "Ne vient pas de vos notes",
        "Portuguese" to "Não vem das suas notas"
    )
}
