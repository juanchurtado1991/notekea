package app.notekea.tree.presentation.tags

import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.designsystem.components.menus.paletteSelectionKept
import app.notekea.core.presentation.designsystem.components.menus.paletteSelectionMoved
import app.notekea.tree.domain.TagSearch

/**
 * A search over the vault's tags, most used first; the tags come from the vault tree ([TagPickerIntent.OnTagsChange]),
 * so the picker never reads the vault.
 */
class TagPickerViewModel : BaseViewModel<TagPickerState, TagPickerIntent, TagPickerEffect>(
    TagPickerState()
) {
    private val tagSearch = TagSearch()
    private var tags: List<String> = emptyList()

    override fun handleIntent(intent: TagPickerIntent) {
        when (intent) {
            is TagPickerIntent.OnOpen -> {
                reduce {
                    rowsFor(
                        TagPickerState(true, intent.query)
                    )
                }
            }

            TagPickerIntent.OnClose -> {
                close(TagPickerEffect.Dismissed)
            }

            TagPickerIntent.OnConfirm -> {
                choose(state.value.selectedIndex)
            }

            is TagPickerIntent.OnQueryChange -> {
                reduce { rowsFor(it.copy(query = intent.query)) }
            }

            is TagPickerIntent.OnRowClick -> {
                choose(intent.index)
            }

            is TagPickerIntent.OnSelectionMove -> {
                reduce {
                    it.copy(selectedIndex = paletteSelectionMoved(it.selectedIndex, intent.step, it.rows.size))
                }
            }

            is TagPickerIntent.OnTagsChange -> {
                changeTags(intent.tags)
            }
        }
    }

    private fun changeTags(tags: List<String>) {
        this.tags = tags

        if (state.value.isOpen) {
            reduce { rowsFor(it, it.rows.getOrNull(it.selectedIndex)) }
        }
    }

    private fun choose(index: Int) {
        val row = state.value.rows.getOrNull(index) ?: return
        close(TagPickerEffect.TagChosen(row.name))
    }

    private fun close(effect: TagPickerEffect) {
        reduce { TagPickerState() }
        emit(effect)
    }

    /** The rows for the state's query: matching tags, then the query as a new tag; [selected] stays, else the first. */
    private fun rowsFor(state: TagPickerState, selected: TagPickerRow? = null): TagPickerState {
        val limit = if (state.query.isBlank()) SUGGESTED_TAGS else MATCHING_TAGS

        val found = tagSearch
            .search(
                tags = tags,
                query = state.query,
                limit = limit
            ).map { TagPickerRow(it) }

        val new = tagSearch.newTag(tags, state.query)?.let {
            TagPickerRow(it, true)
        }

        val rows = found + listOfNotNull(new)

        return state.copy(
            rows = rows,
            selectedIndex = paletteSelectionKept(rows, { row, kept -> row.name == kept.name }, selected)
        )
    }

    companion object {
        private const val MATCHING_TAGS = 20
        private const val SUGGESTED_TAGS = 8
    }
}
