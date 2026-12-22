package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHobbiesAnswers {
    val all = listOf(
        answer(
            "how much did kyoto cost me in the end?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3834")
        ),
        answer(
            "if i'd slept seven nights at my kyoto hotel, how much more would that " +
                "have cost than my seven nights at the azores guesthouse?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("427")
        ),
        answer(
            "what was the name of the boat on my whale watching in the azores?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Gaivota Azul")
        ),
        answer(
            "how many days until i fly to scotland?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("184")
        ),
        answer(
            "how many days do i have left to pay the edinburgh hotel deposit?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("65")
        ),
        answer(
            "how many pages long were the books i finished this year, all together?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1822"),
            lacks = listOf("1882")
        ),
        answer(
            "how many pages were the books i finished this year outside the book " +
                "club, together?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("952")
        ),
        answer(
            "where is the december book club meeting?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Alvalade")
        ),
        answer(
            "when is my jlpt exam again?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("2026-12-06")
        ),
        answer(
            "how much have i actually paid kenji for lessons so far?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("154"),
            lacks = listOf("176")
        ),
        answer(
            "how many kilos of tomatoes did i pick this year in total?",
            Kind.LONG_NOTE,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("10.6")
        ),
        answer(
            "how much are my pending sementes ribeira orders, all together?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("37.05"),
            lacks = listOf("49.05")
        ),
        answer(
            "how much did i pay for the camera gear i still have?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1596"),
            lacks = listOf("2006")
        ),
        answer(
            "on average how many hours long was each of my october food bank shifts?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3.75")
        ),
        answer(
            "what was the name of the hotel where i met margaret?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Kamogawa Rest")
        ),
        answer(
            "what's kenji's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("213 870 442")
        ),
        answer(
            "how many kilos of potatoes did i get this year?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("10.6")
        ),
        answer(
            "how much did i spend on food in the azores?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("610")
        )
    )
}
