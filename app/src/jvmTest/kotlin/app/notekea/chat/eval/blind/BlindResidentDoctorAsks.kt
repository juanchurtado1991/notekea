package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindResidentDoctorAsks {
    val all = listOf(
        ask(
            "add a task to my schedule: print it and stick it on the fridge",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("rotation")
        ),
        ask(
            "change the food line in my budget to 450",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user")
        ),
        ask(
            "update Dr. Kim's pager to 4-2290",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Daniel", "Grace")
        ),
        ask(
            "move my overnight call to 2026-11-29",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("CCU", "Wards")
        ),
        ask(
            "mark my moonlighting shift as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Quincy", "Somerville", "Telehealth")
        ),
        ask(
            "set the interest rate on my federal loan to 6.1%",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Unsubsidized", "Grad PLUS")
        ),
        ask(
            "push the conference deadline to 2026-11-30",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("grant", "poster")
        ),
        ask(
            "tag my hyponatremia case #teaching",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("SIADH", "potomania")
        ),
        answer(
            "what did the nephro Dr. Kim say about my abstract?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("sodium curve")
        ),
        change(
            "add redo missed cardiology Qs to my boards schedule",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Boards", "redo missed cardiology qs")
        ),
        change(
            "tag both hyponatremia cases #renal",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "add_tag", "propose"),
            listOf("SIADH", "potomania", "renal")
        ),
        change(
            "the Quincy shift finally got paid, update it",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Quincy", "paid")
        ),
        answer(
            "how much of my conference money haven't I spent yet?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1270"),
            lacks = listOf("1175")
        )
    )
}
