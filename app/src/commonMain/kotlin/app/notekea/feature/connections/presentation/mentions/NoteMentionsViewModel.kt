package app.notekea.feature.connections.presentation.mentions

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.connections.domain.FindMentionsUseCase
import app.notekea.feature.connections.domain.NoteMentions
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class NoteMentionsViewModel(
    private val vaultPath: String,
    private val findMentions: FindMentionsUseCase,
    private val linkMention: LinkMentionUseCase,
    private val noteTextCache: NoteTextCache,
    private val dispatchers: AppDispatchers
) : BaseViewModel<NoteMentionsState, NoteMentionsIntent, Nothing>(NoteMentionsState()) {
    private var notes: Map<RelativePath, NoteEntry> = emptyMap()
    private var search: Job? = null

    override fun handleIntent(intent: NoteMentionsIntent) {
        when (intent) {
            is NoteMentionsIntent.OnNoteChange -> {
                if (intent.note == state.value.note) return

                reduce { NoteMentionsState(intent.note) }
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
                reduce { it.copy(searchFailed = false) }
                find(Duration.ZERO)
            }
        }
    }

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

            reduce { it.copy(mentions = mentions, searchFailed = false) }
        }
    }

    private fun link(mention: NoteMention) {
        val note = state.value.note?.takeIf { it in notes } ?: return

        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            val linked = linkMention(vaultPath, mention.source, mapOf(note to mention.range), notes)
            reduce { it.copy(linkFailed = if (linked == null) mention.source else null) }

            find(Duration.ZERO)
        }
    }

    private fun onSearchFailed(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(searchFailed = true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error finding the notes that name the open one"

        val NOTE_DELAY = 200.milliseconds
        val VAULT_DELAY = 300.milliseconds
    }
}
