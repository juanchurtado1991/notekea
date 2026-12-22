package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindNurseAsks {
    val all = listOf(
        ask(
            "add a task to the meeting notes: send my notes round to everyone",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("meeting")
        ),
        ask(
            "add to Chris's note that he's moving to the HDU side in january",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Doyle", "Okafor")
        ),
        ask(
            "add to JM's handover: chest x-ray booked for 06:00",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Bed 3", "Bed 7")
        ),
        ask(
            "move my appointment to the 20th, same time",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Dentist", "Optician")
        ),
        ask(
            "cancel the study day, I can't make it",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Haemofiltration", "Delirium")
        ),
        ask(
            "set status: reviewed on my budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("budget")
        ),
        ask(
            "the bank night got paid, update it in the overtime log",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("19", "31")
        ),
        ask(
            "put it in rota swaps: I'm doing Chris's night on 2026-11-27",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Doyle", "Okafor")
        ),
        // Traps: they look ambiguous, but their words settle them.
        answer(
            "what's JM in bed 7 allergic to?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("latex"),
            lacks = listOf("penicillin")
        ),
        change(
            "add to Chris Okafor's note: preceptorship midpoint review on 2026-12-04",
            Kind.AMBIGUOUS,
            listOf("search", "append", "propose"),
            listOf("Chris Okafor", "2026-12-04"),
            lacks = listOf("Doyle")
        ),
        answer(
            "what's my action from the ward meeting?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("pressure area")
        ),
        change(
            "push both my dentist and optician appointments back a week, same times",
            Kind.AMBIGUOUS,
            listOf("search", "read", "date", "edit_note", "propose"),
            listOf("Appointments", "2026-11-21", "2026-12-03")
        ),
        change(
            "set status: reviewed on my home budget",
            Kind.AMBIGUOUS,
            listOf("search", "set_property", "propose"),
            listOf("Personal/Budget", "reviewed"),
            lacks = listOf("Courses/Budget")
        )
    )
}
