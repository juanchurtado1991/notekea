package app.notekea.chat.domain.plan

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.WritePrompt

/**
 * What a note written from notes holds that the notes do not, which the request asked for, set apart under a heading
 * (the developer's choice, 2026-12-09: "crea una nota con la receta de arepas de queso" had no cheese).
 */
internal object GeneralPart {
    private const val MARK = WritePrompt.GENERAL_MARK

    /** [text] cut at [MARK]: what the notes back, and what they do not, null when there is none. */
    fun split(text: String): Pair<String, String?> {
        val at = text.indexOf(string = MARK)
        if (at < 0) return text to null

        val general = text
            .substring(startIndex = at + MARK.length)
            .trim()
            .takeIf { it.isNotEmpty() }

        return text.substring(startIndex = 0, endIndex = at).trimEnd() to general
    }

    /** [general] under its heading, in the language of [request], to follow the part from the notes. */
    fun headed(general: String, request: String): String {
        val heading = if (SpokenLanguage.of(text = request) == SPANISH) SPANISH_HEADING else HEADING
        return "\n\n## $heading\n\n$general"
    }

    private const val SPANISH = "Spanish"
    private const val HEADING = "Not from your notes"
    private const val SPANISH_HEADING = "No viene de tus notas"
}
