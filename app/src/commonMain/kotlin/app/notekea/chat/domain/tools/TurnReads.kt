package app.notekea.chat.domain.tools

import app.notekea.core.notes.domain.RelativePath

/**
 * What a turn read: notes with text, notes without, and unread notes on the topic of one read that write the task's
 * words ([related]).
 */
class TurnReads {
    private val held = mutableListOf<RelativePath>()
    private val blank = mutableListOf<RelativePath>()
    private val empty = mutableListOf<String>()
    private val topic = mutableListOf<RelativePath>()
    private val outlined = mutableListOf<RelativePath>()
    private val written = mutableListOf<String>()

    val read: List<RelativePath> get() = held.distinct()

    /** What the notes read say. */
    val texts: List<String> get() = written.toList()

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

    val related: List<RelativePath> get() = topic.distinct() - opened

    fun relate(notes: List<RelativePath>) {
        topic += notes
    }

    fun add(note: RelativePath, text: String = "") {
        held += note
        written += text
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
