package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHealthLogAnswers {
    val all = listOf(
        answer(
            "how many miles did I run in october?",
            Kind.LONG_NOTE,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("37.5")
        ),
        answer(
            "until when am I banned from hills?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("November 16")
        ),
        answer(
            "how many days passed between the injury and my first run back?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("64")
        ),
        answer(
            "how many days until the front range marathon?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("186")
        ),
        answer(
            "how much do I still owe the physio clinic?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("150"),
            lacks = listOf("420")
        ),
        answer(
            "between the two blood tests, how much did my ferritin and my vitamin D " +
                "go up together, in ng/mL?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("39")
        ),
        answer(
            "what do my supplements cost per month? only the ones I'm actually taking",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("88"),
            lacks = listOf("110")
        ),
        answer(
            "what's the total of my Purchases 2026 note, leaving out the refunded stuff?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("863"),
            lacks = listOf("943")
        ),
        answer(
            "what's my average sleep so far this month?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("7.2")
        ),
        answer(
            "what pace am I supposed to run the front range marathon at?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("8:45")
        ),
        answer(
            "am I allergic to any meds?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("amoxicillin")
        ),
        answer(
            "by when do I have to decide on the PRP injection?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("2027-02-01")
        ),
        answer(
            "what was my CRP on the latest labs?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("1.2")
        ),
        answer(
            "how much protein am I supposed to eat a day?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("140")
        ),
        answer(
            "which shoes in my rotation are past the 400 mile limit?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Ridgeline")
        ),
        answer(
            "what was my cholesterol on the last bloodwork?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("mg/dl")
        ),
        answer(
            "what time does the platte river half start?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("06:30")
        ),
        answer(
            "what's mike osei's marathon PR?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("4:05:33")
        )
    )
}
