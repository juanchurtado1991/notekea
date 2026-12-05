package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.core.notes.domain.RelativePath

/**
 * The vault's charts: every `.canvas` file ([paths]), the list's charts read while it shows ([listed]), and the
 * charts open in tabs ([open]) or shown in notes ([embedded]); a file that is no JSON Canvas has none ([unreadable]).
 */
data class ChartsState(
    val paths: List<RelativePath> = emptyList(),
    val listed: Map<RelativePath, Chart> = emptyMap(),
    val open: Map<RelativePath, Chart> = emptyMap(),
    val embedded: Map<RelativePath, Chart> = emptyMap(),
    val unreadable: Set<RelativePath> = emptySet(),
    val isLoading: Boolean = true
)
