package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFounderAsks {
    val all = listOf(
        ask(
            "move my meeting with rachel to next thursday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Kim", "Duarte")
        ),
        ask(
            "set rachel's status to committed",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Kim", "Duarte")
        ),
        ask(
            "add a task to my pipeline note: chase everyone who went quiet",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "tick off the first item on my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "push the onsite to friday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Kai", "Nadia")
        ),
        ask(
            "move the pecan street call to monday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "append 'minutes sent to the board' to the board meeting note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "mark the pecan street invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "when's my next call with rachel kim?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("15:30"),
            lacks = listOf("10:00")
        ),
        answer(
            "how much are the two rachels putting in together?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("750")
        ),
        change(
            "add a task to my fundraising checklist: send the data room link to rachel kim",
            Kind.AMBIGUOUS,
            listOf("read", "add_task", "propose"),
            listOf("data room link")
        ),
        change(
            "mark both unpaid pecan street invoices as paid",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("INV-1059", "INV-1074")
        )
    )
}
