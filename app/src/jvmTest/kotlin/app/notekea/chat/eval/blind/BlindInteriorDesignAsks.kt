package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindInteriorDesignAsks {
    val all = listOf(
        ask(
            "add a line for a £600 rug to the budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hampstead", "Islington", "Clapham")
        ),
        ask(
            "move my meeting with ravi to 15:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("10:30", "11:00", "10:00")
        ),
        ask(
            "add a task to chase Patel about the unpaid invoice",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Ravi", "Meera")
        ),
        ask(
            "move dan's clapham slot to 2026-11-27",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Whelan", "Okafor")
        ),
        ask(
            "change the due date of the fenwick order for hampstead to 2026-12-01",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Orbit", "Arc")
        ),
        ask(
            "mark the pending linden order as delivered",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Oat", "Fern", "Teal")
        ),
        ask(
            "set dan's day rate to £340",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Okafor", "Whelan")
        ),
        ask(
            "add 3 m of piping cord from linden to the orders note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hampstead", "Islington", "Clapham")
        ),
        answer(
            "how much have I invoiced Ravi Patel this year?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("5930")
        ),
        answer(
            "when's dan whelan coming to the islington flat?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("wardrobe")
        ),
        change(
            "move both pending fenwick orders on hampstead to 2026-12-01",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Orbit", "wall lights", "2026-12-01")
        ),
        change(
            "add a task to the islington budget: review the contractor overspend",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Islington", "contractor overspend")
        ),
        change(
            "move my 2026-11-28 meeting with ravi to 15:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("15:00", "Hampstead")
        )
    )
}
