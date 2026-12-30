package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.NoteFileName
import app.notekea.feature.chat.domain.actions.PlannedStep

internal data class NotePlace(val name: String, val folder: String?) {
    fun isSame(other: NotePlace): Boolean {
        val isAnywhere = folder == null || other.folder == null
        return name == other.name && (isAnywhere || folder == other.folder)
    }

    companion object {
        fun of(step: PlannedStep): NotePlace = NotePlace(
            nameOf(step[ActionField.TITLE].orEmpty()),
            step[ActionField.FOLDER]?.trim('/')?.let { nameKeyOf(it) }
        )

        fun of(path: RelativePath): NotePlace = NotePlace(nameOf(path.name), nameKeyOf(path.folder.value))

        fun named(written: String): NotePlace {
            val place = of(RelativePath(written.trim()))
            return if (RelativePath.SEPARATOR in written) place else place.copy(folder = null)
        }

        private fun nameOf(title: String): String = nameKeyOf(NoteFileName.renamed(title))
    }
}
