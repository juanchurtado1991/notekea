package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatExchange

data class ActionContext(
    val today: String,
    val openNote: String? = null,
    val latestNote: String? = null,
    val changedToday: List<String> = emptyList(),
    val folders: List<String> = emptyList(),
    val notes: List<String> = emptyList(),
    val properties: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val themes: List<String> = emptyList(),
    val history: List<ChatExchange> = emptyList(),
    val lastNotes: List<String> = emptyList(),
    val lastMade: List<String> = emptyList(),
    val lastProperties: List<String> = emptyList(),
    val searched: List<String> = emptyList(),
    val charts: List<String> = emptyList(),
    val language: String? = null,
    val working: String? = null,
    val asksBeforePages: Boolean = false,
    val waiting: List<ActionStep> = emptyList(),
    val done: List<ActionStep> = emptyList()
) {
    /** The last answer's charts are listed apart, so "add a step to the chart" is not taken for a note. */
    fun described(): String {
        // Kept apart from the vault's charts: under the same name they would hide them and list the last answer's
        // twice.
        val (lastCharts, lastOnes) =
            lastNotes.partition { it.endsWith(ChartFile.EXTENSION) }

        val chartNames = lastCharts.map(ChartFile::withoutExtension)

        return listOfNotNull(
            "Today: $today",
            working,
            // The open note is already in "where the person is"; said twice, it reads as the task's subject.
            openNote?.takeIf { working == null }?.let { "Open note: $it" },
            latestNote?.let { "Last changed note: $it" },
            listed("Notes of the last answer", lastOnes.map(::toldOf)),
            listed(CHARTS, chartNames),
            listed(VAULT_CHARTS, charts.map(ChartFile::withoutExtension)),
            "Notes changed today: ${changedToday.take(n = MAX_NAMES).joinToString().ifEmpty { "none" }}",
            listed("Folders", folders),
            listed("Notes", notes),
            listed("Properties", properties),
            listed("Tags", tags),
            listed("Themes", themes),
            history
                .takeIf { it.isNotEmpty() }
                ?.joinToString(
                    prefix = "Earlier in this chat:\n",
                    separator = "\n"
                ) { "Q: ${it.question}\nA: ${it.reply}" }
        ).joinToString("\n")
    }

    private fun toldOf(note: String): String {
        val name = nameOf(note)
        return if (note in lastMade && notes.count { nameOf(it) == name } < 2) name else note
    }

    private fun nameOf(path: String): String = path.substringAfterLast('/')

    private fun listed(label: String, names: List<String>): String? = names
        .takeIf { it.isNotEmpty() }
        ?.take(n = MAX_NAMES)
        ?.joinToString(prefix = "$label: ", separator = ", ")

    companion object {
        private const val MAX_NAMES = 60
        private const val VAULT_CHARTS = "Charts (put in a note by link, changed by make_chart)"
        private const val CHARTS =
            "Charts of the last answer (a chart is changed by make_chart, drawn again whole with its title)"

        fun foldersOf(paths: List<RelativePath>): List<String> = paths
            .flatMap { path -> path.ancestors.map { it.value } }
            .distinct()
            .sorted()
    }
}
