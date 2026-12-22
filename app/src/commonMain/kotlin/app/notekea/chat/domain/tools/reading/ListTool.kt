package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.lookup.FoundRows
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * What is in a folder or under a tag, by name, the notes with no tag ([NO_TAG]), or the notes changed last when
 * neither is given: the vault seen as its tree shows it, without reading any note (`docs/agent-loop.md`, step 4).
 */
class ListTool(actionRunner: ActionRunner) : ChatTool {
    private val foundRows = FoundRows(actionRunner)

    override val name = NAME

    override val description =
        "a folder's name or a tag; you get the names of the notes there, each with its properties' names, " +
            "its tags and its open tasks. Tag $NO_TAG: the notes with no tag. With neither, the notes changed last."

    override val arguments = listOf(
        ToolArgument(FOLDER, false),
        ToolArgument(TAG, false)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(name = FOLDER).ifEmpty { call.text(TAG) }

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        // The app's own list of the notes with no tag, a table the person can open them from.
        if (call.text(name = TAG).lowercase() == NO_TAG) {
            return foundRows.of(
                ActionStep(ActionKind.LIST_UNTAGGED),
                context
            )
        }

        val notes = context.looked.filter { it.file.path.isMarkdown }
        val asked = call.text(name = FOLDER).trim('/')

        // "Tags/idea", "#idea", or a folder no note is in that is a tag: the 9B listed "Tags/idea" three times.
        val named = MarkdownSyntax.tagNameOf(written = asked).substringAfter("Tags/")
        val isTagged = notes.any { it.hasTag(named) }

        val isFolder = notes.any { isIn(it.file.path, asked) }

        val isTag =
            asked.isNotEmpty() &&
                !isFolder &&
                isTagged

        val folder = if (isTag) "" else asked
        val tag = if (isTag) named else call.text(TAG)
        val isRecent = folder.isEmpty() && tag.isEmpty()

        val (where, found) = when {
            folder.isNotEmpty() -> {
                "in \"$folder\"" to notes.filter { isIn(it.file.path, folder) }
            }

            tag.isNotEmpty() -> {
                "tagged $tag" to notes.filter { it.hasTag(tag) }
            }

            else -> {
                "changed last" to recent(notes)
            }
        }

        if (found.isEmpty()) return ToolResult("list: no note $where.")

        val names = found
            .let { entries ->
                if (isRecent) entries else entries.sortedBy { it.file.path.value }
            }.map { nameOf(it) }

        val more = (names.size - MAX_NAMES)
            .takeIf { it > 0 }
            ?.let { "\n(and $it more)" }
            .orEmpty()

        return ToolResult(
            "list, ${names.size} notes $where:\n" +
                names.take(n = MAX_NAMES).joinToString("\n") + more
        )
    }

    // A note's name with its properties' names, its tags and its open tasks, so a task about the notes "with a
    // status", "tagged idea" or "with open tasks" is seen in the list, not read note by note.
    private fun nameOf(note: NoteEntry): String {
        val name = note.file.path.bare()

        val keys = note
            .metadata
            .properties
            .map { it.key }
            .filter { it != TAGS }

        val open = note.metadata.tasks.count { !it.isDone }

        val held = listOfNotNull(
            keys.takeIf { it.isNotEmpty() }?.joinToString(),
            note
                .allTags
                .takeIf { it.isNotEmpty() }
                ?.joinToString(separator = " ") { "#$it" },
            "$open open tasks".takeIf { open > 0 }
        )

        return if (held.isEmpty()) name else "$name (${held.joinToString("; ")})"
    }

    private fun recent(notes: List<NoteEntry>): List<NoteEntry> = notes
        .filter { it.file.modifiedAt != null }
        .sortedByDescending { it.file.modifiedAt }
        .take(RECENT)

    // A folder is named by its path or by its last name alone, whatever its case.
    private fun isIn(note: RelativePath, folder: String): Boolean {
        val parent = note
            .value
            .substringBeforeLast('/', "")
            .lowercase()

        val wanted = folder.lowercase()

        return parent == wanted ||
            parent.startsWith("$wanted/") ||
            parent.endsWith("/$wanted") ||
            "/$wanted/" in "/$parent/"
    }

    companion object {
        const val NAME = "list"
        const val FOLDER = "folder"
        const val TAG = "tag"
        const val NO_TAG = "none"
        private const val MAX_NAMES = 60
        private const val RECENT = 20
        private const val TAGS = "tags"
    }
}
