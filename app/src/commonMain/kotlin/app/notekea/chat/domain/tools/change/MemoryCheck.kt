package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.NamedFolders
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * What a memory line must be before it is proposed: the person's own words, one short fact, nothing private or guessed,
 * and any note or folder it names exists. [problemOf] says why a line is refused; the model is asked only of a line the
 * code finds nothing against.
 */
object MemoryCheck {
    const val MOST_CHARS = 160
    private const val MIN_WORD = 3

    suspend fun problemOf(line: String, context: ToolContext): String? {
        val text = line.trim()

        val missing = missingOf(text, context)
        val unsaid = unsaidIn(text, context.task.text)

        return when {
            text.isEmpty() -> "a memory line cannot be empty"
            text.length > MOST_CHARS -> "a memory line is one short fact, $MOST_CHARS characters at most"
            SECRET.containsMatchIn(text) -> "the memory never holds numbers of accounts, cards or IDs"
            unsaid.isNotEmpty() -> "$UNSAID ${unsaid.joinToString { "\"$it\"" }}"
            missing != null -> "no note or folder \"$missing\" is in the vault"
            else -> unkeptOf(text, context)
        }
    }

    private suspend fun unkeptOf(text: String, context: ToolContext): String? {
        val (secret, guess) = context.fieldsFor(WordsQuestions.UNKEPT, text)?.values?.toList() ?: return UNREAD

        return when {
            secret.isNotEmpty() -> "the memory never holds health, money or secrets of the person"
            guess.isNotEmpty() -> "a memory line says what the person said, never a guess"
            else -> null
        }
    }

    // The words of [line], but what it links or names in backticks and the shortest, that the person never [said]: a
    // line made of a page's or note's text has some. Of a name in the file's own shape, only the name is to be theirs.
    private fun unsaidIn(line: String, said: String): List<String> {
        val spoken = TextFolder.words(said).toSet()
        val written = MemoryLine(MemorySection.PEOPLE, line, null)

        val told = if (written.isName) {
            written.quoted.joinToString(" ")
        } else {
            line
                .replace(regex = MarkdownPatterns.INLINE_CODE, replacement = " ")
                .replace(MarkdownPatterns.WIKI_LINK, " ")
        }

        return TextFolder.words(told, MIN_WORD).distinct().filterNot { it in spoken || it in SMALL }
    }

    // The first link or folder of the line that the vault does not have.
    private fun missingOf(text: String, context: ToolContext): String? {
        val paths = context.notes.map { it.file.path }

        val note = MarkdownPatterns
            .notesLinkedIn(text = text)
            .map { it.removeSuffix(RelativePath.MARKDOWN_EXTENSION) }
            .firstOrNull { link ->
                paths.none { MemoryLines.isLinkTo(link, it.bare()) }
            }

        val folder = MarkdownPatterns.INLINE_CODE
            .findAll(input = text)
            .map {
                it.groupValues[2]
            }.filter { it.endsWith("/") }
            .map { it.trim().trim('/') }
            .firstOrNull {
                it.isNotEmpty() && NamedFolders.holding(it, context.notes).isEmpty()
            }

        return note ?: folder
    }

    private val SMALL = setOf("into", "the", "folder", "die", "kommen", "mappe")
    private const val UNSAID = "remember only what the person said, in their own words, which do not have"
    private const val UNREAD = "whether it holds something private could not be checked"
    private val SECRET = Regex("\\d[\\d -]{11,}\\d|\\b[A-Z]{2}\\d{2}[A-Z0-9]{10,}\\b")
}
