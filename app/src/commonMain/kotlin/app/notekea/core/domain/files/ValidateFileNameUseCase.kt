package app.notekea.core.domain.files

import app.notekea.core.domain.markdown.MarkdownPatterns

class ValidateFileNameUseCase {
    operator fun invoke(name: String): Boolean {
        val isReserved =
            name.isEmpty() ||
                name == CURRENT_FOLDER ||
                name == PARENT_FOLDER

        val isTooLong = name.encodeToByteArray().size > MAX_NAME_BYTES

        // Device names Windows reserves ("CON.md"), trailing dots or spaces and control characters would not sync
        // there.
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

        val NOTE_NAME_BREAKERS = Regex(
            (FORBIDDEN_CHARACTERS + MarkdownPatterns.LINK_NAME_BREAKERS)
                .toSet()
                .joinToString("", "[", "]") { "\\$it" }
        )

        private const val MAX_NAME_BYTES = 255
        private const val PARENT_FOLDER = ".."
    }
}
