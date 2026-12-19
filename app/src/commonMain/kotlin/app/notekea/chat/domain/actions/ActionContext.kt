package app.notekea.chat.domain.actions

import app.notekea.chat.domain.ChatExchange
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/**
 * What the plan may name, by name only (3.9): [today], the [openNote], [folders], the [notes] closest to the request,
 * [properties], [tags], [themes], the chat so far ([history]), its last answer's notes ([lastNotes]), where the person
 * is ([working]) and whether pages found wait for them ([asksBeforePages]).
 */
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
    // The properties the last answer set, given to its tools only.
    val lastProperties: List<String> = emptyList(),
    // The vault's charts by path: files apart from its notes, never among them.
    val charts: List<String> = emptyList(),
    val language: String? = null,
    val working: String? = null,
    val asksBeforePages: Boolean = false,
    // The changes of the card this turn's one replaces, given to its checks only.
    val waiting: List<ActionStep> = emptyList(),
    // The changes done already of the request this turn goes on with, which are not asked again.
    val done: List<ActionStep> = emptyList()
) {
    /**
     * The context as the model reads it, a line each. The last answer's charts are said apart: "add a step to the
     * chart" appended to a chart named as a note was refused (dogfood 2026-12-08).
     */
    fun described(): String {
        // The last answer's charts apart from the vault's: named [charts] too, they hid the vault's, never listed,
        // and listed the last answer's twice (the review of 2026-12-19, T10).
        val (lastCharts, lastOnes) =
            lastNotes.partition { it.endsWith(suffix = ChartFile.EXTENSION) }

        val chartNames = lastCharts.map { it.removeSuffix(suffix = ChartFile.EXTENSION) }

        return listOfNotNull(
            "Today: $today",
            working,
            // Where the person is says the open note already, as what "this note" means: said twice, it read as the
            // task's subject (the developer's smoke of 2026-12-14).
            openNote?.takeIf { working == null }?.let { "Open note: $it" },
            latestNote?.let { "Last changed note: $it" },
            listed(label = "Notes of the last answer", names = lastOnes),
            listed(label = CHARTS, names = chartNames),
            listed(
                label = VAULT_CHARTS,
                names = charts.map { it.removeSuffix(suffix = ChartFile.EXTENSION) }
            ),
            "Notes changed today: ${changedToday.take(n = MAX_NAMES).joinToString().ifEmpty { "none" }}",
            listed(label = "Folders", names = folders),
            listed(label = "Notes", names = notes),
            listed(label = "Properties", names = properties),
            listed(label = "Tags", names = tags),
            listed(label = "Themes", names = themes),
            history
                .takeIf { it.isNotEmpty() }
                ?.joinToString(
                    prefix = "Earlier in this chat:\n",
                    separator = "\n"
                ) { "Q: ${it.question}\nA: ${it.reply}" }
        ).joinToString(separator = "\n")
    }

    private fun listed(label: String, names: List<String>): String? = names
        .takeIf { it.isNotEmpty() }
        ?.take(n = MAX_NAMES)
        ?.joinToString(prefix = "$label: ", separator = ", ")

    companion object {
        private const val MAX_NAMES = 60
        private const val VAULT_CHARTS = "Charts (put in a note by link, changed by make_chart)"
        private const val CHARTS =
            "Charts of the last answer (a chart is changed by make_chart, drawn again whole with its title)"

        /** Every folder of [paths] up to the vault's root: Projects holds only Projects/Garden, yet may be named. */
        fun foldersOf(paths: List<RelativePath>): List<String> = paths
            .flatMap { path ->
                generateSequence(seed = path.parent) { it.parent }
                    .takeWhile { !it.isRoot }
                    .map { it.value }
            }
            .distinct()
            .sorted()
    }
}
