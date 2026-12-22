package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the food bank vault cannot settle, then traps whose words do settle them. */
internal object BlindFoodBankAsks {
    val all = listOf(
        ask(
            "set Grace's status to on-leave",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Kim", "Mensah")
        ),
        ask(
            "add a line to the budget: new hand truck, $240",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("grant", "operat")
        ),
        ask(
            "add 'check the fire extinguisher tags' to the checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("distribution")
        ),
        ask(
            "move the pickup to Friday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Fairmount", "Riverside", "Brigid")
        ),
        ask(
            "take Grace off the Nov 22 shift",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Kim", "Mensah")
        ),
        ask(
            "change the mobile pantry stop to start at 4pm",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Fishtown", "Hunting Park", "Eastwick")
        ),
        ask(
            "push the training back to Dec 3",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("forklift")
        ),
        ask(
            "mark the turkey pledge as fully received",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Riverside", "Ostrowski")
        ),
        answer(
            "how many hours did Grace Mensah put in in October?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("13"),
            lacks = listOf("21 hours")
        ),
        change(
            "add 'restock nitrile gloves' to the distribution checklist",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Distribution", "restock nitrile gloves")
        ),
        change(
            "push the Fairmount pickup to Friday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Pickups", "Fairmount")
        ),
        answer(
            "what's the total planned spend across both budgets?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("23360")
        ),
        change(
            "tag both Graces with #saturday-crew",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "add_tag", "propose"),
            listOf("Grace Kim", "Grace Mensah", "saturday-crew")
        )
    )
}
