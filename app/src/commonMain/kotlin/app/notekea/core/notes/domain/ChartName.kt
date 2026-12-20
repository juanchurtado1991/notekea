package app.notekea.core.notes.domain

import app.notekea.core.domain.files.ValidateFileNameUseCase

/** The one rule a chart's name meets, wherever it is named: the Charts tab, its rename and a note's More › Chart. */
object ChartName {
    /**
     * Why a chart cannot be named [name] (trimmed), null when it can: a name no file may have, or the name of one of
     * the [charts] the vault has, in any folder and any case, as an embed of it would then point at two.
     */
    fun refusal(
        name: String,
        charts: Collection<RelativePath>,
        validateFileName: ValidateFileNameUseCase
    ): NotesError? {
        val fileName = name + ChartFile.EXTENSION

        return when {
            !validateFileName(name = name) -> NotesError.InvalidName

            charts.any {
                it.name.equals(other = fileName, ignoreCase = true)
            } -> NotesError.NameTaken(name = name)

            else -> null
        }
    }
}
