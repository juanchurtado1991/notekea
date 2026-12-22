package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the care home vault cannot settle, then traps whose words do settle them. */
internal object BlindCareHomeAsks {
    val all = listOf(
        ask(
            "push the family meeting back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Kaye", "Booth")
        ),
        ask(
            "add to Margaret's note that she's joined the choir",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Booth", "Kaye")
        ),
        ask(
            "add £18 for refreshments to the budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("activities", "outings")
        ),
        ask(
            "log 3 more hours for Tom this month",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Ashby", "Reyes")
        ),
        ask(
            "mark the pending order as delivered",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("PlayWell", "Greenleaf")
        ),
        ask(
            "move the music booking to 3pm",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Ukuleles", "Delia")
        ),
        ask(
            "set the minibus booking to confirmed",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("garden centre", "christmas market")
        ),
        ask(
            "rename the budget note to Budget 2026-27",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("activities", "outings")
        ),
        answer(
            "how much is left in the activities budget?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("2635")
        ),
        answer(
            "what do both Margarets like doing?",
            Kind.AMBIGUOUS,
            listOf("read", "read", "answer"),
            listOf("knitting", "gardening")
        ),
        change(
            "mark the Brightcraft order that's still pending as delivered",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("SO-105", "delivered")
        ),
        change(
            "move Margaret Kaye's family meeting to 14:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Kaye", "14:00")
        ),
        change(
            "add a task to both Margarets' notes: follow up on the flu jab",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "add_task", "propose"),
            listOf("Margaret Booth", "Margaret Kaye")
        )
    )
}
