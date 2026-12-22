package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindTattooStudioAsks {
    val all = listOf(
        ask(
            "move jonas's session to next thursday",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Becker", "Wolf")
        ),
        ask(
            "add a task to jonas's note: bring the sketch revisions",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Becker", "Wolf")
        ),
        ask(
            "move jonas becker's session to 13:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "add to my orders note: label printer, €74, pending",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("orders")
        ),
        ask(
            "tick off restock gloves in the checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("gloves")
        ),
        ask(
            "mark the pending supply order as received",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("gloves", "Ocean")
        ),
        ask(
            "add a task to the jonas design: print the stencil",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Koi", "Botanical")
        ),
        ask(
            "add a task to the guest artist's note: send the contract",
            Kind.AMBIGUOUS,
            listOf("list", "ask_user"),
            listOf("Rosa", "Kenji")
        ),
        ask(
            "move the aftercare check-in to friday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Aylin", "Felix")
        ),
        change(
            "mark the gloves order in supplies orders as received",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Gloves", "received")
        ),
        change(
            "tick restock gloves in both checklists",
            Kind.AMBIGUOUS,
            listOf("read", "read", "edit_note", "propose"),
            listOf("Restock gloves", "Supplies", "Studio")
        ),
        change(
            "add 'send aftercare sheet' to both jonases",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Jonas Becker", "Jonas Wolf", "send aftercare sheet")
        ),
        answer(
            "how much deposit did the jonas with the koi pay?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("200")
        ),
        change(
            "move jonas becker's last session to 2027-01-16",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Jonas Becker", "2027-01-16", "background")
        )
    )
}
