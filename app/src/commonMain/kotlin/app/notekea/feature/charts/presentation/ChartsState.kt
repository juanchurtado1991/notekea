package app.notekea.feature.charts.presentation

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.charts.domain.Chart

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
    val found: List<RelativePath>
        get() = if (find.isBlank()) {
            paths
        } else {
            paths.filter {
                ChartFile.nameOf(it).contains(find.trim(), true)
            }
        }
}
