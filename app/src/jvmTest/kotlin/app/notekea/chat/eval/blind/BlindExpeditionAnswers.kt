package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindExpeditionAnswers {
    val all = listOf(
        answer(
            "how many days until summit day?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("156 days")
        ),
        answer(
            "how much have I spent on gear so far?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("2333"),
            lacks = listOf("2398")
        ),
        answer(
            "total weight in grams of everything going in my duffel, counting what " +
                "I still have to buy?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("5740")
        ),
        answer(
            "how much do I still owe on permits and fees?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("120")
        ),
        answer(
            "add up everything I still have to pay: the unpaid lines in the expedition " +
                "budget plus the unpaid permits",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("3270")
        ),
        answer(
            "how much is in the expedition fund right now?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("4050"),
            lacks = listOf("4400")
        ),
        answer(
            "what's my average elevation gain across the training climbs?",
            Kind.LONG_NOTE,
            listOf("read", "calculate", "answer"),
            computed = listOf("3895")
        ),
        answer(
            "what was my SpO2 on top of Elbert?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("86")
        ),
        answer(
            "does my insurance cover me on the summit? whats the altitude limit",
            Kind.LONG_NOTE,
            listOf("read", "read", "answer"),
            listOf("6500")
        ),
        answer(
            "what number do I call before a helicopter rescue?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("0147")
        ),
        answer(
            "what time is our flight to Lukla?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("6:15")
        ),
        answer(
            "how do I reach Pemba?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("4417")
        ),
        answer(
            "is Priya allergic to anything?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("ibuprofen"),
            lacks = listOf("penicillin")
        ),
        answer(
            "how many days between Longs Peak and Pikes Peak?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("64 days")
        ),
        answer(
            "what's still not done in the documents part of my packing list?",
            Kind.DOCUMENT,
            listOf("tasks", "answer"),
            listOf("Passport photos", "Insurance card", "Emergency contacts"),
            lacks = listOf("e-tickets")
        ),
        answer(
            "how much did Alex Moreno pay for his sleeping bag?",
            Kind.DOCUMENT,
            listOf("read", "read", "answer"),
            lacks = listOf("489")
        ),
        answer(
            "when does Priya land in Kathmandu?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            lacks = listOf("10:55")
        ),
        answer(
            "what was my time on Pikes Peak?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            lacks = listOf("6h40", "12h10")
        )
    )
}
