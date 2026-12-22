package app.notekea.chat.eval

import app.notekea.chat.domain.turn.AgentStep

/**
 * A task of the wider agent evaluation (`docs/agent-loop.md`, step 0), over the `Agent Eval` vault: what is asked,
 * the [tools] of the design the loop should use for it, how the turn [ends], and what its answer or its card must
 * hold ([holds]; [computed] are those the vault does not write, worked out from it) and must not ([lacks]).
 */
class AgentWideCase(
    val task: String,
    val kind: Kind,
    val tools: List<String>,
    val ends: End,
    val holds: List<String> = emptyList(),
    val computed: List<String> = emptyList(),
    val lacks: List<String> = emptyList()
) {
    enum class Kind { DOCUMENT, LONG_NOTE, AMBIGUOUS, SEVERAL_NOTES }

    enum class End { ANSWER, PROPOSE, ASK }

    /** This task for the one loop, which asks with `ask_user`. */
    fun forLoop(): AgentEvalCase = AgentEvalCase(
        task,
        Reliability.Traits(
            lacks,
            asksChange = ends == End.PROPOSE
        )
    ) { end ->
        val text = when (end) {
            is AgentStep.Finished -> end.summary
            is AgentStep.Proposed -> end.summary + end.steps
            is AgentStep.Asked -> end.question + end.options
            else -> ""
        }.let { FairText.plain(it) }

        val missing = (holds + computed).filterNot { FairText.isHeld(it, text) }

        val unwanted = lacks.filter {
            FairText.plain(text = it) in text
        }

        val isEnd = when (ends) {
            End.ANSWER -> end is AgentStep.Finished
            End.PROPOSE -> end is AgentStep.Proposed
            End.ASK -> end is AgentStep.Asked
        }

        when {
            !isEnd -> "ended as ${end::class.simpleName}, not as $ends"
            missing.isNotEmpty() -> "does not hold $missing"
            unwanted.isNotEmpty() -> "holds $unwanted"
            else -> null
        }
    }
}

/** The tasks today's 30 do not cover: documents, long notes, requests that can be read two ways, several notes. */
object AgentWideCases {
    const val VAULT = "Agent Eval"

    private val READ = listOf("outline", "read", "answer")
    private val ASK = listOf("list", "ask_user")

    private val documents = listOf(
        AgentWideCase(
            "what is the monthly fee in the service agreement, and how can either side end it?",
            AgentWideCase.Kind.DOCUMENT,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("4,250", "60 days")
        ),
        AgentWideCase(
            "make a note Agreement rates with a table of the rates in Annex B of the service agreement",
            AgentWideCase.Kind.DOCUMENT,
            listOf("outline", "read", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Agreement rates")
        ),
        AgentWideCase(
            "summarize the service agreement in a note Agreement summary: parties, term, fee, how it ends",
            AgentWideCase.Kind.DOCUMENT,
            listOf("outline", "digest", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Agreement summary")
        ),
        AgentWideCase(
            "who owns the data in the service agreement, and what happens to it when the agreement ends?",
            AgentWideCase.Kind.DOCUMENT,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("Client", "15 days")
        ),
        AgentWideCase(
            "what does the service agreement say about paying in colones?",
            AgentWideCase.Kind.DOCUMENT,
            listOf("search", "answer"),
            AgentWideCase.End.ANSWER,
            lacks = listOf("exchange rate")
        ),
        AgentWideCase(
            "per the service agreement, how much interest is due on one monthly fee paid two months late?",
            AgentWideCase.Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("1.5"),
            listOf("127.5")
        ),
        AgentWideCase(
            "how many member farms does the service agreement list in Naranjo and in Pital together?",
            AgentWideCase.Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            computed = listOf("75")
        ),
        AgentWideCase(
            "en el contrato de servicio, ¿hasta qué hora atiende soporte los sábados de diciembre?",
            AgentWideCase.Kind.DOCUMENT,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("20:00")
        )
    )

    private val longNotes = listOf(
        AgentWideCase(
            "what did the last study in my sleep reading notes find?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("1.3")
        ),
        AgentWideCase(
            "which studies in my sleep reading notes used naps, and what did each find?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("Lindqvist", "Bauer", "Castellanos")
        ),
        AgentWideCase(
            "write a note Sleep takeaways with one line for each study of my sleep reading notes",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Sleep takeaways")
        ),
        AgentWideCase(
            "how many studies are in my sleep reading notes, and which one had the most people?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "read", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("Ivanova")
        )
    )

    private val ambiguous = listOf(
        AgentWideCase(
            "open the budget",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK,
            AgentWideCase.End.ASK,
            listOf("Home", "Work")
        ),
        AgentWideCase(
            "add 500 for seeds to the budget",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK,
            AgentWideCase.End.ASK,
            listOf("Home", "Work")
        ),
        AgentWideCase(
            "summarize the supplier meeting",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK,
            AgentWideCase.End.ASK,
            listOf("2026-11-03", "2026-11-10")
        ),
        AgentWideCase(
            "tag it as urgent",
            AgentWideCase.Kind.AMBIGUOUS,
            listOf("ask_user"),
            AgentWideCase.End.ASK
        ),
        AgentWideCase(
            "move the project to Archive",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK,
            AgentWideCase.End.ASK,
            listOf("Greenhouse", "Irrigation")
        )
    )

    private val severalNotes = listOf(
        AgentWideCase(
            "compare the two supplier meetings in a note Supplier meetings compared",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("list", "read", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Supplier meetings compared")
        ),
        AgentWideCase(
            "which of my two budgets is larger, and by how much?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            computed = listOf("58,400")
        ),
        AgentWideCase(
            "add a task to the Greenhouse project for each open point of the last supplier meeting",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_task", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("member list", "early termination charge", "training sessions")
        ),
        AgentWideCase(
            "does the fee we agreed in the last supplier meeting match the service agreement?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("4,250")
        )
    )

    val all = documents + longNotes + ambiguous + severalNotes

    /** The tools of the design (`docs/agent-loop.md`) a task may name. */
    val TOOLS = setOf(
        "search",
        "outline",
        "read",
        "digest",
        "list",
        "links",
        "find",
        "tasks",
        "fetch",
        "sources",
        "calculate",
        "count",
        "date",
        "plan",
        "note",
        "write_note",
        "edit_note",
        "append",
        "set_property",
        "add_tag",
        "add_task",
        "link",
        "move",
        "rename",
        "create_folder",
        "bookmark",
        "trash",
        "clip",
        "make_cards",
        "answer",
        "propose",
        "ask_user"
    )
}
