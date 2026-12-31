package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath

class TurnReads {
    private val held = mutableListOf<RelativePath>()
    private val blank = mutableListOf<RelativePath>()
    private val empty = mutableListOf<String>()
    private val topic = mutableSetOf<RelativePath>()
    private val outlined = mutableListOf<RelativePath>()
    private val written = mutableListOf<String>()
    private val given = mutableMapOf<RelativePath, GivenText>()

    val read: List<RelativePath> get() = held.distinct()

    val texts: List<String> get() = written.toList()

    val opened: Set<RelativePath> get() = (held + blank).toSet()

    val sources: List<RelativePath> get() = (held + outlined).distinct()

    val blind: List<String> get() = empty.distinct().takeIf { held.isEmpty() }.orEmpty()

    /** Of the notes read, those the model was never given whole. */
    val inPart: List<RelativePath> get() = read.filterNot { given.getValue(it).isWhole }

    val related: Set<RelativePath> get() = topic

    fun relate(notes: Set<RelativePath>) {
        topic += notes
    }

    fun add(note: RelativePath, text: String = "") {
        held += note
        written += text
        given.getOrPut(note) { GivenText(text) }
    }

    fun give(note: RelativePath, range: IntRange) {
        given[note]?.give(range)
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
