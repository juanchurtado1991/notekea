package app.notekea.core.notes.domain

import app.notekea.core.domain.files.ValidateFileNameUseCase

object ChartName {
    /** A chart name must be unique in any folder or case, or an embed would point at two. */
    fun refusal(
        name: String,
        charts: Collection<RelativePath>,
        validateFileName: ValidateFileNameUseCase
    ): NotesError? {
        val fileName = name + ChartFile.EXTENSION

        return when {
            !validateFileName(name) -> NotesError.InvalidName
            charts.any { nameKeyOf(it.name) == nameKeyOf(fileName) } -> NotesError.NameTaken(name)
            else -> null
        }
    }
}
