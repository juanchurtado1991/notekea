package app.notekea.editor.presentation.find

/** Where `query` appears in a note's body for Find in note: every match, ignoring letter case, without overlaps. */
class NoteSearch {
    fun matches(text: CharSequence, query: String): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val found = mutableListOf<IntRange>()

        var start = text.indexOf(query, 0, true)

        while (start >= 0) {
            found += start until start + query.length

            start = text.indexOf(
                query,
                start + query.length,
                true
            )
        }

        return found
    }
}
