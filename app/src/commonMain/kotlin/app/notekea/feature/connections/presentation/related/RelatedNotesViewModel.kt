package app.notekea.feature.connections.presentation.related

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.ui.mvi.BaseViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

class RelatedNotesViewModel(
    private val vaultPath: String,
    private val findRelatedNotes: FindRelatedNotesUseCase
) : BaseViewModel<RelatedNotesState, RelatedNotesIntent, Nothing>(RelatedNotesState()) {
    private var text = ""
    private var notes: List<RelativePath> = emptyList()
    private var search: Job? = null

    override fun handleIntent(intent: RelatedNotesIntent) {
        when (intent) {
            is RelatedNotesIntent.OnNoteChange -> {
                onNoteChange(intent.text, intent.note)
            }

            is RelatedNotesIntent.OnNotesChange -> {
                notes = intent.notes
            }

            is RelatedNotesIntent.OnIndexChange -> {
                reduce { it.copy(isIndexReady = intent.isReady) }
                if (intent.isReady) find(NOTE_DELAY)
            }

            RelatedNotesIntent.OnLinkedToggle -> {
                reduce { it.copy(isLinkedOpen = !it.isLinkedOpen) }
            }
        }
    }

    private fun onNoteChange(text: String, note: RelativePath?) {
        val isOtherNote = note != state.value.note
        if (!isOtherNote && text == this.text) return
        this.text = text

        if (isOtherNote) {
            reduce { RelatedNotesState(note, isIndexReady = it.isIndexReady) }
        }

        if (note == null) {
            search?.cancel()
        } else {
            find(if (isOtherNote) NOTE_DELAY else TYPING_DELAY)
        }
    }

    private fun find(after: Duration) {
        val note = state.value.note ?: return
        search?.cancel()

        search = launchGuarded(::logUnexpectedError) {
            delay(after)

            val outcome = findRelatedNotes(
                vaultPath,
                note,
                text,
                notes
            )

            reduce {
                when (outcome) {
                    is Outcome.Success -> {
                        it.copy(
                            related = outcome.value.related,
                            linked = outcome.value.linked,
                            error = null
                        )
                    }

                    is Outcome.Failure -> {
                        it.copy(error = outcome.error)
                    }
                }
            }
        }
    }

    private fun logUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(error = IndexRunError.Index) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error finding related notes"

        val NOTE_DELAY = 200.milliseconds
        val TYPING_DELAY = 1_500.milliseconds
    }
}
