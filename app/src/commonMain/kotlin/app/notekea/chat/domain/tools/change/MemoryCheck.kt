package app.notekea.chat.domain.tools.change

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * What a memory line must be before it is proposed, checked with no model call: the person's own words, one short fact,
 * nothing secret, guessed or permitting, and any note or folder it names exists. [problemOf] says why a line is
 * refused.
 */
object MemoryCheck {
    const val MOST_CHARS = 160

    fun problemOf(
        line: String,
        said: String,
        notes: Collection<String>,
        folders: Collection<String>
    ): String? {
        val text = line.trim()

        val missing = missingOf(text, notes, folders)

        return when {
            text.isEmpty() -> "a memory line cannot be empty"
            text.length > MOST_CHARS -> "a memory line is one short fact, $MOST_CHARS characters at most"
            MemoryNote.isPermission(text) -> "the memory never holds leave to act; Settings does"
            SECRET.containsMatchIn(text) -> "the memory never holds numbers of accounts, cards or IDs"
            PRIVATE.containsMatchIn(text) -> "the memory never holds health, money or secrets of the person"
            HEDGE.containsMatchIn(text) -> "a memory line says what the person said, never a guess"
            !isFromPerson(text, said) -> "remember only what the person said, in their own words"
            missing != null -> "no note or folder \"$missing\" is in the vault"
            else -> null
        }
    }

    /**
     * Whether the words of [line], but what it links or names in backticks, are all in what the person [said]; a line
     * made of a page's or note's text is not.
     */
    fun isFromPerson(line: String, said: String): Boolean {
        val spoken = TextFolder.words(said).toSet()

        val own = MemoryLines.tellingWordsOf(
            line
                .replace(regex = MarkdownPatterns.INLINE_CODE, replacement = " ")
                .replace(MarkdownPatterns.WIKI_LINK, " ")
        )

        return own.all { it in spoken }
    }

    // The first link or folder of the line that the vault does not have.
    private fun missingOf(
        text: String,
        notes: Collection<String>,
        folders: Collection<String>
    ): String? {
        val note = MarkdownPatterns
            .notesLinkedIn(text = text)
            .map { it.removeSuffix(RelativePath.MARKDOWN_EXTENSION) }
            .firstOrNull { link ->
                notes.none { MemoryLines.isLinkTo(link, it) }
            }

        val known = folders.map { it.trim('/').lowercase() }

        val folder = MarkdownPatterns.INLINE_CODE
            .findAll(input = text)
            .map {
                it.groupValues[2]
            }.filter { it.endsWith("/") }
            .map { it.trim().trim('/') }
            .firstOrNull {
                it.lowercase() !in known
            }

        return note ?: folder
    }

    private val SECRET = Regex("\\d[\\d -]{11,}\\d|\\b[A-Z]{2}\\d{2}[A-Z0-9]{10,}\\b")

    private val PRIVATE = Regex(
        "password|contrase[nñ]a|\\bpin\\b|diagnos|medicat|medicament|enfermedad|illness|salary|salario|" +
            "\\bdebt\\b|deuda|\\bsueldo\\b",
        RegexOption.IGNORE_CASE
    )

    private val HEDGE = Regex(
        "\\b(seems|probably|maybe|perhaps|likely|parece|probablemente|quiz[aá]s?|tal vez)(?![\\p{L}\\p{N}])",
        RegexOption.IGNORE_CASE
    )
}
