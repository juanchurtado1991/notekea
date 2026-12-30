package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.NoteFileName
import app.notekea.feature.chat.domain.prompt.TextNotesPrompt

internal class TextNotesComposer(private val llmEngine: LlmEngine, private val notesReader: TextNotesReader) {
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

        val titled = made
            .map { (title, text) -> NoteFileName.of(title = title) to text }
            .groupBy { nameKeyOf(it.first) }
            .values
            .map { same ->
                same.first().first to same.joinToString(StringPatterns.BLANK_LINE) { it.second }
            }

        val (own, notes) = titled.partition {
            nameKeyOf(it.first) == nameKeyOf(folder.name)
        }

        val ownText = own.firstOrNull()?.let { "${it.second}\n" }
        val paths = notes.map { (title, _) -> folder.child(title + RelativePath.MARKDOWN_EXTENSION) }
        val indexPath = NoteFileName.indexIn(folder)
        val resolver = LinkResolver.of(vault + paths)
        val links = paths.joinToString("") { "- ${resolver.linkTo(it, indexPath)}\n" }.ifEmpty { null }
        val heading = "# ${folder.name}\n"
        val index = listOfNotNull(heading, ownText, links).joinToString("\n")

        return listOf(NoteDraft(indexPath, index)) +
            notes.zip(paths) { (title, text), path ->
                NoteDraft(path, "# $title\n\n$text\n")
            }
    }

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
