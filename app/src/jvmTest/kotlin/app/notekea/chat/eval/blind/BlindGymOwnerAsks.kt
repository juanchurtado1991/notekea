package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindGymOwnerAsks {
    val all = listOf(
        ask(
            "push the technician visit back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("rower", "rig")
        ),
        ask(
            "cancel priya's PT session",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("snatch", "strength test")
        ),
        ask(
            "set ryan's hourly rate to 36",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Okafor", "Delgado")
        ),
        ask(
            "ryan is covering jess's saturday 8am class this week, put that on his page",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Okafor", "Delgado")
        ),
        ask(
            "add a task to the budget note: double-check the marketing line",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "link jess's note from the schedule",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "mark marcus's invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "move the saturday class to 11:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Community", "Olympic")
        ),
        answer(
            "how many days until ryan delgado's cpr card expires?",
            Kind.AMBIGUOUS,
            listOf("read", "date", "answer"),
            computed = listOf("21 days")
        ),
        answer(
            "how many hours did both ryans coach in october combined?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("110")
        ),
        change(
            "in the event budget change t-shirts to 1240",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("T-shirts", "1240")
        ),
        change(
            "move the rig bolts inspection to 2026-11-20 same time",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("rig", "2026-11-20", "13:30")
        ),
        change(
            "mark both of marcus's unpaid invoices as paid",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("INV-1042", "INV-1047")
        )
    )
}
