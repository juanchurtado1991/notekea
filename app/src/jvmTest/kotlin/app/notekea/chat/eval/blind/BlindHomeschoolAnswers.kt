package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Homeschool vault, three of them not answered by the notes. */
internal object BlindHomeschoolAnswers {
    val all = listOf(
        answer(
            "what's Isla's average maths test score?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("78")
        ),
        answer(
            "how much do I still owe the tutors?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("480")
        ),
        answer(
            "what did the trips we've already been on cost altogether, after refunds?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "calculate", "answer"),
            computed = listOf("351")
        ),
        answer(
            "what did the Harbourside trip end up costing us?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("131")
        ),
        answer(
            "how many minutes did Ruby read from 2 to 6 Nov?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("105")
        ),
        answer(
            "how many days till the observatory trip?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("16 days")
        ),
        answer(
            "how many days between Isla's geometry test and her linear equations one?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("28 days")
        ),
        answer(
            "what time does the observatory night viewing start?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("20:30")
        ),
        answer(
            "what's Finn doing for the science fair?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("worm")
        ),
        answer(
            "how much supervision allowance do we get for Ruby a year?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("520")
        ),
        answer(
            "if we move house how long do I have to tell the ministry?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("30 days")
        ),
        answer(
            "which Hannah teaches Ruby?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Sorensen"),
            lacks = listOf("Ngata teaches Ruby")
        ),
        answer(
            "how much supervision allowance are we getting in total this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1920")
        ),
        answer(
            "what's Isla reading next?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("The Glass Harbour")
        ),
        answer(
            "how much have I spent on curriculum stuff just for Isla this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("154")
        ),
        answer(
            "which online school is Isla doing chemistry with next year?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Rimu Online School")
        ),
        answer(
            "what's Hannah Sorensen's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("number is 0", "number is +64", "call her on 0")
        ),
        answer(
            "what did Finn get on his last maths test?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("he scored 89", "finn scored 89", "finn got 89")
        ),
        answer(
            "who's hosting the 9 Dec co-op meeting?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("moana reid is hosting", "priya anand is hosting")
        )
    )
}
