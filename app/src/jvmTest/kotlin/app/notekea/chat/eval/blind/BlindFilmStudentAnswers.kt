package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions on the vault, some of which the notes do not answer. */
internal object BlindFilmStudentAnswers {
    val all = listOf(
        answer(
            "how much do I still owe on the rentals?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("335")
        ),
        answer(
            "total rental cost if I don't count the dolly since it got refunded?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1625")
        ),
        answer(
            "am I over the rentals line in the production budget? by how much",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("125")
        ),
        answer(
            "how much am I paying in entry fees for the festivals I'm actually entering?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("130")
        ),
        answer(
            "how many days do I have left until the grant deadline?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("34 days")
        ),
        answer(
            "how many days from our first shoot day to the Night Owl deadline?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("56 days")
        ),
        answer(
            "where does the crew park on the diner days?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("church lot")
        ),
        answer(
            "how much is crew parking at the diner going to cost me in total?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("144")
        ),
        answer(
            "does Bea have any food restrictions?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("vegan")
        ),
        answer(
            "what's the radio station's call sign in draft 3?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("KSLT")
        ),
        answer(
            "where did I say I'd do the free community screening in the grant app?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Westport Public Library")
        ),
        answer(
            "who's my fiscal sponsor on the grant?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Harborlight Arts Collective")
        ),
        answer(
            "what's the average day rate of my DP, sound mixer and gaffer?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("210")
        ),
        answer(
            "what's still open on my wrap checklist?",
            Kind.DOCUMENT,
            listOf("read", "tasks", "answer"),
            listOf("Sound Cave", "thank-you cards", "diner keys")
        ),
        answer(
            "how much is Dev charging for the edit?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("750")
        ),
        answer(
            "what's Taylor Brooks' email?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("@")
        ),
        answer(
            "what's Mrs. Liang's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("555-0")
        ),
        answer(
            "what's Lumen's late fee if we bring the gear back late?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("lumen charges $25", "lumen's late fee is $25")
        )
    )
}
