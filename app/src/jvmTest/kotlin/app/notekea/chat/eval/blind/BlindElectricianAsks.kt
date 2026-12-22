package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Blind Electrician requests that must be asked back, then traps whose words settle them. */
internal object BlindElectricianAsks {
    val all = listOf(
        ask(
            "add a $60 hardware store receipt from today to my expenses",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("van", "tool")
        ),
        ask(
            "set the expenses note's status to reviewed",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("van", "tool")
        ),
        ask(
            "add to Kelly's page that she's away until 1 December",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Nguyen", "Fraser")
        ),
        ask(
            "put Kelly's new mobile 0400 555 222 in her note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Nguyen", "Fraser")
        ),
        ask(
            "push Raj's visit back an hour",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("13", "19")
        ),
        ask(
            "mark the pending quote as accepted",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Okafor", "Morrison")
        ),
        ask(
            "move the van booking to the 27th",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("tyre", "aircon")
        ),
        ask(
            "add a task to send the tester off for calibration",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("insulation", "loop")
        ),
        change(
            "Kelly Fraser said yes to her pending quote, mark it accepted",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Q-2026-036", "accepted")
        ),
        change(
            "Raj's 19 Nov visit is now 9:00 instead of 7:30",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Raj Patel", "9:00")
        ),
        change(
            "Greg Holt finally paid his outstanding invoice, mark it paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("INV-1045", "paid")
        ),
        answer(
            "what's Kelly Nguyen's number?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("0412 555 381"),
            lacks = listOf("0438 555 912")
        ),
        answer(
            "how much have both Kellys paid me so far?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1764")
        )
    )
}
