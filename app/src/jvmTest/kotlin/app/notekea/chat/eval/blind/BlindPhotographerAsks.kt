package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindPhotographerAsks {
    val all = listOf(
        ask(
            "add a task to my insurance note: send the renewal form",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Business", "Gear")
        ),
        ask(
            "change the mileage rate in my rates note to \$0.60",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Business", "Team")
        ),
        ask(
            "add a task to jordan's note to send the contract addendum",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ellis", "Pike")
        ),
        ask(
            "change jordan's start time to 7pm on the schedule",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Ellis", "Pike")
        ),
        ask(
            "update the repair ETA to next friday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("70-200", "Body B")
        ),
        ask(
            "take the lens off my wishlist",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("28-70", "135")
        ),
        ask(
            "push the gallery deadline back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Hollis", "Sandoval", "Westbrook")
        ),
        ask(
            "set the location for teresa's session to Grant Park",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("engagement", "bridal")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "how many days till my gear insurance renews?",
            Kind.AMBIGUOUS,
            listOf("read", "date", "answer"),
            computed = listOf("34 days")
        ),
        change(
            "add a task to Jordan Pike's note: send the gala shot list",
            Kind.AMBIGUOUS,
            listOf("add_task", "propose"),
            listOf("Jordan Pike", "gala shot list"),
            lacks = listOf("Jordan Ellis")
        ),
        change(
            "update the mileage rate in Team/Rates to \$0.55",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Team", "0.55")
        ),
        change(
            "mark the flash repair as done",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Speedlight"),
            lacks = listOf("70-200")
        ),
        answer(
            "how many days until the sandoval gallery is due?",
            Kind.AMBIGUOUS,
            listOf("read", "date", "answer"),
            computed = listOf("24 days")
        ),
        change(
            "add 'send the timeline questionnaire' to both jordans' notes",
            Kind.AMBIGUOUS,
            listOf("add_task", "add_task", "propose"),
            listOf("Jordan Ellis", "Jordan Pike", "timeline questionnaire")
        )
    )
}
