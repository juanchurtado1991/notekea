package app.notekea.core.notes.domain

/**
 * Splits a body by its outline headings; a heading's path holds the lower-level headings still open above it. Blank
 * text before the first heading makes no section.
 */
class NoteSections(private val outlineFinder: OutlineFinder) {
    fun of(body: String): List<NoteSection> {
        val headings = outlineFinder.headings(body)
        val open = ArrayDeque<Pair<Int, String>>()

        val paths = headings.map { heading ->
            while (open.lastOrNull()?.let { it.first >= heading.level } == true) open.removeLast()
            open.addLast(heading.level to heading.text)
            open.map { it.second }
        }

        val starts = listOf(0) + headings.map { it.offset }
        val ends = headings.map { it.offset } + body.length

        return starts
            .indices
            .map { index ->
                val headingPath = if (index == 0) emptyList() else paths[index - 1]

                NoteSection(
                    headingPath,
                    starts[index] until ends[index]
                )
            }.filter { section -> body.substring(section.range).isNotBlank() }
    }
}
