package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshotFlow
import app.notekea.editor.presentation.noteinfo.EditorNoteInfo
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * What is read from the open note's text once typing pauses for [PAUSE], so typing is never held up: Note info (the
 * outline, whether it is a deck, the counts) and the files it embeds. A new note, new properties or [readAgain] read
 * it again; a reading still running when the next one starts is dropped.
 */
internal class EditorReadings(
    private val host: EditorHost,
    private val noteInfo: EditorNoteInfo,
    private val files: EditorFiles
) {
    private val rereads = MutableStateFlow(value = 0)

    /** Reads the same text again: what it embeds changed (a video's picture came). */
    fun readAgain() {
        rereads.update {
            it + 1
        }
    }

    /** Reads the note each time its text, its path or its properties pause changing; runs while the editor lives. */
    @OptIn(FlowPreview::class)
    suspend fun readOnPause() {
        combine(
            snapshotFlow { host.buffer.text.toString() },
            host
                .state
                .map {
                    it.notePath to it.propertiesSource
                }
                .distinctUntilChanged(),
            rereads
        ) { body, _, _ -> body }
            .debounce(timeout = PAUSE)
            .collectLatest { read(body = it) }
    }

    private suspend fun read(body: String) = coroutineScope {
        launch { files.read(body = body) }
        noteInfo.read(body = body)
    }

    companion object {
        private val PAUSE = 150.milliseconds
    }
}
