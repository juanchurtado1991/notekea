package app.notekea.feature.connections.presentation.related

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import app.notekea.core.common.files.RelativePath

@Composable
fun FollowRelatedNotes(
    buffer: TextFieldState,
    notes: Collection<RelativePath>,
    isIndexReady: Boolean,
    onIntent: (RelatedNotesIntent) -> Unit,
    note: RelativePath?
) {
    LaunchedEffect(notes) { onIntent(RelatedNotesIntent.OnNotesChange(notes.toList())) }

    LaunchedEffect(isIndexReady) {
        onIntent(RelatedNotesIntent.OnIndexChange(isIndexReady))
    }

    LaunchedEffect(note, buffer) {
        snapshotFlow { buffer.text.toString() }.collect { text ->
            onIntent(RelatedNotesIntent.OnNoteChange(text, note))
        }
    }
}
