package app.notekea.chat.domain.tools.change

import app.notekea.core.notes.domain.RelativePath

internal sealed interface NewNoteClash {
    data object Written : NewNoteClash

    data object Given : NewNoteClash

    data class Taken(val note: RelativePath) : NewNoteClash

    data class OverSource(val note: RelativePath) : NewNoteClash

    data class Second(val first: String) : NewNoteClash

    data object Namesake : NewNoteClash

    data class OfTarget(val note: RelativePath) : NewNoteClash
}
