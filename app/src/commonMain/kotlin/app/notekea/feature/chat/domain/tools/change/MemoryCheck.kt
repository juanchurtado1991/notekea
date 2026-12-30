package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.NamedFolders
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext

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
            AccountNumbers.isIn(text) -> "the memory never holds numbers of accounts, cards or IDs"
            unsaid.isNotEmpty() -> "$UNSAID ${unsaid.joinToString { "\"$it\"" }}"
            missing != null -> "no note or folder \"$missing\" is in the vault"
            else -> unkeptOf(text, context)
        }
    }

    private suspend fun unkeptOf(text: String, context: ToolContext): String? {
        val (secret, guess) = context.fieldsFor(WordsQuestions.UNKEPT, text)?.values?.toList() ?: return UNREAD

        return when {
            secret == null || guess == null -> UNREAD
            secret.isNotEmpty() -> "the memory never holds health, money or secrets of the person"
            guess.isNotEmpty() -> "a memory line says what the person said, never a guess"
            else -> null
        }
    }

    private fun unsaidIn(line: String, said: String): List<String> {
        val written = MemoryLine(MemorySection.PEOPLE, line, null)

        val told = if (written.isName) {
            written.quoted.joinToString(" ")
        } else {
            line
                .replace(regex = MarkdownPatterns.INLINE_CODE, replacement = " ")
                .replace(MarkdownPatterns.WIKI_LINK, " ")
        }

        return TextFolder.missingIn(said, told, MIN_WORD)
    }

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

    private const val UNSAID = "remember only what the person said, in their own words, which do not have"
    private const val UNREAD = "whether it holds something private could not be checked"
}
