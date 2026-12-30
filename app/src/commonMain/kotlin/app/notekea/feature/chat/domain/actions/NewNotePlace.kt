package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.writing.NoteDraft

object NewNotePlace {
    fun isChosenFor(step: ActionStep): Boolean {
        val folders = step.content.map { it.path.folder }.distinct()
        return step.kind in ActionKind.NEW_NOTES && folders.size <= 1
    }

    fun of(step: ActionStep): RelativePath = step.content
        .firstOrNull()
        ?.path
        ?.parent
        ?: step.folder
        ?: RelativePath.ROOT

    fun placed(step: ActionStep, folder: RelativePath): ActionStep = step.copy(
        folder = folder,
        content = step.content.map { draft ->
            indexIn(step, draft, folder)
                ?: draft.copy(folder.child(draft.path.name))
        }
    )

    fun placed(steps: List<ActionStep>, at: Int, folder: RelativePath): List<ActionStep> {
        val step = steps.getOrNull(at)?.takeIf { isChosenFor(it) } ?: return steps
        return PlanPaths.of(steps, placed = mapOf(at to placed(step, folder)))
    }

    private fun indexIn(step: ActionStep, draft: NoteDraft, folder: RelativePath): NoteDraft? {
        val old = draft.path.parent ?: return null

        val isIndex =
            step.kind == ActionKind.NOTES_FROM_TEXT &&
                !old.isRoot &&
                draft.path.nameWithoutExtension == old.name

        if (!isIndex || folder.isRoot) return null

        return NoteDraft(NoteFileName.indexIn(folder), retitled(draft.text, old.name, folder.name))
    }

    private fun retitled(text: String, old: String, new: String): String {
        val lines = text.split(LINE_BREAK)

        val at = lines.indexOfFirst { line ->
            LineMarks.of(line = line).run {
                headingLevel == 1 &&
                    blockStart == 0 &&
                    headingTitle == old
            }
        }

        if (at < 0) return text
        val title = MarkdownSyntax.HEADING_MARK + " " + new
        val retitled = lines.take(n = at) + title + lines.drop(at + 1)
        return retitled.joinToString(LINE_BREAK)
    }

    private const val LINE_BREAK = "\n"

    fun foldersOf(notes: Collection<NoteEntry>, known: Collection<RelativePath> = emptyList()): List<RelativePath> {
        val folders = known.filterNot { it.isRoot }.mapTo(sortedSetOf()) { it.value }

        notes.forEach { note ->
            var folder = note.file.path.parent

            while (folder != null &&
                !folder.isRoot &&
                folders.add(folder.value)
            ) {
                folder = folder.parent
            }
        }

        return listOf(RelativePath.ROOT) + folders.map { RelativePath(it) }
    }
}
