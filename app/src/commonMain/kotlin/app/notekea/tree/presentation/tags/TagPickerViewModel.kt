package app.notekea.tree.presentation.tags

import app.notekea.core.presentation.BaseViewModel
import app.notekea.tree.domain.TagSearch

/**
 * The tag picker: a search over the vault's tags, in the frontmatter or in the text, the most used shown first. Typing
 * filters them, and a name the vault lacks is offered as a new tag. The tags come from the vault tree
 * ([TagPickerIntent.OnTagsChange]), so the picker never reads the vault itself.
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

            TagPickerIntent.OnSelectNext -> {
                reduce { moved(it, 1) }
            }

            TagPickerIntent.OnSelectPrevious -> {
                reduce {
                    moved(
                        it,
                        -1
                    )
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
            reduce { rowsFor(it) }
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

    /** The rows for the state's query: matching tags, then the query as a new tag; the first one selected. */
    private fun rowsFor(state: TagPickerState): TagPickerState {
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

        return state.copy(
            rows = found + listOfNotNull(new),
            selectedIndex = 0
        )
    }

    /** Moves the selection by [step], wrapping around at both ends. */
    private fun moved(state: TagPickerState, step: Int): TagPickerState {
        if (state.rows.isEmpty()) return state
        return state.copy(selectedIndex = (state.selectedIndex + step).mod(state.rows.size))
    }

    companion object {
        private const val MATCHING_TAGS = 20
        private const val SUGGESTED_TAGS = 8
    }
}
