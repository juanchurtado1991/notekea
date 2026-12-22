package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindExpeditionAsks {
    val all = listOf(
        // Asks: the words name one thing and the vault has several that fit equally.
        ask(
            "add a line to the budget: misc, 50 dollars",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("expedition")
        ),
        ask(
            "add a task to Alex's note: send passport copy",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moreno", "Kowalski")
        ),
        ask(
            "move the appointment to next friday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("dentist", "blood")
        ),
        ask(
            "set Alex's role to rope lead",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moreno", "Kowalski")
        ),
        ask(
            "mark the Lukla flight as booked",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            // "21" is in KA 211, KA 214 and the return date (Apr 21): any way to tell them apart.
            listOf("21")
        ),
        ask(
            "rename my budget note to Budget 2027",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("expedition")
        ),
        ask(
            "add Alex as the emergency contact in my insurance note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moreno", "Kowalski")
        ),
        ask(
            "add a reminder task for the day before the appointment",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("dentist", "blood")
        ),
        // Traps: they look ambiguous, but the words settle them.
        change(
            "add a line to my household budget: expedition fund transfer, 400",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Personal", "400"),
            lacks = listOf("Expedition/Budget")
        ),
        change(
            "add a task to Alex Kowalski's note: send passport copy",
            Kind.AMBIGUOUS,
            listOf("add_task", "propose"),
            listOf("Alex Kowalski", "passport")
        ),
        answer(
            "which Alex is the doctor?",
            Kind.AMBIGUOUS,
            listOf("read", "read", "answer"),
            listOf("Kowalski")
        ),
        change(
            "move the dentist appointment to Dec 3 at 9:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Appointments", "Dentist", "9:00")
        ),
        answer(
            "what does each of my two budgets add up to?",
            Kind.AMBIGUOUS,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("9297", "3382")
        ),
        change(
            "mark both Lukla flights as booked",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("KA 211", "KA 214")
        )
    )
}
