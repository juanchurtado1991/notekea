package app.notekea.connections.presentation

import app.notekea.connections.domain.FindMentionsUseCase
import app.notekea.connections.domain.NoteMentions
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.presentation.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The notes that name the open one, in the vault at [vaultPath]: found ([FindMentionsUseCase]) a moment after another
 * note opens and after the vault's notes change, from texts kept in [noteTextCache]; a search under way is dropped for
 * the newer one. Link turns an unlinked mention into a link ([LinkMentionUseCase]).
 */
class NoteMentionsViewModel(
    private val vaultPath: String,
    private val findMentions: FindMentionsUseCase,
    private val linkMention: LinkMentionUseCase,
    private val noteTextCache: NoteTextCache,
    private val dispatchers: AppDispatchers
) : BaseViewModel<NoteMentionsState, NoteMentionsIntent, Nothing>(
        NoteMentionsState()
    ) {
    private var notes: Map<RelativePath, NoteEntry> = emptyMap()
    private var search: Job? = null

    override fun handleIntent(intent: NoteMentionsIntent) {
        when (intent) {
            is NoteMentionsIntent.OnNoteChange -> {
                if (intent.note == state.value.note) return

                reduce {
                    NoteMentionsState(
                        intent.note,
                        isLoading = intent.note != null
                    )
                }

                find(NOTE_DELAY)
            }

            is NoteMentionsIntent.OnNotesChange -> {
                notes = intent.notes
                find(VAULT_DELAY)
            }

            is NoteMentionsIntent.OnLink -> {
                link(intent.mention)
            }

            NoteMentionsIntent.OnRetry -> {
                reduce { it.copy(isLoading = true, searchFailed = false) }
                find(Duration.ZERO)
            }
        }
    }

    /** Drops the search under way and starts another [after] a moment, on the vault as it is then. */
    private fun find(after: Duration) {
        search?.cancel()
        val note = state.value.note ?: return

        search = launchGuarded(::onSearchFailed) {
            delay(after)
            val entry = notes[note]

            val mentions = if (entry == null) {
                NoteMentions.NONE
            } else {
                val texts = noteTextCache.textsOf(vaultPath, notes.values)

                withContext(dispatchers.default) {
                    findMentions(entry, notes.keys, texts)
                }
            }

            reduce { it.copy(mentions = mentions, isLoading = false, searchFailed = false) }
        }
    }

    private fun link(mention: NoteMention) {
        val entry = state.value.note?.let {
            notes[it]
        } ?: return

        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            val isLinked = linkMention(
                vaultPath,
                mention,
                entry,
                notes.keys
            )

            reduce { it.copy(linkFailed = if (isLinked) null else mention.source) }

            find(Duration.ZERO)
        }
    }

    private fun onSearchFailed(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(isLoading = false, searchFailed = true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error finding the notes that name the open one"

        // Another note: soon, so the tabs follow it. The vault: after a burst of file events settles.
        val NOTE_DELAY = 200.milliseconds
        val VAULT_DELAY = 300.milliseconds
    }
}
