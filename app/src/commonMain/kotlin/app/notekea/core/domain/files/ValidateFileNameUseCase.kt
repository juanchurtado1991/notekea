package app.notekea.core.domain.files

import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * Whether a name is valid on every supported system: not empty, not `.`/`..`, at most [MAX_NAME_BYTES] bytes, and
 * without the characters Windows forbids.
 */
class ValidateFileNameUseCase {
    operator fun invoke(name: String): Boolean {
        val isReserved =
            name.isEmpty() ||
                name == CURRENT_FOLDER ||
                name == PARENT_FOLDER

        val isTooLong = name.encodeToByteArray().size > MAX_NAME_BYTES

        // Names Windows keeps for devices whatever their extension ("CON.md"), or cannot end with, and control
        // characters: a note named so on another system could not be synced there.
        val stem = name.substringBefore('.').trimEnd().uppercase()

        val isDevice =
            stem in WINDOWS_DEVICES ||
                name.endsWith(".") ||
                name.endsWith(" ") ||
                name.any { it < ' ' }

        return !isReserved &&
            !isTooLong &&
            !isDevice &&
            name.none { it in FORBIDDEN_CHARACTERS }
    }

    companion object {
        private const val CURRENT_FOLDER = "."

        private val WINDOWS_DEVICES = setOf("CON", "PRN", "AUX", "NUL") +
            (1..9).flatMap { listOf("COM$it", "LPT$it") }

        const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"

        /**
         * What a note name made from a title leaves out: [FORBIDDEN_CHARACTERS] and what a wiki link cannot hold, so
         * every link reaches it.
         */
        val NOTE_NAME_BREAKERS = Regex(
            (FORBIDDEN_CHARACTERS + MarkdownPatterns.LINK_NAME_BREAKERS)
                .toSet()
                .joinToString("", "[", "]") { "\\$it" }
        )

        private const val MAX_NAME_BYTES = 255
        private const val PARENT_FOLDER = ".."
    }
}
