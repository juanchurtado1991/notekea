package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Vet Clinic vault, three of them not answered by it. */
internal object BlindVetClinicAnswers {
    val all = listOf(
        answer(
            "how much is still unpaid on my invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("804"),
            lacks = listOf("899")
        ),
        answer(
            "how much have I actually collected? just the paid invoices",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("756"),
            lacks = listOf("851")
        ),
        answer(
            "which surgeries are still left this month?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            listOf("Biscuit", "Rook")
        ),
        answer(
            "days from Biscuit's dental surgery to the first day of the summit?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "date", "answer"),
            computed = listOf("16 days")
        ),
        answer(
            "how many days until I drive to Portland?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("21 days")
        ),
        answer(
            "what's the average weight of my dog patients?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("17.5")
        ),
        answer(
            "what's the hotel confirmation number for the summit?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("HX-48213")
        ),
        answer(
            "is Max Hollins allergic to anything?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("amoxicillin")
        ),
        answer(
            "who's our autoclave tech again?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Dale Kirby")
        ),
        answer(
            "what room is the feline dentistry workshop in?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Harbor Room")
        ),
        answer(
            "who has spent more at the clinic, Ruth or Ellis?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            listOf("Ruth"),
            listOf("546")
        ),
        answer(
            "how many rabies doses do we have in stock right now?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("53"),
            lacks = listOf("73")
        ),
        answer(
            "what are the clinic's monthly costs not counting payroll?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("13300"),
            lacks = listOf("34700")
        ),
        answer(
            "who's covering the clinic while I'm at the summit?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("Priya")
        ),
        answer(
            "what's still left on my summit to-do list?",
            Kind.DOCUMENT,
            listOf("tasks", "answer"),
            listOf("certificate", "loupes")
        ),
        answer(
            "what did the X-ray generator repair cost?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("1180", "1450", "640")
        ),
        answer(
            "what's Clover's microchip number?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("985112004567321", "985112009904410")
        ),
        answer(
            "how much was my summit registration?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("189", "567")
        )
    )
}
