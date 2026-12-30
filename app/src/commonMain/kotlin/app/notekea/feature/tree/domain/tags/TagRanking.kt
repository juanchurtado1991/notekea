package app.notekea.feature.tree.domain.tags

import app.notekea.core.notes.domain.files.NoteEntry

class TagRanking {
    fun byUse(notes: Collection<NoteEntry>): List<String> = notes
        .flatMap { it.allTags.distinct() }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() }
        ).map { it.key }
}
