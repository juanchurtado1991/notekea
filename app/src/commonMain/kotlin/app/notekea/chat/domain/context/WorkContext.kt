package app.notekea.chat.domain.context

/**
 * What the person has open as they ask (the developer's choice of 2026-11-13: always, shown as a chip): the [place]
 * and its [name] (a note's or folder's path), the [section] the cursor is in and the text [selected], if any.
 */
data class WorkContext(
    val place: WorkPlace,
    val name: String = "",
    val section: String? = null,
    val selected: String? = null
) {
    /**
     * The context as the model reads it, one line, said as what "here" and "this" mean and nothing more: read as the
     * task's subject, an open folder named the notes made from an attachment and the folder they went to (the
     * developer's smoke of 2026-12-14).
     */
    fun described(): String {
        val where = listOf(place.said, name)
            .filter { it.isNotBlank() }
            .joinToString(separator = " ")

        val at = section?.let { ", at the section \"$it\"" }.orEmpty()

        val chosen = selected
            ?.take(n = MAX_SELECTED)
            ?.let { " They selected this text: \"$it\"." }
            .orEmpty()

        return "What \"here\" or \"this\" means, if the task says so (never what the task is about): $where$at.$chosen"
    }

    companion object {
        /** The most of a selection the model reads, and the chip shows a short start of it. */
        const val MAX_SELECTED = 1_500
    }
}
