package app.notekea.feature.chat.domain.context

data class WorkContext(
    val place: WorkPlace,
    val name: String = "",
    val section: String? = null,
    val selected: String? = null
) {
    /** Said only as what "here" and "this" mean: read as the task's subject, an open folder took over new notes. */
    fun described(): String {
        val where = listOf(place.said, name)
            .filter { it.isNotBlank() }
            .joinToString(" ")

        val at = section?.let { ", at the section \"$it\"" }.orEmpty()

        val chosen = selected
            ?.take(MAX_SELECTED)
            ?.let { " They selected this text: \"$it\"." }
            .orEmpty()

        return "What \"here\" or \"this\" means, if the task says so (never what the task is about): $where$at.$chosen"
    }

    companion object {
        const val MAX_SELECTED = 1_500
    }
}
