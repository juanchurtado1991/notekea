package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions the Blind Translator vault answers, and three it does not. */
internal object BlindTranslatorAnswers {
    val all = listOf(
        answer(
            "how much am I still owed in total? unpaid + overdue",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4235")
        ),
        answer(
            "what's the total of my overdue invoices?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2660")
        ),
        answer(
            "how many days overdue is the Northlight invoice?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("12 days")
        ),
        answer(
            "what's the average amount of my paid invoices?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("748")
        ),
        answer(
            "how much will the leaflet job pay me?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("378")
        ),
        answer(
            "how many days until part 2 of the museum brochure is due?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("23 days")
        ),
        answer(
            "how many days left before my Tradora licence renews?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("95 days")
        ),
        answer(
            "how much did I spend on software this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("424")
        ),
        answer(
            "what are my total business expenses so far this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1497")
        ),
        answer(
            "who do I send the Verba Global invoices to?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Martin Kessler")
        ),
        answer(
            "what's the character limit for buttons in the UI strings job?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("18 characters")
        ),
        answer(
            "what's the penalty in the Northlight NDA if I breach it?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("20000")
        ),
        answer(
            "which court handles disputes under my NDA with Northlight?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Rotterdam")
        ),
        answer(
            "what kind of Portuguese does Old Fenwick speak in the game?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Alentejo")
        ),
        answer(
            "who pays more per word, Verba Translations or Verba Global?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Verba Global", "0.11")
        ),
        answer(
            "how much have I invoiced Okafor Studio this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1922")
        ),
        answer(
            "what's hannah's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("900418")
        ),
        answer(
            "what does Verba Global pay me for proofreading?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("verba global pays eur 25", "verba global pays 25")
        ),
        answer(
            "what time is my call with Sofia?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("call with sofia is at")
        )
    )
}
