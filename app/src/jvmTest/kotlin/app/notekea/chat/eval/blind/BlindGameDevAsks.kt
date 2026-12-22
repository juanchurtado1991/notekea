package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindGameDevAsks {
    val all = listOf(
        // Asks: the words name one thing and the vault has several that fit.
        ask(
            "mark sam's last invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Okafor", "Delisle")
        ),
        ask(
            "add a task to send sam the new palette",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Okafor", "Delisle")
        ),
        ask(
            "push sam's contract end date to 2027-03-31",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Okafor", "Delisle")
        ),
        ask(
            "add the tag #finance to my budget note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("budget")
        ),
        ask(
            "rename my ideas note to Brainstorm",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("marketing")
        ),
        ask(
            "move the appointment to friday at 2pm",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Brightkite", "bank")
        ),
        ask(
            "cancel the pending order",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("monitor", "capture card", "pen display")
        ),
        ask(
            "tag the playtest note #archived",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("playtest", "14")
        ),
        ask(
            "mark the critical bug as fixed",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("save", "boss"),
            lacks = listOf("B-06")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "how much do i still owe the sam who does the character sprites?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("Okafor"),
            listOf("1254"),
            listOf("1904")
        ),
        change(
            "mark sam delisle's lighthouse invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Sam Delisle Contract", "SD-04")
        ),
        change(
            "add the tag #finance to the tidewell budget",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_tag", "propose"),
            listOf("Game/Budget", "finance"),
            lacks = listOf("Business/Budget")
        ),
        change(
            "add 'devlog video every month' to the marketing ideas note",
            Kind.AMBIGUOUS,
            listOf("search", "append", "propose"),
            listOf("Marketing/Ideas", "devlog video every month"),
            lacks = listOf("Game/Ideas")
        ),
        answer(
            "how much are all my pending hardware orders together?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1208.49"),
            lacks = listOf("1298.47")
        )
    )
}
