package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered (or honestly not answered) from the food bank vault. */
internal object BlindFoodBankAnswers {
    val all = listOf(
        answer(
            "how many pounds did Riverside give us in October?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3075"),
            lacks = listOf("4180")
        ),
        answer(
            "total pounds donated in october?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("5067"),
            lacks = listOf("6172")
        ),
        answer(
            "how many households did we serve on the October distribution days?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("764")
        ),
        answer(
            "what was our average households per distribution day in oct",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("191")
        ),
        answer(
            "how many days do I have left before the grant report is due?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("34 days")
        ),
        answer(
            "how long can thawed meat sit in the walk-in before we toss it?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("48 hours")
        ),
        answer(
            "who's our program officer at the Schuylkill fund again?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Renata Vos")
        ),
        answer(
            "who do we ask for when we pick up at Fairmount Bakery?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Teodoro")
        ),
        answer(
            "how big is Harlan's last delivery of the season, and what is it?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "search", "read", "answer"),
            listOf("900", "sweet potatoes")
        ),
        answer(
            "october hours for individual volunteers only, leave out the school group",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("76")
        ),
        answer(
            "how many cases of canned food can we hand out right now? skip anything on hold",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("163")
        ),
        answer(
            "which donor has given us the most pounds so far this month?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("Brigid"),
            listOf("1390")
        ),
        answer(
            "how many days between Luis's orientation and his first shift?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "date", "answer"),
            computed = listOf("27 days")
        ),
        answer(
            "did we serve more households on Nov 8 than on our best October day?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("223", "211")
        ),
        answer(
            "how many turkeys are we still waiting on for thanksgiving?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("125")
        ),
        answer(
            "what's Marcus Bell's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("215-555-0148", "267-555-0192")
        ),
        answer(
            "how much is the chest freezer going to cost us?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("freezer costs $3200", "freezer is $3200")
        ),
        answer(
            "when's Grace Mensah's birthday?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("march 3")
        )
    )
}
