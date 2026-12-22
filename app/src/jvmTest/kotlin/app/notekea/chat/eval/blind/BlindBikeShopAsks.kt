package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Bike Shop vault cannot settle, then look-alikes whose words settle them. */
internal object BlindBikeShopAsks {
    val all = listOf(
        ask(
            "change Lars's phone number to 06-28374615",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Bakker", "de Wit")
        ),
        ask(
            "add a task to chase Lars about his unpaid invoice",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Bakker", "de Wit")
        ),
        ask(
            "push Femke's appointment back an hour",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("fitting", "brake check", "winter service")
        ),
        ask(
            "add a line to the price list: prices go up 5% on 1 January",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("parts", "rental")
        ),
        ask(
            "add 'helmet' to the checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("rental", "ride")
        ),
        ask(
            "the Velo Noord order came in, mark it received",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("PO-231", "PO-234")
        ),
        ask(
            "move the group ride to the saturday before",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Waterland", "Gooi", "Christmas")
        ),
        ask(
            "mark the e-bike repair ticket as done",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Mol", "de Wit")
        ),
        change(
            "rental price list: e-bike is 34 a day now",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("34")
        ),
        change(
            "move Femke's brake check to 17:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Femke Jansen", "17:00")
        ),
        change(
            "both Velo Noord orders came in today, mark them received",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("PO-231", "PO-234")
        ),
        change(
            "add a frame pump to my ride kit checklist",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("pump"),
            lacks = listOf("handover")
        ),
        change(
            "add a task to chase the Lars with the cargo bike about his unpaid invoice",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Lars de Wit")
        )
    )
}
