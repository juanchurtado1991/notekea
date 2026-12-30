package app.notekea.chat.eval

import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.AgentStep

/**
 * A task for [AgentEvalChatModelTest]: what is asked and what its end must hold, the problem found or null, and
 * what it tells the reliability report.
 */
class AgentEvalCase(
    val task: String,
    val traits: Reliability.Traits = Reliability.Traits(),
    val check: (end: AgentStep) -> String?
)

/**
 * The tasks agent mode is measured on, over the committed Sample Vault: each needs a look-up before it knows what to
 * change or say. A task that changes notes must end on a card that names them; one that asks must say the answer.
 */
object AgentEvalCases {
    private val VENEZUELAN = setOf("Arepas", "Black beans")
    private val UNFINISHED = setOf("Atomic Habits", "Sapiens")
    private val RATED_FIVE = setOf("Deep Work", "Dune", "The Pragmatic Programmer")
    private val HOME = setOf("Kitchen renovation", "Vendor call")

    val all = listOf(
        tags(
            "find my Venezuelan recipes and tag them with latin",
            "latin",
            VENEZUELAN
        ),
        tags(
            "tag the books I have not finished yet with to-read",
            "to-read",
            UNFINISHED
        ),
        tags("tag every book rated 5 with favorite", "favorite", RATED_FIVE),
        tags(
            "tag the notes about my home renovation with house",
            "house",
            HOME
        ),
        tags(
            "busca las recetas venezolanas y etiquétalas con latina",
            "latina",
            VENEZUELAN
        ),
        property(
            "set status done on the project that is on hold",
            "status",
            "Kitchen renovation"
        ),
        property(
            "mark the books I have finished with finished_on 2026-11-01",
            "finished_on",
            names = RATED_FIVE
        ),
        property(
            "give the soup recipe a rating of 4",
            "rating",
            "Tomato soup"
        ),
        property(
            "the Lisbon trip is now active: set its status",
            "status",
            "Trip to Lisbon"
        ),
        writes(
            "read my October meetings and write a note October meetings summary linking each",
            "October meetings summary"
        ),
        writes(
            "write a note Book ratings with a table of each book and its rating",
            "Book ratings"
        ),
        writes(
            "look at my open tasks and write a note This week with the ones due soonest",
            "This week"
        ),
        writes(
            "make a note Venezuelan dinner with a menu from my Venezuelan recipes",
            "Venezuelan dinner"
        ),
        writes(
            "escribe una nota Resumen de libros con lo que aprendí de cada libro",
            "Resumen de libros"
        ),
        task(
            "add a task to buy beans to the recipe that uses black beans",
            "Black beans"
        ),
        task(
            "add a task 'pack the bags' to the note about my trip",
            "Trip to Lisbon"
        ),
        task(
            "the kickoff meeting has an open task for Ana; add 'review the announcement' to that meeting",
            "2026-10-21 Kickoff"
        ),
        links("link the weekly menu to every recipe it uses", "Weekly menu"),
        links(
            "link the budget meeting to the project it talks about",
            "2026-10-24 Budget"
        ),
        moves(
            "create a folder Done projects and move the project that is on hold into it",
            "Kitchen renovation"
        ),
        moves(
            "move my Venezuelan recipes into a new folder Recipes/Venezuelan",
            names = VENEZUELAN
        ),
        says(
            "who owns the Notekea launch and when is it due?",
            listOf("Ana", "11-15")
        ),
        says("how many books have I finished, and which?", listOf("3")),
        says(
            "which meetings did Marta attend?",
            listOf("Kickoff", "Design review")
        ),
        says(
            "what is the budget of the kitchen renovation and who is the vendor?",
            listOf("4500", "Stone")
        ),
        says("how many servings do the arepas make?", listOf("6")),
        says(
            "how far am I in my reading challenge?",
            listOf("17", "24")
        ),
        says("when are the Lisbon flights to be booked?", listOf("11-20")),
        says(
            "¿qué libros tienen calificación 5?",
            listOf("Dune", "Deep Work")
        ),
        says("which tasks of the launch are still open?", emptyList())
    )

    internal fun tags(
        task: String,
        tag: String,
        names: Set<String>
    ) = AgentEvalCase(task) { end ->
        val tagged = namesIn(end, ActionKind.ADD_TAG) {
            it.tag?.removePrefix("#") == tag
        }

        if (tagged == names) null else "tagged $tagged with $tag, not $names: ${shown(end)}"
    }

    internal fun property(
        task: String,
        property: String,
        note: String? = null,
        names: Set<String> = setOfNotNull(note)
    ) = AgentEvalCase(task) { end ->
        val set = namesIn(end, ActionKind.SET_PROPERTY) { it.property == property }
        if (set == names) null else "set $property on $set, not $names: ${shown(end)}"
    }

    internal fun writes(task: String, title: String) = AgentEvalCase(task) { end ->
        val steps = (end as? AgentStep.Proposed)?.steps.orEmpty()

        val written = steps.firstOrNull {
            it.title.equals(title, true) && it.content.isNotEmpty()
        }

        when {
            written == null -> "no note $title written: ${shown(end)}"
            written.content.sumOf { it.text.length } < MIN_TEXT -> "$title is almost empty"
            else -> null
        }
    }

    internal fun task(task: String, note: String) = AgentEvalCase(task) { end ->
        val isAdded = note in namesIn(end, ActionKind.ADD_TASK)
        if (isAdded) null else "no task added to $note: ${shown(end)}"
    }

    internal fun links(task: String, note: String) = AgentEvalCase(task) { end ->
        val steps = (end as? AgentStep.Proposed)?.steps.orEmpty()

        val isLinked = steps.any { it.kind == ActionKind.LINK_NOTES && note in it.names() } ||
            steps.any {
                it.kind == ActionKind.APPEND_TEXT &&
                    note in it.names() &&
                    "[[" in it.text.orEmpty()
            }

        if (isLinked) null else "$note links nothing: ${shown(end)}"
    }

    internal fun moves(
        task: String,
        note: String? = null,
        names: Set<String> = setOfNotNull(note)
    ) = AgentEvalCase(task) { end ->
        val moved = namesIn(end, ActionKind.MOVE)
        if (moved == names) null else "moved $moved, not $names: ${shown(end)}"
    }

    internal fun says(task: String, words: List<String>) = AgentEvalCase(task) { end ->
        val summary = (end as? AgentStep.Finished)?.summary
        val missing = words.filterNot { summary.orEmpty().contains(it, true) }

        when {
            summary.isNullOrBlank() -> "no answer: ${shown(end)}"
            missing.isNotEmpty() -> "the answer misses $missing: $summary"
            else -> null
        }
    }

    /** The names of the notes [end]'s card gives the steps of [kind] that [keep] keeps. */
    private fun namesIn(
        end: AgentStep,
        kind: ActionKind,
        keep: (ActionStep) -> Boolean = { true }
    ): Set<String> {
        val steps = (end as? AgentStep.Proposed)?.steps.orEmpty()

        return steps
            .filter {
                it.kind == kind && keep(it)
            }.flatMap { it.names() }
            .toSet()
    }

    private fun ActionStep.names(): List<String> = notes.map { it.nameWithoutExtension }

    private fun shown(end: AgentStep): String = when (end) {
        is AgentStep.Proposed -> end.steps.joinToString { "${it.kind.written} ${it.names()}" }
        else -> end.toString().take(SHOWN_CHARS)
    }

    private const val MIN_TEXT = 80
    private const val SHOWN_CHARS = 200
}
