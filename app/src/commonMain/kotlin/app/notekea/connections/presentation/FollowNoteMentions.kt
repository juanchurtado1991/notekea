package app.notekea.connections.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

@Composable
fun FollowNoteMentions(
    notes: Map<RelativePath, NoteEntry>,
    onIntent: (NoteMentionsIntent) -> Unit,
    note: RelativePath?
) {
    LaunchedEffect(notes) { onIntent(NoteMentionsIntent.OnNotesChange(notes)) }
    LaunchedEffect(note) { onIntent(NoteMentionsIntent.OnNoteChange(note)) }
}
