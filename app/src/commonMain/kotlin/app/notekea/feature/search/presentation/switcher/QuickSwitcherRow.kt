package app.notekea.feature.search.presentation.switcher

import app.notekea.core.common.files.RelativePath

data class QuickSwitcherRow(
    val path: RelativePath,
    val name: String,
    val nameRanges: List<IntRange> = emptyList(),
    val detailRanges: List<IntRange> = emptyList(),
    val folder: String? = null,
    val detail: String? = null,
    val passage: IntRange? = null
)
