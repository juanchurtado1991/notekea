package app.notekea.chat.domain.tools

import app.notekea.core.notes.domain.RelativePath

/**
 * What a turn read: notes with text, notes without, and the notes on the topic of one read whose lines it was given
 * ([related]).
 */
class TurnReads {
    private val held = mutableListOf<RelativePath>()
    private val blank = mutableListOf<RelativePath>()
    private val empty = mutableListOf<String>()
    private val topic = mutableListOf<RelativePath>()
    private val parts = mutableListOf<String>()
    private val outlined = mutableListOf<RelativePath>()

    val read: List<RelativePath> get() = held.distinct()

    /** The notes read, those with no text among them: there is nothing left to read in them. */
    val opened: Set<RelativePath> get() = (held + blank).toSet()

    /** The notes a note written may be written from: read, or outlined (the writer reads them whole). */
    val sources: List<RelativePath> get() = (held + outlined).distinct()

    /** The notes only outlined, their headings seen and not what they say. */
    val glanced: List<RelativePath> get() = outlined.distinct().filterNot {
        it in held
    }

    /** The notes read that held no text, when none read held any: what a note would be written blind from. */
    val blind: List<String> get() = empty.distinct().takeIf { held.isEmpty() }.orEmpty()

    val related: List<RelativePath> get() = topic.distinct()

    /** What the reads gave of the [related] notes: a part of each, no proof of what the whole says. */
    val givenInPart: List<String> get() = parts

    fun relate(notes: Collection<RelativePath>, given: String) {
        topic += notes
        parts += given
    }

    fun add(note: RelativePath) {
        held += note
    }

    fun glance(note: RelativePath) {
        outlined += note
    }

    fun addBlank(note: RelativePath) {
        blank += note
    }

    fun addEmpty(name: String) {
        empty += name
    }
}
