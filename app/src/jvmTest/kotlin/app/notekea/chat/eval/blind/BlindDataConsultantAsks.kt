package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Data Consultant vault cannot settle, and look-alikes the words settle. */
internal object BlindDataConsultantAsks {
    val all = listOf(
        ask(
            "mark the Müller invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Logistik", "Kliniken")
        ),
        ask(
            "mark the Kliniken invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("MK-2026-04", "MK-2026-05")
        ),
        ask(
            "add a task to call Jonas back next week",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Weber", "Albrecht")
        ),
        ask(
            "set the budget note to final",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("talk")
        ),
        ask(
            "move my Müller Logistik call to 15:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("review", "demo")
        ),
        ask(
            "tag the Müller contract with #renewal",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Logistik", "Kliniken")
        ),
        ask(
            "mark the course as finished in my learning plan",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Bayesian", "Causal")
        ),
        ask(
            "mark the tax prepayment as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("income tax", "VAT")
        ),
        ask(
            "add 3 hours for Müller to this week's timesheet",
            Kind.AMBIGUOUS,
            listOf("date", "read", "ask_user"),
            listOf("Logistik", "Kliniken")
        ),
        change(
            "mark the Müller Logistik invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("ML-2026-09", "paid"),
            lacks = listOf("MK-2026")
        ),
        change(
            "add a task to send Jonas Albrecht the updated DPIA by 2026-11-20",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Jonas Albrecht", "DPIA")
        ),
        change(
            "move the Nordlicht call to 2026-11-20, same time",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Meetings", "2026-11-20", "16:00")
        ),
        answer(
            "how much is left in my talk budget after everything planned?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("225")
        ),
        change(
            "add #renewal to both Müller contracts",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "propose"),
            listOf("Müller Logistik", "Müller Kliniken", "renewal")
        ),
        answer(
            "what's Jonas Weber's number?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("23846610"),
            lacks = listOf("55210874")
        )
    )
}
