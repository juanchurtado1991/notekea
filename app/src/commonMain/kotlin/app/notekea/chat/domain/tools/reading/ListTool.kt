package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NamedFolders
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.CutList
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.lookup.FoundRows
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry

/**
 * What is in a folder, under a tag or both, the untagged notes ([NO_TAG]), or the notes changed last when neither is
 * given, without reading any note.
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
        val isUntagged = call.text(TAG).lowercase() == NO_TAG

        // The app's own list of the notes with no tag, a table the person can open them from.
        if (isUntagged && call.text(FOLDER).trim('/').isEmpty()) {
            return foundRows.of(
                ActionStep(ActionKind.LIST_UNTAGGED),
                context
            )
        }

        val tagged = if (isUntagged) "" else call.text(TAG)
        val notes = context.lookedNotes

        // A folder written where the tag goes, or the other way round: read as what the notes have.
        val folderAsTag = tagged.takeIf { written ->
            call.text(FOLDER).isEmpty() &&
                notes.none { it.hasTag(written) } &&
                NamedFolders.holding(written, notes).isNotEmpty()
        }

        val asked = (folderAsTag ?: call.text(name = FOLDER)).trim('/')
        val shared = NamedFolders.sharedSaid(NAME, asked, notes)
        if (shared != null) return ToolResult(shared)
        val folders = NamedFolders.holding(asked, notes)

        // The tag with its mark or without it.
        val named = MarkdownSyntax.tagNameOf(asked)
        val isTagged = notes.any { it.hasTag(named) }

        val isTag =
            asked.isNotEmpty() &&
                folders.isEmpty() &&
                isTagged

        val folder = if (isTag) "" else asked
        val tag = if (isTag) named else tagged.takeIf { folderAsTag == null }.orEmpty()
        val isRecent = folder.isEmpty() && tag.isEmpty()

        val where = listOfNotNull(
            "in \"$folder\"".takeIf { folder.isNotEmpty() },
            "tagged $tag".takeIf { tag.isNotEmpty() },
            "with no tag".takeIf { isUntagged },
            "changed last".takeIf { isRecent }
        ).joinToString(", ")

        val found = if (isRecent) {
            recent(notes)
        } else {
            notes.filter { note ->
                val isThere = folder.isEmpty() || folders.any { note.file.path.isWithin(it) }
                val isTaggedSo = if (isUntagged) note.allTags.isEmpty() else tag.isEmpty() || note.hasTag(tag)
                isThere && isTaggedSo
            }
        }

        if (found.isEmpty()) return ToolResult("list: no note $where.")

        val names = found
            .let { entries ->
                if (isRecent) entries else entries.sortedBy { it.file.path.value }
            }.map { nameOf(it) }

        return ToolResult("list, ${names.size} notes $where:\n" + CutList.inLines(names, MAX_NAMES))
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
