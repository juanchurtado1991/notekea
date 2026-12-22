package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions on the Blind Grad Student vault; three of them the notes do not answer. */
internal object BlindGradStudentAnswers {
    val all = listOf(
        answer(
            "what LT50 did Kowalski get for the four-arm plutei?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("25.8")
        ),
        answer(
            "in the Arden paper how long did kelp take to recover where urchins stayed low?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("4 years")
        ),
        answer(
            "how many degrees is my four-arm LT50 below Kowalski's prism-stage LT50?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("24.3", "27.1"),
            listOf("2.8")
        ),
        answer(
            "how much of my lab budget have I actually paid so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1555"),
            lacks = listOf("1765", "1990")
        ),
        answer(
            "what do my travel budget fieldwork lines add up to, minus the cancelled van?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1240"),
            lacks = listOf("1500")
        ),
        answer(
            "avg O2 consumption at 20 degrees in my respirometry run?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("6.3")
        ),
        answer(
            "avg kelp eaten per urchin in the grazing trial? leave out the one that died",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("7.75"),
            lacks = listOf("6.7")
        ),
        answer(
            "what's my average fertilisation rate across all the spawnings?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("87.5")
        ),
        answer(
            "how many days until my quals?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("28 days")
        ),
        answer(
            "how many days from today until fieldwork starts?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("125")
        ),
        answer(
            "how many days are left until the Hobart abstract deadline?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("24 days")
        ),
        answer(
            "when does Marco go on sabbatical?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("2027-02-01", "Bergen")
        ),
        answer(
            "what's the collection permit number for the field trip?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("CA-SR-2027-044")
        ),
        answer(
            "what's the total target word count for the whole thesis?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("33000")
        ),
        answer(
            "average lab report 2 grade in section 04? leave out Daniel, not submitted yet",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("74.5"),
            lacks = listOf("83.2")
        ),
        answer(
            "what was the fertilisation rate on the 2026-10-26 spawning?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("76")
        ),
        answer(
            "what's Priya's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("555 0142", "555 0187")
        ),
        answer(
            "what LT50 did I get for the prism stage in my own thermal ramp?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("27.1")
        )
    )
}
