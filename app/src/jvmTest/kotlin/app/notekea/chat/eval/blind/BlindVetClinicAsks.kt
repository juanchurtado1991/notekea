package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Blind Vet Clinic requests that must be asked back, and traps whose words settle them. */
internal object BlindVetClinicAsks {
    val all = listOf(
        ask(
            "move Max's appointment to 2026-11-16 at 10:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Thibault", "Hollins")
        ),
        ask(
            "set Dana's preferred contact to email",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pruitt", "Whitcomb")
        ),
        ask(
            "mark the schedule as final",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "add a task to my budget to review the insurance",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "push the surgery back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Biscuit", "Rook")
        ),
        ask(
            "mark the vaccine order as received",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Lepto", "FVRCP")
        ),
        ask(
            "cancel Clover's appointment",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("nail", "recheck")
        ),
        ask(
            "mark the repair as fixed",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("X-ray", "compressor")
        ),
        ask(
            "rename Max's note to add his breed",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Thibault", "Hollins")
        ),
        change(
            "move Max Hollins's appointment to 2026-11-16 at 10:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Appointments", "Hollins", "10:00")
        ),
        change(
            "set Dana Whitcomb's preferred contact to email",
            Kind.AMBIGUOUS,
            listOf("read", "set_property", "propose"),
            listOf("Dana Whitcomb", "email"),
            lacks = listOf("Pruitt")
        ),
        change(
            "mark the conference schedule as final",
            Kind.AMBIGUOUS,
            listOf("read", "set_property", "propose"),
            listOf("Schedule", "final"),
            lacks = listOf("Clinic/Schedule")
        ),
        answer(
            "how much is in the clinic budget for CE?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("400"),
            lacks = listOf("120")
        ),
        answer(
            "what breeds are both my Maxes?",
            Kind.AMBIGUOUS,
            listOf("read", "read", "answer"),
            listOf("beagle", "Labrador")
        )
    )
}
