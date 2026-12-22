package app.notekea.chat.domain.tools.change

import app.notekea.core.notes.domain.RelativePath

/** What a new note stands against: the proposal, the vault or the note the task means. One against nothing is new. */
internal sealed interface NewNoteClash {
    /** The proposal writes the same note already; made empty, it would take the written one's place. */
    data object Written : NewNoteClash

    /** The proposal's new note holds the text the task gives. */
    data object Given : NewNoteClash

    /** The vault has [note] where it goes, or the note its name stands for in the turn. */
    data class Taken(val note: RelativePath) : NewNoteClash

    /** It is written over [note], the one it is written from: that note is what changes. */
    data class OverSource(val note: RelativePath) : NewNoteClash

    /** The proposal makes the new note [first], the task about one thing or none. */
    data class Second(val first: String) : NewNoteClash

    /** Another note of the vault has its name, which the task does not write. */
    data object Namesake : NewNoteClash

    /** What it would hold goes in [note], the one the task changes. */
    data class OfTarget(val note: RelativePath) : NewNoteClash
}
