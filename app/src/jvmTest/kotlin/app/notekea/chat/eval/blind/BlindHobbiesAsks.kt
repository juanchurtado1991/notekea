package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHobbiesAsks {
    val all = listOf(
        ask(
            "what time is the train on day 3 in my itinerary?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Kyoto 2025", "Scotland 2027")
        ),
        ask(
            "when is rita's birthday?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Almeida", "Fonseca")
        ),
        ask(
            "add a task to call rita on friday",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Almeida", "Fonseca")
        ),
        ask(
            "the sementes ribeira order came, mark it delivered",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("GS-2305", "GS-2318", "GS-2320")
        ),
        ask(
            "move my food bank shift to 10:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-11-14", "2026-11-21", "2026-11-28")
        ),
        ask(
            "mark the scotland booking as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Grey Close Inn", "car hire")
        ),
        ask(
            "rename the itinerary note to Day by day",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Kyoto 2025", "Scotland 2027")
        ),
        ask(
            "change my japanese lesson to 19:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-11-18", "2026-11-25", "2026-12-02")
        ),
        answer(
            "what time is the train on day 3 of the scotland itinerary?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("09:33"),
            lacks = listOf("09:15")
        ),
        answer(
            "when's rita fonseca's birthday?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("1961-12-02"),
            lacks = listOf("1958-03-22")
        ),
        change(
            "move both saturday morning food bank shifts to 10:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("2026-11-14", "2026-11-21", "10:00")
        ),
        answer(
            "whats the phone of rita from the book club?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "answer"),
            listOf("912 345 118"),
            lacks = listOf("914 202 671")
        ),
        change(
            "add 'book Edinburgh Castle tickets' to the to do in the itinerary of my " +
                "may trip",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Scotland 2027", "Edinburgh Castle")
        )
    )
}
