package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Choir vault cannot settle, then traps whose words do settle them. */
internal object BlindChoirAsks {
    val all = listOf(
        ask(
            "set the budget to approved",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("winter")
        ),
        ask(
            "Rhian wants to swap to alto, change her part",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Morgan", "Hughes")
        ),
        ask(
            "push the venue booking back a week",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Aidan", "Ely", "Penylan")
        ),
        ask(
            "add a task to chase the pending sheet music order",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Calon Lân", "Suo Gân", "folders")
        ),
        ask(
            "Dafydd paid his subs, tick him off",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Evans", "Price")
        ),
        ask(
            "add Sian Rowlands 07700 900845 to my contacts",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("emergency")
        ),
        ask(
            "move the sectional to Friday, same time",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("soprano", "tenor", "bass")
        ),
        ask(
            "tick off the raffle prize, I picked it up this morning",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("voucher", "wine")
        ),
        ask(
            "add lip trills to the warm-ups note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("library", "rotation")
        ),
        change(
            "Rhian's back from leave next week, set her status to active",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "set_property", "propose"),
            listOf("Rhian Hughes", "active"),
            lacks = listOf("Rhian Morgan")
        ),
        answer(
            "who's Rhian Hughes's emergency contact?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Gethin Hughes"),
            lacks = listOf("Iwan Morgan")
        ),
        change(
            "set the winter concert budget to approved",
            Kind.AMBIGUOUS,
            listOf("search", "read", "set_property", "propose"),
            listOf("budget", "approved")
        ),
        change(
            "both Dafydds paid their subs tonight, tick them off",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Dafydd Evans", "Dafydd Price")
        ),
        change(
            "the bass sectional's moved to Room 3, update it",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("bass", "Room 3")
        )
    )
}
