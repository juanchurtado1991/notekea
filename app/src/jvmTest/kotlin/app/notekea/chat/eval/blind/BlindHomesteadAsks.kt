package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindHomesteadAsks {
    val all = listOf(
        ask(
            "set Daisy's status to dry",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("nubian", "alpine")
        ),
        ask(
            "add to Tom's note that he prefers texts after 6pm",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("harlan", "briggs")
        ),
        ask(
            "add zip ties to my supplies list",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("animal", "garden")
        ),
        ask(
            "move the vet appointment to the 20th",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("rufus")
        ),
        ask(
            "mark the seed order as received",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("ridgeline", "bluegrass")
        ),
        ask(
            "add a task to Daisy's note: trim her hooves saturday",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("nubian", "alpine")
        ),
        ask(
            "mark the IOU as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("carla", "pete")
        ),
        ask(
            "mark the hay delivery paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        answer(
            "how much do I owe Tom for hay?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("490")
        ),
        change(
            "move Rufus's vet appointment to December 4, same time",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Rufus", "10:15")
        ),
        change(
            "add zip ties to the garden supplies list",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("zip ties", "garden")
        ),
        change(
            "the bluegrass seed order came today, mark it received",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("bluegrass", "received")
        ),
        answer(
            "how much milk did both Daisys give together in october?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("275.5")
        )
    )
}
