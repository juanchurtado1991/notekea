package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.runtime.snapshotFlow
import app.notekea.core.ui.mvi.guarded
import app.notekea.feature.editor.presentation.noteinfo.EditorNoteInfo
import kotlin.time.Duration.Companion.milliseconds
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

internal class EditorReadings(
    private val host: EditorHost,
    private val noteInfo: EditorNoteInfo,
    private val files: EditorFiles,
    private val onError: (Throwable) -> Unit
) {
    private val rereads = MutableStateFlow(0)

    fun readAgain() {
        rereads.update {
            it + 1
        }
    }

    @OptIn(FlowPreview::class)
    suspend fun readOnPause() {
        combine(
            snapshotFlow { host.buffer.text.toString() },
            host
                .state
                .map {
                    it.notePath to it.propertiesSource
                }.distinctUntilChanged(),
            rereads
        ) { body, _, _ -> body }
            .debounce(timeout = PAUSE)
            .collectLatest { body -> guarded(onError) { read(body) } }
    }

    private suspend fun read(body: String) = coroutineScope {
        launch { files.read(body) }
        noteInfo.read(body)
    }.also { host.reduce { it.copy(hasReadingFailed = false) } }

    companion object {
        private val PAUSE = 150.milliseconds
    }
}
