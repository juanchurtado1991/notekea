package app.notekea.search.presentation.switcher

import app.notekea.core.notes.domain.RelativePath

data class QuickSwitcherRow(
    val path: RelativePath,
    val name: String,
    val nameRanges: List<IntRange> = emptyList(),
    val detailRanges: List<IntRange> = emptyList(),
    val folder: String? = null,
    val detail: String? = null,
    val passage: IntRange? = null
)
