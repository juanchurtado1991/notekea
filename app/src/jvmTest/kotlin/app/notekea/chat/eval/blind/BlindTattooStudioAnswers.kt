package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the tattoo studio vault, three the notes cannot answer. */
internal object BlindTattooStudioAnswers {
    val all = listOf(
        answer(
            "when's jonas becker's next session?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("10:30")
        ),
        answer(
            "how much deposit money am i still waiting on?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("320")
        ),
        answer(
            "what do the deposits marked paid add up to? refunds don't count",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("505")
        ),
        answer(
            "how many days from today until the re-inspection?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("69 days")
        ),
        answer(
            "how many days between aylin's session and her aftercare check-in?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("25 days")
        ),
        answer(
            "how much does rosa take home from nadia's moth piece?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("540")
        ),
        answer(
            "what split did i agree with kenji for his december spot?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("55")
        ),
        answer(
            "who still needs an aftercare check-in?",
            Kind.DOCUMENT,
            listOf("read", "tasks", "answer"),
            listOf("Aylin", "Priya", "Felix")
        ),
        answer(
            "which inks are below their reorder level?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Grey Wash", "Lumen White")
        ),
        answer(
            "what's the average hourly rate of rosa kenji and dario?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "read", "calculate", "answer"),
            computed = listOf("145")
        ),
        answer(
            "how long before a session can a client move it without losing the deposit?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("72 hours")
        ),
        answer(
            "what did the inspector flag this year?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("sharps container")
        ),
        answer(
            "what did i spend on needles since september, not counting the box i sent back?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("105")
        ),
        answer(
            "anything i need to know about clara's skin before the cover-up?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("red pigment")
        ),
        answer(
            "how many days till rosa's guest spot starts?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("12 days")
        ),
        answer(
            "what's jonas wolf's phone number?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("his number is", "his phone number is")
        ),
        answer(
            "how much is the studio rent each month?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("rent is €", "the rent is €")
        ),
        answer(
            "which needle did i use for aylin's script?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            lacks = listOf(
                "used a 1203",
                "used the 1203",
                "used a 1005",
                "used the 1005",
                "used a 1207",
                "used the 1207"
            )
        )
    )
}
