package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, and traps whose words settle them, in Blind Housing Coop. */
internal object BlindHousingCoopAsks {
    val all = listOf(
        ask(
            "add a line Contingency 5000 to the budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("renovation")
        ),
        ask(
            "add a task to give Anna back her ladder",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Berger", "Novak")
        ),
        ask(
            "Anna has a new email, anna.k@posteo.at, update her note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Berger", "Novak")
        ),
        ask(
            "move the elevator appointment to 2026-11-20, same time",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("inspection", "cable")
        ),
        ask(
            "mark the open contractor invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Dachwerk", "Kaminski")
        ),
        ask(
            "in the minutes change the stairwell windows vote to 13 in favour",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user")
        ),
        ask(
            "the leak is fixed, close the request",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("sink", "attic")
        ),
        ask(
            "set the insurance policy's renewal to 2027-12-31",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("building", "liability")
        ),
        ask(
            "push the garden committee meeting to 19:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("planting", "tool shed")
        ),
        answer(
            "how much is building insurance in next year's operating budget?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("6840")
        ),
        answer(
            "which units are both Annas in?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Berger", "Novak", "3B", "5A")
        ),
        change(
            "the board approved Anna Novak's balcony screen, tag her note #approved",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "propose"),
            listOf("Anna Novak", "approved")
        ),
        change(
            "the Lift-Tec invoice is paid, mark it",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Contractor invoices", "Lift-Tec")
        ),
        change(
            "the plumber fixed the leak in 1A, close that request",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Requests log", "R-31")
        )
    )
}
