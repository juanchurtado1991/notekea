package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Where a note the chat creates goes: shown on its card and chosen there before Do it, never put at the vault's root
 * without a word about where.
 */
object NewNotePlace {
    private val PLACED =
        setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES, ActionKind.NOTES_FROM_TEXT)

    /**
     * Whether [step] creates notes whose folder can be chosen: one note, or several in one folder, moved together, so
     * notes by topic never go to a folder the card did not ask about.
     */
    fun isChosenFor(step: ActionStep): Boolean {
        val folders = step.content.map { it.path.folder }.distinct()
        return step.kind in PLACED && folders.size <= 1
    }

    /** The folder [step]'s note will be created in. */
    fun of(step: ActionStep): RelativePath = step.content.firstOrNull()?.path?.parent
        ?: step.folder
        ?: RelativePath.ROOT

    /**
     * [step] creating its notes in [folder] instead. Notes made from a text keep their index named as their folder
     * ([indexIn]): "Journal/Journal" moved to Contracts is "Contracts/Contracts".
     */
    fun placed(step: ActionStep, folder: RelativePath): ActionStep = step.copy(
        folder = folder,
        content = step.content.map { draft ->
            indexIn(step = step, draft = draft, folder = folder)
                ?: draft.copy(path = folder.child(name = draft.path.name))
        }
    )

    // The index of notes made from a text, the note named as the folder it is in, named and titled as [folder]; at the
    // root, which has no name, its own. Known by its own path: the step's folder may say another.
    private fun indexIn(step: ActionStep, draft: NoteDraft, folder: RelativePath): NoteDraft? {
        val old = draft.path.parent ?: return null

        val isIndex =
            step.kind == ActionKind.NOTES_FROM_TEXT &&
                !old.isRoot &&
                draft.path.nameWithoutExtension == old.name

        if (!isIndex || folder.isRoot) return null

        return NoteDraft(
            path = folder.child(name = folder.name + RelativePath.MARKDOWN_EXTENSION),
            text = retitled(text = draft.text, old = old.name, new = folder.name)
        )
    }

    // [text] with its first title heading that says [old] saying [new]; as it is with none.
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
        val retitled = lines.take(n = at) + title + lines.drop(n = at + 1)
        return retitled.joinToString(separator = LINE_BREAK)
    }

    private const val LINE_BREAK = "\n"

    /**
     * The vault's root, then every folder that holds one of [notes] or is among [known] (the vault's folders, those
     * holding only charts or nothing too), by path.
     */
    fun foldersOf(
        notes: Collection<NoteEntry>,
        known: Collection<RelativePath> = emptyList()
    ): List<RelativePath> {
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

        return listOf(RelativePath.ROOT) + folders.map { RelativePath(value = it) }
    }
}
