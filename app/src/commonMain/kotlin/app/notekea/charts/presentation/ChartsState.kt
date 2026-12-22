package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

/**
 * The vault's charts ([paths]): read for the list ([listed], with the notes that show each, [usedBy]), or [drawn] in a
 * tab or a note; [unreadable] are no JSON Canvas. New chart asks a name ([isNaming], [nameError], also for [renaming]);
 * [deleting] is the chart asked to go to the trash, [saveError] why the disk refused the last chart written.
 */
data class ChartsState(
    val paths: List<RelativePath> = emptyList(),
    val listed: Map<RelativePath, Chart> = emptyMap(),
    val drawn: Map<RelativePath, Chart> = emptyMap(),
    val unreadable: Set<RelativePath> = emptySet(),
    val isLoading: Boolean = true,
    val isNaming: Boolean = false,
    val nameError: NotesError? = null,
    val usedBy: Map<RelativePath, List<RelativePath>> = emptyMap(),
    val deleting: ChartDeletion? = null,
    val renaming: RelativePath? = null,
    val find: String = "",
    val saveError: NotesError? = null
) {
    /** The charts whose name holds the words typed in Find ([find]), in any case; all when none are typed. */
    val found: List<RelativePath>
        get() = if (find.isBlank()) {
            paths
        } else {
            paths.filter {
                ChartFile.nameOf(it).contains(
                    find.trim(),
                    true
                )
            }
        }
}
