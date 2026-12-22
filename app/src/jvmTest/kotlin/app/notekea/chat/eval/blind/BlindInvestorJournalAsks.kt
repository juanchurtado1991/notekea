package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Investor Journal vault cannot settle, and traps whose words settle them. */
internal object BlindInvestorJournalAsks {
    val all = listOf(
        ask(
            "add a task to the Super note to check the binding nomination",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ruth")
        ),
        ask(
            "update the balance on the Super note to 190,000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ruth")
        ),
        ask(
            "move my meeting with Martin to 16:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hale", "Osei")
        ),
        ask(
            "cancel the pending order in my brokerage note",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("SAU", "NGI", "BDX")
        ),
        ask(
            "add #reviewed to the October journal",
            Kind.AMBIGUOUS,
            listOf("search", "list", "ask_user"),
            listOf("2026-10-03", "2026-10-20")
        ),
        ask(
            "set last_contacted on Martin's note to today",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hale", "Osei")
        ),
        ask(
            "push the appointment in Meetings back a week",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hale", "Osei", "Corella")
        ),
        ask(
            "set the target for the index fund to 45%",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("SAU", "NGI", "BDX")
        ),
        change(
            "change the Martin Osei call to 15:30",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Martin Osei", "15:30")
        ),
        change(
            "set Ruth's super balance to 158,400",
            Kind.AMBIGUOUS,
            listOf("search", "read", "set_property", "propose"),
            listOf("Ruth", "158400")
        ),
        answer(
            "what's Martin Hale's phone number?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("03 9387 2214"),
            lacks = listOf("1300 448 902")
        ),
        change(
            "tag the 2026-10-20 journal with #rebalance",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "propose"),
            listOf("2026-10-20", "rebalance"),
            lacks = listOf("2026-10-03")
        ),
        answer(
            "what's the balance in my super?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("184320")
        ),
        change(
            "add a task to both Super notes: check the binding nomination",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "add_task", "propose"),
            listOf("Ruth", "nomination")
        )
    )
}
