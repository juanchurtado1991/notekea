package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions on the Blind Data Consultant vault; three of them the notes do not answer. */
internal object BlindDataConsultantAnswers {
    val all = listOf(
        answer(
            "how much do my clients owe me right now in total?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("12460")
        ),
        answer(
            "how many hours did I do for Müller Kliniken in weeks 43 to 45?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "read", "calculate", "answer"),
            computed = listOf("30.5")
        ),
        answer(
            "how many days until the M3 milestone for Müller Logistik?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            listOf("Production pipeline"),
            listOf("23 days")
        ),
        answer(
            "how many days left until my Copenhagen talk?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("99 days")
        ),
        answer(
            "where am I allowed to process the Kliniken patient data?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("KLX-04")
        ),
        answer(
            "what mileage rate do I get if I drive to the Hamburg depot?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("0.30")
        ),
        answer(
            "what time is my talk slot?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("11:40")
        ),
        answer(
            "who's my contact at Nordlicht from December?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("Ilka Brandauer")
        ),
        answer(
            "what did I actually spend on business expenses in october?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("370"),
            lacks = listOf("434.5")
        ),
        answer(
            "how much income tax prepayment have I paid so far this year?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("7050"),
            lacks = listOf("9400")
        ),
        answer(
            "how much has Müller Logistik paid me so far?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("17280"),
            lacks = listOf("21600")
        ),
        answer(
            "which dataset am I using for the demo in my talk?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Rostock")
        ),
        answer(
            "which book did I rate highest?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Pipelines Without Tears")
        ),
        answer(
            "how much did I bill Nordlicht for week 45, before VAT?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("760"),
            lacks = listOf("904.4")
        ),
        answer(
            "how many days did Logistik take to pay ML-2026-08?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("12 days")
        ),
        answer(
            "what's Hannah's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("23846610", "55210874")
        ),
        answer(
            "when did Müller Kliniken pay MK-2026-03?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("paid on 2026-09-30")
        ),
        answer(
            "how many people came to my first talk rehearsal?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("41 people")
        )
    )
}
