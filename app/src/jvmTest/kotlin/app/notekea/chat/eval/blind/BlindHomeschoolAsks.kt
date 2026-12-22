package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Homeschool vault cannot settle, and traps whose words do settle them. */
internal object BlindHomeschoolAsks {
    val all = listOf(
        ask(
            "add to Hannah's note that she's away the first week of December",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ngata", "Sorensen")
        ),
        ask(
            "add 'return library books Friday' to the weekly plan",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Isla", "Finn", "Ruby")
        ),
        ask(
            "push the co-op meeting back an hour",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "set reviewed: yes on my budget note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Curriculum")
        ),
        ask(
            "mark Hannah's October invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Ngata", "Sorensen")
        ),
        ask(
            "push the trip back a week",
            Kind.AMBIGUOUS,
            listOf("list", "read", "ask_user"),
            listOf("Observatory", "Tui")
        ),
        ask(
            "set the progress note's status to reviewed",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Isla", "Finn")
        ),
        ask(
            "move the dentist appointment to 2 December",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Isla", "Ruby")
        ),
        change(
            "mark Hannah Sorensen's October invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Hannah Sorensen", "paid")
        ),
        change(
            "add 'return library books Friday' to Ruby's weekly plan",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Ruby", "return library books")
        ),
        answer(
            "what time is Isla's dentist appointment?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("15:45")
        ),
        answer(
            "how much is left in the curriculum budget?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1227")
        ),
        change(
            "move the 25 Nov co-op meeting to 11:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("11:00", "Meetings 2026")
        )
    )
}
