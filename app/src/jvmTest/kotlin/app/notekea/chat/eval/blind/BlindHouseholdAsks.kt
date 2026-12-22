package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHouseholdAsks {
    val all = listOf(
        // Two notes named Budget: Money/Budget.md and Renovation/Budget.md.
        ask(
            "what's left in the budget?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Renovation")
        ),
        ask(
            "add a misc line of 200 to the budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Renovation")
        ),
        ask(
            "rename the budget note to Budget 2026",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Renovation")
        ),
        // Two people named Priya: Priya Nandakumar (accountant), Priya Shah (broker).
        ask(
            "add a task to call priya on monday",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Nandakumar", "Shah")
        ),
        ask(
            "update priya's phone number to 416-555-0199",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Nandakumar", "Shah")
        ),
        // Three site visits with Daniel Okafor.
        ask(
            "move my appointment with daniel to 11:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("measurements", "cabinet", "electrical")
        ),
        ask(
            "cancel the appointment with daniel",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("measurements", "cabinet", "electrical")
        ),
        // Four appliance orders on three delivery dates.
        ask(
            "one of the appliance deliveries has to move a week later, change it",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Fridge", "Dishwasher", "Range")
        ),
        // Two life policies in one note.
        ask(
            "change the coverage on the life insurance policy to 800,000",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Nora", "Theo")
        ),
        // Traps: the words settle which one.
        answer(
            "in the money folder budget, what are groceries planned at?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("900")
        ),
        answer(
            "what's priya shah's email?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("pshah@harbourline.example"),
            lacks = listOf("priya@nandakumar-cpa.example")
        ),
        answer(
            "what does priya nandakumar charge us?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("425")
        ),
        change(
            "change the cabinet sample review with daniel to 17:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Daniel Okafor", "17:00")
        ),
        change(
            "add a task to both budget notes: review on Dec 1",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "add_task", "propose"),
            listOf("Money", "Renovation", "review")
        )
    )
}
