package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.prompt.TextNotesPrompt
import app.notekea.core.domain.StringPatterns
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.nameKeyOf

/**
 * A pasted text turned into linked notes (`notes_from_text`): the model writes them part by part, and the code writes
 * the index note that links them.
 */
internal class TextNotesComposer(
    private val llmEngine: LlmEngine,
    private val notesReader: TextNotesReader
) {
    /**
     * The notes [step] makes of the text [request] pastes, under the index named after its folder, linked as the
     * [vault]'s files are.
     */
    suspend fun of(step: ActionStep, request: String, vault: Collection<RelativePath>): List<NoteDraft> {
        val noFolder = ActionProblem.Missing(step.kind, ActionField.FOLDER)
        val folder = step.folder ?: throw ComposeProblem(noFolder)
        val noText = ActionProblem.Missing(step.kind, ActionField.TEXT)

        val parts = TextParts.of(request)

        if (parts.size > MAX_PARTS) {
            throw ComposeProblem(ActionProblem.TextTooLong(request.split(StringPatterns.WHITESPACE).size))
        }

        val made = mutableListOf<Pair<String, String>>()

        parts.forEach { part ->
            val titles = made.map { it.first }

            made += notesOf(part, request, titles)
                ?: halvesOf(part, request, titles)
                ?: throw ComposeProblem(ActionProblem.NotesUnread)
        }

        if (made.isEmpty()) throw ComposeProblem(noText)

        // Two parts on one topic may give their notes one title: one note then holds both texts.
        val titled = made
            .map { (title, text) -> NoteFileName.of(title = title) to text }
            .groupBy { nameKeyOf(it.first) }
            .values
            .map { same ->
                same.first().first to same.joinToString(StringPatterns.BLANK_LINE) { it.second }
            }

        // The index is the folder's note: a part titled as the folder is its own text, not a second note in its place.
        val (own, notes) = titled.partition {
            nameKeyOf(it.first) == nameKeyOf(folder.name)
        }

        val ownText = own.firstOrNull()?.let { "${it.second}\n" }
        val paths = notes.map { (title, _) -> folder.child(title + RelativePath.MARKDOWN_EXTENSION) }
        val indexPath = NoteFileName.indexIn(folder)
        val resolver = LinkResolver.of(vault + paths)
        val links = paths.joinToString("") { "- [[${resolver.wikiTarget(it, indexPath)}]]\n" }.ifEmpty { null }
        val heading = "# ${folder.name}\n"
        val index = listOfNotNull(heading, ownText, links).joinToString("\n")

        return listOf(
            NoteDraft(
                indexPath,
                index
            )
        ) +
            notes.zip(paths) { (title, text), path ->
                NoteDraft(
                    path,
                    "# $title\n\n$text\n"
                )
            }
    }

    // The notes of [part]; null when the reply is not a list of notes, as one cut at its limit.
    private suspend fun notesOf(
        part: String,
        request: String,
        titles: List<String>
    ): List<Pair<String, String>>? {
        val json = WrittenReply.of(
            llmEngine,
            TextNotesPrompt.messages(request, part, titles),
            PART_TOKENS,
            TextNotesPrompt.SCHEMA
        )

        return notesReader.readNotes(json)?.ifEmpty { null }
    }

    // The notes of a [part] whose reply could not be read, asked again of its halves, shorter to write; null when one
    // still cannot be: without it the notes would not hold the whole text.
    private suspend fun halvesOf(
        part: String,
        request: String,
        titles: List<String>
    ): List<Pair<String, String>>? {
        val made = mutableListOf<Pair<String, String>>()

        TextParts.of(part, TextParts.PART_CHARS / 2).forEach { half ->
            made += notesOf(half, request, titles + made.map { it.first }) ?: return null
        }

        return made
    }

    private companion object {
        const val PART_TOKENS = 1_400
        const val MAX_PARTS = 5
    }
}
