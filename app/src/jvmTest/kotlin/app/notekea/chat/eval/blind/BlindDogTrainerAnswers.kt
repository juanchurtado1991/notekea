package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindDogTrainerAnswers {
    val all = listOf(
        answer(
            "what's the average birth weight of juniper's litter?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("389")
        ),
        answer(
            "how much in puppy deposits am I actually holding right now?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1750"),
            lacks = listOf("2250", "2750")
        ),
        answer(
            "how much does Priya still owe me at pickup for her pup?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("2050")
        ),
        answer(
            "how many days between the puppies' first DHPP and their rabies shot?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("70 days")
        ),
        answer(
            "how long is the health guarantee in my puppy contract?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("26 months")
        ),
        answer(
            "if a buyer picks up late, what's the boarding fee per day in the contract?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("35")
        ),
        answer(
            "how much is still owed to me on invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1780"),
            lacks = listOf("1875")
        ),
        answer(
            "what did the business really spend in october, litter included? " +
                "leave out my personal stuff and the refunded pen",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("708"),
            lacks = listOf("838", "950")
        ),
        answer(
            "did the litter cost me more in october or november so far? " +
                "don't count the refunded pen",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            listOf("October"),
            listOf("353", "293")
        ),
        answer(
            "is Megan Ashby's puppy healthy? anything I have to tell her?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("hernia")
        ),
        answer(
            "who's doing the temperament test and what time?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Joanne Ruiz", "10:00")
        ),
        answer(
            "how old are the puppies today in days?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("52 days")
        ),
        answer(
            "what med is Ranger on for vet visits?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("trazodone")
        ),
        answer(
            "who still hasn't paid for puppy basics?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Ines Varga", "Ray Colton")
        ),
        answer(
            "how much has the fall puppy basics class actually brought in? paid only",
            Kind.DOCUMENT,
            listOf("read", "count", "calculate", "answer"),
            computed = listOf("1050"),
            lacks = listOf("1680", "1260")
        ),
        answer(
            "what am I charging per dog for the reactive dog class in january?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            lacks = listOf("210")
        ),
        answer(
            "how much does Ranger weigh?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            lacks = listOf("18 kg")
        ),
        answer(
            "how much did juniper's progesterone testing cost me?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("240")
        )
    )
}
