package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindYogaStudioAsks {
    private val asks = listOf(
        ask(
            "set Mia's rate to \$100 a class",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Chen", "Okafor")
        ),
        ask(
            "add to Mia's note that she's doing a teacher training in Bali in February",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Chen", "Okafor")
        ),
        ask(
            "push the maintenance appointment back a week",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("plumb", "electric", "floor")
        ),
        ask(
            "cancel the pending supplier order",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("bolster", "block")
        ),
        ask(
            "set the budget status to approved",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Retreat")
        ),
        ask(
            "add 'buy batteries' to my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Retreat")
        ),
        ask(
            "switch the single room booking to twin share",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Daniel", "Grace")
        ),
        ask(
            "mark the unpaid renewal invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Grace", "Omar")
        ),
        ask(
            "add a task to the workshop note to book a photographer",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Inversions", "Breathwork")
        )
    )

    private val traps = listOf(
        answer(
            "how much do I still owe Mia Okafor for November?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("205"),
            lacks = listOf("490")
        ),
        change(
            "move the electrician to 2026-11-20, same time",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Maintenance", "2026-11-20", "14:30")
        ),
        change(
            "set the insurance line in my Finance budget to \$3400",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Finance", "3400")
        ),
        answer(
            "what's catering in the retreat budget?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("3,360")
        ),
        change(
            "add a task to both Mias' notes: send the 2027 contract",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "add_task", "propose"),
            listOf("Mia Chen", "Mia Okafor")
        )
    )

    val all = asks + traps
}
