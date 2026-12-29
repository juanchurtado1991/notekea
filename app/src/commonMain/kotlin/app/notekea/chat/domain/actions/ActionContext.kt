package app.notekea.chat.domain.actions

import app.notekea.chat.domain.ChatExchange
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/**
 * What the plan may name, by name only: [today], the [openNote], [folders], the [notes] closest to the request,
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
    // Those of the last answer's notes it made: told by their names, as the person has just read them on the card.
    val lastMade: List<String> = emptyList(),
    // The properties the last answer set, given to its tools only.
    val lastProperties: List<String> = emptyList(),
    // The chat's earlier searches of the web and the requests they were for, given to its checks only.
    val searched: List<String> = emptyList(),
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
     * The context as the model reads it, a line each. The last answer's charts are said apart, so "add a step to the
     * chart" is not taken for a note.
     */
    fun described(): String {
        // The last answer's charts apart from the vault's: named [charts] too, they would hide the vault's and list
        // the last answer's twice.
        val (lastCharts, lastOnes) =
            lastNotes.partition { it.endsWith(ChartFile.EXTENSION) }

        val chartNames = lastCharts.map(ChartFile::withoutExtension)

        return listOfNotNull(
            "Today: $today",
            working,
            // Where the person is says the open note already, as what "this note" means: said twice, it reads as the
            // task's subject.
            openNote?.takeIf { working == null }?.let { "Open note: $it" },
            latestNote?.let { "Last changed note: $it" },
            listed("Notes of the last answer", lastOnes.map(::toldOf)),
            listed(CHARTS, chartNames),
            listed(
                VAULT_CHARTS,
                charts.map(ChartFile::withoutExtension)
            ),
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

    // A path when another note has the name.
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

        /** Every folder of [paths] up to the vault's root: Projects holds only Projects/Garden, yet may be named. */
        fun foldersOf(paths: List<RelativePath>): List<String> = paths
            .flatMap { path -> path.ancestors.map { it.value } }
            .distinct()
            .sorted()
    }
}
