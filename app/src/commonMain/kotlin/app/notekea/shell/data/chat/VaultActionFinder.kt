package app.notekea.shell.data.chat

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionProblem
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.FoundNotes
import app.notekea.chat.domain.plan.FoundRow
import app.notekea.chat.domain.plan.TaskMatch
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryTranslation
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.SetPropertyUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.query.domain.VaultQuery
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tasks.domain.TaskGrouping
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskView
import app.notekea.tasks.domain.TaskWhen
import kotlin.time.Clock

/**
 * What the chat's actions find and the writes that go through the features' own use cases (3.8, 3.9): notes by
 * their properties through the query of 2.10, tasks through the Tasks tab's list of 2.11, notes without tags and broken
 * links from the note cache, a property or a tag set, a task checked.
 */
class VaultActionFinder(
    private val translateQuery: TranslateQueryUseCase,
    private val buildCatalog: BuildQueryCatalogUseCase,
    private val runQuery: RunQueryUseCase,
    private val queryYaml: QueryYaml,
    private val listTasks: ListTasksUseCase,
    private val setTaskDone: SetTaskDoneUseCase,
    private val setPropertyUseCase: SetPropertyUseCase,
    private val noteTextCache: NoteTextCache,
    private val linkFinder: LinkFinder,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    suspend fun find(
        vaultPath: String,
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> {
        return when (step.kind) {
            ActionKind.FIND_NOTES -> query(
                request = step.request ?: step.text.orEmpty(),
                notes = notes
            )

            ActionKind.SHOW_TASKS -> Outcome.Success(
                value = tasks(
                    step = step,
                    notes = notes
                )
            )

            ActionKind.LIST_UNTAGGED -> Outcome.Success(value = untagged(notes = notes))

            ActionKind.LIST_BROKEN_LINKS -> Outcome.Success(
                value = brokenLinks(
                    vaultPath = vaultPath,
                    notes = notes
                )
            )

            else -> Outcome.Success(value = FoundNotes())
        }
    }

    private suspend fun query(
        request: String,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> {
        val catalog = buildCatalog(notes = notes)

        val query = when (
            val translated =
                translateQuery(request = request, catalog = catalog, today = today().iso)
        ) {
            is QueryTranslation.Query -> translated.query

            is QueryTranslation.UnknownProperty -> return Outcome.Failure(
                error = ActionProblem.UnknownQuery(property = translated.property)
            )

            QueryTranslation.Failed ->
                return Outcome.Failure(error = ActionProblem.UnknownQuery(property = null))
        }

        // No filter and no order chooses nothing: every note came back as if it matched ("projects with open
        // tasks", which no property says).
        if (query.filters.isEmpty() && query.sort == null) {
            return Outcome.Failure(error = ActionProblem.UnknownQuery(property = null))
        }

        val result = runQuery(
            query = query,
            notes = notes
        )

        val nearby = if (result.rows.isEmpty()) nearbyOf(query, notes) else emptyList()

        return Outcome.Success(
            value = FoundNotes(
                columns = result.columns,
                rows = result.rows.map { row ->
                    FoundRow(
                        note = row.path,
                        cells = row.cells.map { cellOf(it) }
                    )
                },
                query = queryYaml.write(query = query),
                nearby = nearby
            )
        )
    }

    // The properties the notes the query's folder and tag filters choose do have, most written first; none when it
    // has no such filter, as the whole vault's would tell nothing.
    private fun nearbyOf(
        query: VaultQuery,
        notes: Collection<NoteEntry>
    ): List<String> {
        val scope = query.filters.filter { it.property.isEmpty() }
        if (scope.isEmpty()) return emptyList()

        val chosen = runQuery(
            query = VaultQuery(filters = scope),
            notes = notes
        )
            .rows
            .map { it.path }
            .toSet()

        return notes
            .filter {
                it.file.path in chosen
            }
            .flatMap { note ->
                note
                    .metadata
                    .properties
                    .map { it.key }
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(n = MOST_NEARBY)
    }

    private fun tasks(
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): FoundNotes {
        // A period of no name here is no period: its tasks were every open task, shown under that name (T14).
        val named = step
            .period
            ?.lowercase()
            ?.takeIf {
                it in PERIODS
            }

        val period = PERIODS[named]

        val view = TaskView(
            grouping = TaskGrouping.DATE,
            folder = step.folder?.value,
            tag = step.tag,
            showsDone = period == TaskWhen.DONE
        )

        val rows = listTasks(
            view = view,
            notes = notes.filter {
                step.notes.isEmpty() || it.file.path in step.notes
            },
            today = today()
        )
            .groups
            .flatMap { it.rows }
            .filter {
                period == null || it.due == period
            }

        return FoundNotes(
            isTasks = true,
            period = named,
            rows = rows.map {
                FoundRow(
                    note = it.path,
                    cells = listOf(it.task.text),
                    line = it.task.stateIndex,
                    date = it.task.date,
                    due = it
                        .due
                        .name
                        .lowercase()
                        .replace(
                            oldChar = '_',
                            newChar = ' '
                        )
                )
            }
        )
    }

    private fun untagged(notes: Collection<NoteEntry>): FoundNotes = FoundNotes(
        rows = notes
            .filter {
                it.metadata.tags.isEmpty() && it.metadata.textTags.isEmpty()
            }
            .sortedBy {
                it
                    .file
                    .path
                    .value
                    .lowercase()
            }
            .map { FoundRow(note = it.file.path) }
    )

    private suspend fun brokenLinks(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): FoundNotes {
        val resolver = LinkResolver(notePaths = notes.map { it.file.path })

        val texts = noteTextCache.textsOf(
            vaultPath = vaultPath,
            notes = notes
        )

        val rows = notes.flatMap { note ->
            val text = texts[note.file.path]?.body.orEmpty()

            linkFinder
                .find(markdown = text)
                .filter {
                    resolver.resolve(
                        link = it,
                        source = note.file.path
                    ) == null
                }
                .map {
                    FoundRow(
                        note = note.file.path,
                        cells = listOf(it.target)
                    )
                }
        }

        return FoundNotes(rows = rows)
    }

    /** Sets the step's property, or adds its tag to the note's tags, and returns what was written. */
    suspend fun setProperty(
        vaultPath: String,
        step: ActionStep,
        path: RelativePath,
        notes: Collection<NoteEntry>
    ): NoteRewrite? {
        if (step.kind == ActionKind.ADD_TAG) {
            return setPropertyUseCase.withTag(
                vaultPath = vaultPath,
                path = path,
                tag = step.tag.orEmpty()
            )
        }

        val property = NoteProperty(
            key = step.property.orEmpty(),
            value = valueOf(text = step.value.orEmpty())
        )

        return setPropertyUseCase(
            vaultPath = vaultPath,
            path = path,
            property = property
        )
    }

    /**
     * Checks the open task of [tasks], the note's as it is now, that the step's words mean ([TaskMatch]), and returns
     * what was written. Several that read alike are no choice of the app's: the first of them was ticked (A7).
     */
    suspend fun completeTask(
        vaultPath: String,
        step: ActionStep,
        tasks: List<NoteTask>
    ): Outcome<NoteRewrite, ActionProblem> {
        val path = step.notes.firstOrNull()
        val unknown = Outcome.Failure(error = ActionProblem.UnknownTask(text = step.text.orEmpty()))

        val match = TaskMatch.of(
            tasks = tasks,
            wanted = step.text.orEmpty()
        )

        if (path == null || match !is TaskMatch.One) return unknown

        val done = setTaskDone(
            vaultPath = vaultPath,
            row = TaskRow(
                path = path,
                task = match.task,
                due = TaskWhen.NO_DATE
            )
        )

        return done?.let { Outcome.Success(value = it) } ?: unknown
    }

    private fun valueOf(text: String): PropertyValue {
        val trimmed = text.trim()

        val date = ISO_DATE
            .matchEntire(input = trimmed)
            ?.destructured
            ?.let { (year, month, day) ->
                CalendarDate(
                    year = year.toInt(),
                    month = month.toInt(),
                    day = day.toInt()
                ).takeIf { it.isValid }
            }

        return when {
            trimmed.equals("true", ignoreCase = true) -> PropertyValue.Checkbox(isChecked = true)
            trimmed.equals("false", ignoreCase = true) -> PropertyValue.Checkbox(isChecked = false)
            PLAIN_NUMBER.matches(input = trimmed) -> PropertyValue.Number(text = trimmed)
            date != null -> PropertyValue.Date(date = date)
            else -> PropertyValue.Text(text = trimmed)
        }
    }

    private fun cellOf(property: NoteProperty?): String = when (val value = property?.value) {
        null -> ""
        is PropertyValue.Text -> value.text
        is PropertyValue.Number -> value.text
        is PropertyValue.Checkbox -> value.isChecked.toString()
        is PropertyValue.Date -> value.date.iso
        is PropertyValue.Items -> value.items.joinToString()
        is PropertyValue.Other -> value.source
    }

    private fun today(): CalendarDate = CalendarDate.today(
        localCalendar = localCalendar,
        clock = clock
    )

    private companion object {
        const val MOST_NEARBY = 12

        // Written bare only as a plain decimal: "08001", "+34600111222", "1e5" or "NaN" stay text, as a YAML reader
        // drops the zero or the plus, or reads another number (A8).
        val PLAIN_NUMBER = Regex(pattern = "-?(0|[1-9]\\d*)(\\.\\d+)?")
        val ISO_DATE = Regex(pattern = "(\\d{4})-(\\d{2})-(\\d{2})")
        val PERIODS = mapOf(
            "overdue" to TaskWhen.OVERDUE,
            "today" to TaskWhen.TODAY,
            "this week" to TaskWhen.THIS_WEEK,
            "later" to TaskWhen.LATER,
            "no date" to TaskWhen.NO_DATE,
            "done" to TaskWhen.DONE,
            // As a small model may leave them, in the request's Spanish.
            "vencidas" to TaskWhen.OVERDUE,
            "atrasadas" to TaskWhen.OVERDUE,
            "hoy" to TaskWhen.TODAY,
            "esta semana" to TaskWhen.THIS_WEEK,
            "después" to TaskWhen.LATER,
            "sin fecha" to TaskWhen.NO_DATE,
            "hechas" to TaskWhen.DONE,
            "terminadas" to TaskWhen.DONE
        )
    }
}
