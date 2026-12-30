package app.notekea.feature.chat.domain.writing

import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.language.NoteHeadings
import app.notekea.feature.chat.domain.prompt.WritePrompt

internal object GeneralPart {
    // The mark as the model writes it, a sign more or less.
    private val MARK = Regex("@+${WritePrompt.GENERAL_MARK.trim('@')}@+")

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

    private fun isSame(one: String, other: String): Boolean {
        val (short, long) = if (one.length <= other.length) one to other else other to one
        return long.startsWith(short) && long.length - short.length <= PLURAL_LETTERS
    }

    private fun wordsOf(text: String): Set<String> = TextFolder.words(text, MIN_LETTERS, false).toSet()

    private const val MIN_LETTERS = 4
    private const val PLURAL_LETTERS = 2

    fun headed(general: String, request: String): String = "\n\n## ${NoteHeadings.notFromNotes(request)}\n\n$general"
}
