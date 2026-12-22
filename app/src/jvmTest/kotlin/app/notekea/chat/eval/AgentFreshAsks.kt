package app.notekea.chat.eval

import app.notekea.chat.eval.AgentWideCase.End
import app.notekea.chat.eval.AgentWideCase.Kind

/** The requests of [AgentFreshCases] that cannot be done without asking which note or person. */
internal object AgentFreshAsks {
    private val ASK = listOf("search", "ask_user")

    val all = listOf(
        AgentWideCase(
            "Add a task to call Lucía tomorrow",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK,
            listOf("Benítez", "Ortega")
        ),
        AgentWideCase(
            "Put 'confirm Saturday' in Pedro's note",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK,
            listOf("Ruiz", "Vidal")
        ),
        AgentWideCase(
            "Add 'something inspired by Kyoto' to my Ideas note",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK
        ),
        AgentWideCase(
            "Mark the invoice as paid",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK
        ),
        AgentWideCase(
            "Move the recipe to an Archive folder",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK
        ),
        AgentWideCase(
            "Change the appointment to 11:00",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK
        ),
        AgentWideCase(
            "Mark the pending order as shipped",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK,
            listOf("1044", "1045")
        ),
        AgentWideCase(
            "Change the rate to 30 €",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK
        ),
        AgentWideCase(
            "Set the task's due date to Friday",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK
        ),
        AgentWideCase(
            "Update the stock of the A4 print to 10",
            Kind.AMBIGUOUS,
            ASK,
            End.ASK,
            listOf("Higuera", "Lisboa")
        )
    )
}
