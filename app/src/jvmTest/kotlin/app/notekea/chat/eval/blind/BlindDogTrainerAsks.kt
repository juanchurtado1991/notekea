package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindDogTrainerAsks {
    val all = listOf(
        ask(
            "add to Megan's note that she's moving in december",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ashby", "Pruitt")
        ),
        ask(
            "move Megan's next session to 16:00",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ashby", "Pruitt")
        ),
        ask(
            "push the vet appointment back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Juniper", "Pepper")
        ),
        ask(
            "move Juniper's vet appointment to the afternoon, 15:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "bump insurance in my budget to $150",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "add buy dry-erase markers to my schedule note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("class")
        ),
        ask(
            "mark Walt's invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "drop the blue merle puppy's price to $2600",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Orange")
        ),
        ask(
            "rename the budget note to Budget 2027",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Business", "Personal")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "when's Megan Pruitt's next session?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("10:30"),
            lacks = listOf("15:00")
        ),
        answer(
            "did both Megans pay their last invoice?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("Ashby", "Pruitt")
        ),
        change(
            "move Pepper's vet appointment to 2026-11-21, same time",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Pepper", "2026-11-21")
        ),
        change(
            "in my business budget raise advertising to $175",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Advertising", "175")
        ),
        change(
            "mark both of Walt's invoices as paid",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Invoices", "042", "047")
        )
    )
}
