package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Where a note the chat creates goes: shown on its card and chosen there before Do it (the developer's smoke of
 * 2026-11-14: a note was created at the vault's root without a word about where).
 */
object NewNotePlace {
    private val PLACED =
        setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES, ActionKind.NOTES_FROM_TEXT)

    /**
     * Whether [step] creates notes whose folder can be chosen: one note, or several in one folder, moved together (the
     * developer's smoke of 2026-12-14: notes by topic went to a folder the card never asked about).
     */
    fun isChosenFor(step: ActionStep): Boolean {
        val folders = step
            .content
            .map {
                it.path.parent ?: RelativePath.ROOT
            }
            .distinct()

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
    // root, which has no name, its own. Known by its own path: the step's folder may say another (the smoke of
    // 2026-12-14 left "contrato/Kmp").
    private fun indexIn(step: ActionStep, draft: NoteDraft, folder: RelativePath): NoteDraft? {
        val old = draft.path.parent ?: return null

        val isIndex =
            step.kind == ActionKind.NOTES_FROM_TEXT &&
                !old.isRoot &&
                draft.path.nameWithoutExtension == old.name

        if (!isIndex || folder.isRoot) return null

        return NoteDraft(
            path = folder.child(name = folder.name + RelativePath.MARKDOWN_EXTENSION),
            text = draft.text.replaceFirst(
                oldValue = "# ${old.name}\n",
                newValue = "# ${folder.name}\n"
            )
        )
    }

    /**
     * The vault's root, then every folder that holds one of [notes] or is among [known] (the vault's folders, those
     * holding only charts or nothing too: the developer's smoke of 2026-12-14), by path.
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
