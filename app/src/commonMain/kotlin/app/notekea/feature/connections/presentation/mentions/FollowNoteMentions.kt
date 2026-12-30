package app.notekea.feature.connections.presentation.mentions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry

@Composable
fun FollowNoteMentions(
    notes: Map<RelativePath, NoteEntry>,
    onIntent: (NoteMentionsIntent) -> Unit,
    note: RelativePath?
) {
    LaunchedEffect(notes) { onIntent(NoteMentionsIntent.OnNotesChange(notes)) }
    LaunchedEffect(note) { onIntent(NoteMentionsIntent.OnNoteChange(note)) }
}
