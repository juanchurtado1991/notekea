package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindPodcastAnswers {
    val all = listOf(
        answer(
            "how much in ad reads is still unpaid?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1585")
        ),
        answer(
            "how much have sponsors actually paid me in the ad reads log, refund aside?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2195")
        ),
        answer(
            "add up what I've billed Northfield in the ad reads log",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1700")
        ),
        answer(
            "average 7-day downloads for eps 137 to 141?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3260")
        ),
        answer(
            "what's the real 30-day number for ep 139?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("3,815")
        ),
        answer(
            "do I qualify for the Northfield download bonus? how much is it?",
            Kind.LONG_NOTE,
            listOf("search", "read", "read", "answer"),
            listOf("1,250", "141")
        ),
        answer(
            "what's the late fee if Northfield pays late?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("1.5")
        ),
        answer(
            "what topic did listeners ask for most in the survey?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("food history")
        ),
        answer(
            "what timestamp did Tomas want cut from his episode?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("38:12")
        ),
        answer(
            "how long has mic 2 been at the repair shop?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("22 days")
        ),
        answer(
            "how many days between recording ep 143 and when it comes out?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("20 days")
        ),
        answer(
            "how much did my gear cost, not counting the acoustic panels?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1723")
        ),
        answer(
            "which days of the week is Dev free to record?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Wednesday", "Friday")
        ),
        answer(
            "which guests are booked but not recorded yet?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Lucia Ferraro", "Dev Raman", "Marguerite Bell")
        ),
        answer(
            "is there any reason ep 144 can't go out earlier?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "search", "read", "answer"),
            listOf("album")
        ),
        answer(
            "what's Priya Desai's email?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("scarboroughhoney")
        ),
        answer(
            "when did mic 2 come back from the shop?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("came back on")
        ),
        answer(
            "how many downloads did ep 142 get in its first 30 days?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("3391 downloads in its first 30 days")
        )
    )
}
