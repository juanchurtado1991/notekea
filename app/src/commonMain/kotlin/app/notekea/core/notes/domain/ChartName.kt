package app.notekea.core.notes.domain

import app.notekea.core.domain.files.ValidateFileNameUseCase

object ChartName {
    /**
     * Why a chart cannot be named [name] (trimmed), null when it can: not a valid file name, or one of [charts]' names
     * in any folder or case, as an embed would then point at two.
     */
    fun refusal(
        name: String,
        charts: Collection<RelativePath>,
        validateFileName: ValidateFileNameUseCase
    ): NotesError? {
        val fileName = name + ChartFile.EXTENSION

        return when {
            !validateFileName(name) -> NotesError.InvalidName

            charts.any {
                it.name.equals(fileName, true)
            } -> NotesError.NameTaken(name)

            else -> null
        }
    }
}
