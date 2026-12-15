package app.notekea.chat.domain.tool

import app.notekea.core.notes.domain.RelativePath

/**
 * What a turn read: the notes that held text (what a note it writes is written from), those that held none, and the
 * unread notes about the topic of one read that write the task's words ([related], `docs/agent-figures.md`).
 */
class TurnReads {
    private val held = mutableListOf<RelativePath>()
    private val empty = mutableListOf<String>()
    private val topic = mutableListOf<RelativePath>()
    private val outlined = mutableListOf<RelativePath>()

    /** The notes read so far that held text. */
    val read: List<RelativePath> get() = held.distinct()

    /** The notes a note written may be written from: read, or outlined (the writer reads them whole). */
    val sources: List<RelativePath> get() = (held + outlined).distinct()

    /** The notes only outlined, their headings seen and not what they say. */
    val glanced: List<RelativePath> get() = outlined.distinct().filterNot {
        it in held
    }

    /** The notes read that held no text, when none read held any: what a note would be written blind from. */
    val blind: List<String> get() = empty.distinct().takeIf { held.isEmpty() }.orEmpty()

    /** The notes about the topic of the ones read, not read yet. */
    val related: List<RelativePath> get() = topic.distinct().filterNot {
        it in held
    }

    /** The notes read because one read was about them too, not because the task or a search led to them. */
    val linkedOnly: List<RelativePath> get() = topic.distinct().filter {
        it in held
    }

    fun relate(notes: List<RelativePath>) {
        topic += notes
    }

    fun add(note: RelativePath) {
        held += note
    }

    fun glance(note: RelativePath) {
        outlined += note
    }

    fun addEmpty(name: String) {
        empty += name
    }
}
