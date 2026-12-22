package app.notekea.chat.domain.tools.change

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.TextFolder

/**
 * What a line of the memory must be before it is proposed (`docs/agent-memory.md`, layers 1 and 2), checked with no
 * model call: from the person's own words, one short fact, nothing secret, guessed or permitting, and a note or a
 * folder it names that exists. [problemOf] says why a line is refused, written for the model to correct.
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
     * Whether the words of [line] are the person's: every word of it, but what it links or names in backticks, is in
     * what they [said] (layer 1). A line made of a page's or a note's text is not.
     */
    fun isFromPerson(line: String, said: String): Boolean {
        val spoken = TextFolder.words(said).toSet()

        val own = TextFolder.words(
            line
                .replace(regex = MarkdownPatterns.INLINE_CODE, replacement = " ")
                .replace(MarkdownPatterns.WIKI_LINK, " ")
        )

        return own
            .filter {
                it.length >= MIN_WORD && it !in GLUE
            }.all {
                it in spoken
            }
    }

    // The first link or folder of the line that the vault does not have.
    private fun missingOf(
        text: String,
        notes: Collection<String>,
        folders: Collection<String>
    ): String? {
        val titles = notes.map { it.substringAfterLast('/').lowercase() }

        val paths = notes.map { it.lowercase() }

        val note = MarkdownPatterns
            .notesLinkedIn(text = text)
            .map { it.removeSuffix(".md") }
            .firstOrNull { link ->
                val wanted = link.lowercase()
                if ('/' in wanted) wanted !in paths else wanted !in titles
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

    private const val MIN_WORD = 3

    // A line's own glue, in the memory's headings' language and the person's: never a fact they must have said.
    private val GLUE = setOf(
        "the",
        "and",
        "are",
        "for",
        "goes",
        "into",
        "with",
        "means",
        "folder",
        "note",
        "notes",
        "trusted",
        "not",
        "los",
        "las",
        "van",
        "son",
        "una",
        "uno",
        "para",
        "con",
        "del",
        "que",
        "nota",
        "notas",
        "carpeta",
        "confio"
    )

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
