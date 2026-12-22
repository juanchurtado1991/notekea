package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTeacherAnswers {
    val all = listOf(
        answer(
            "whats the average essay score in period 1?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("41.5")
        ),
        answer(
            "who in period 1 got under 15 on quiz 1?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Jayden Morales", "Kevin Osei", "Tyrell Banks"),
            lacks = listOf("Diego Ramirez")
        ),
        answer(
            "how much trip money have I actually collected from families so far, " +
                "after refunds?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("102")
        ),
        answer(
            "what's the total cost of the museum trip?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("594")
        ),
        answer(
            "how many days until the field trip?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("23 days")
        ),
        answer(
            "how many days left till the APUSH exam?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("177 days")
        ),
        answer(
            "what time do the kids eat lunch at the museum?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("11:15")
        ),
        answer(
            "which period 3 kids still haven't retaken the unit 2 test?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Nia Robinson", "Isabella Cruz", "Samir Patel")
        ),
        answer(
            "how many more PD hours do I need if only the approved ones count?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("17.5")
        ),
        answer(
            "who still hasn't turned in a permission slip?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Kevin Osei", "Tyrell Banks", "Priya Raman")
        ),
        answer(
            "how many service learning hours do my civics kids need?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("12 hours")
        ),
        answer(
            "when is Jayden Price's DBQ actually due now?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("18")
        ),
        answer(
            "which of my classes has the most students?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "answer"),
            listOf("World History")
        ),
        answer(
            "who are the chaperones for the museum trip?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("Victor Chen", "Marcus Price")
        ),
        answer(
            "what's the max late penalty the curriculum guide allows?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("25")
        ),
        answer(
            "what's the museum's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("555")
        ),
        answer(
            "what did Aaliyah get on her unit 2 retake?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("78")
        ),
        answer(
            "what time does the museum close?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("closes at")
        )
    )
}
