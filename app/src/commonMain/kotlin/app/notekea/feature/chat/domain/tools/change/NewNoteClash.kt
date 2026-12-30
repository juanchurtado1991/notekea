package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath

internal sealed interface NewNoteClash {
    data object Written : NewNoteClash

    data object Given : NewNoteClash

    data class Taken(val note: RelativePath) : NewNoteClash

    data class OverSource(val note: RelativePath) : NewNoteClash

    data class Second(val first: String) : NewNoteClash

    data object Namesake : NewNoteClash

    data class OfTarget(val note: RelativePath) : NewNoteClash
}
