package app.notekea.search.presentation.switcher

import app.notekea.core.notes.domain.RelativePath

/**
 * One palette result: [nameRanges] are the matched characters of [name], [folder] is null at the vault root, and
 * [detail] is the alias, path or content line that matched. [passage] is where the note opens, when one was found.
 */
data class QuickSwitcherRow(
    val path: RelativePath,
    val name: String,
    val nameRanges: List<IntRange> = emptyList(),
    val detailRanges: List<IntRange> = emptyList(),
    val folder: String? = null,
    val detail: String? = null,
    val passage: IntRange? = null
)
