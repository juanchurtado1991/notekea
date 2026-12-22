package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTouringBandAsks {
    val all = listOf(
        ask(
            "add a line for strings, £40, to my budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Tour", "Studio")
        ),
        ask(
            "tick off spare strings on my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Tour", "Studio")
        ),
        ask(
            "update ollie's phone number to 07700 900877",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Brennan", "Sato")
        ),
        ask(
            "move the van pick-up to 10:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "push the rehearsal back to 20:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "mark the invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "change the opener in the setlist to Glass Ferry",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Headline")
        ),
        ask(
            "add a task to email jess about the guest list",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Jess")
        ),
        change(
            "set ollie brennan's status to injured",
            Kind.AMBIGUOUS,
            listOf("search", "set_property", "propose"),
            listOf("Ollie Brennan", "injured"),
            lacks = listOf("Ollie Sato")
        ),
        change(
            "mark the glasgow invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Invoices"),
            lacks = listOf("INV-045", "Tyne Arches", "Newcastle")
        ),
        change(
            "add pack DI boxes to the studio checklist",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Studio", "pack DI boxes")
        ),
        change(
            "change the opener of both sets to Glass Ferry",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Setlists", "Glass Ferry")
        ),
        answer(
            "what's the total on the studio budget?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3020")
        ),
        answer(
            "what's jess harlow's email?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("jess@coalexchange.example"),
            lacks = listOf("jess.odili@signalbox.example")
        )
    )
}
