package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * A note's [name] and [folder] as two notes are compared, however a call writes them: by [nameKeyOf], without ".md" nor
 * the characters no file takes. A null [folder] was not said.
 */
internal data class NotePlace(val name: String, val folder: String?) {
    /** Whether [other] is the same note; a folder not said may be any. */
    fun isSame(other: NotePlace): Boolean {
        val isAnywhere = folder == null || other.folder == null
        return name == other.name && (isAnywhere || folder == other.folder)
    }

    companion object {
        /** The new note [step] makes. */
        fun of(step: PlannedStep): NotePlace = NotePlace(
            nameOf(step[ActionField.TITLE].orEmpty()),
            step[ActionField.FOLDER]?.trim('/')?.let { nameKeyOf(it) }
        )

        /** The note at [path]. */
        fun of(path: RelativePath): NotePlace = NotePlace(nameOf(path.name), nameKeyOf(path.folder.value))

        /** The note [written] names, by its name alone or with its folder. */
        fun named(written: String): NotePlace {
            val place = of(RelativePath(written.trim()))
            return if (RelativePath.SEPARATOR in written) place else place.copy(folder = null)
        }

        private fun nameOf(title: String): String = nameKeyOf(NoteFileName.renamed(title))
    }
}
