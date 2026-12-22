package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Bike Shop vault, each one clear from the words and the notes. */
internal object BlindBikeShopChanges {
    val all = listOf(
        change(
            "add a task to T-1038: call Lars when the pads arrive",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("T-1038", "call")
        ),
        change(
            "set the status of T-1052 to waiting-supplier",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("T-1052", "waiting-supplier")
        ),
        change(
            "tag every repair ticket that has an unpaid invoice with #unpaid",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "propose"),
            listOf("T-1036", "T-1047", "T-1049"),
            lacks = listOf("T-1031", "T-1041", "T-1043", "T-1052")
        ),
        change(
            "put in today's log: Velo Noord delivery came in, PO-231 complete",
            Kind.DOCUMENT,
            listOf("date", "search", "append", "propose"),
            listOf("2026-11-11", "PO-231")
        ),
        change(
            "the spokes order PO-233 came in today, mark it received",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("PO-233", "received")
        ),
        change(
            "make a note called Lars Bakker account with his tickets and what he owes me",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Lars Bakker account", "T-1031", "T-1047", "47.50")
        ),
        change(
            "move the warranty policy into a new Policies folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Warranty policy", "Policies")
        ),
        change(
            "rename T-1053 so it has the customer's name in it like the other tickets",
            Kind.DOCUMENT,
            listOf("search", "read", "rename", "propose"),
            listOf("T-1053", "Sem Vos")
        ),
        change(
            "set Lars de Wit's preferred contact to whatsapp",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Lars de Wit", "whatsapp")
        ),
        change(
            "the waterland loop moves to saturday the 14th, update the ride list",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Waterland")
        ),
        change(
            "tag all my customers who ride an e-bike with #ebike",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "propose"),
            listOf("Lars de Wit", "Pieter Mol"),
            lacks = listOf("Lars Bakker", "Femke", "Noor")
        ),
        change(
            "add a truing stand to the tools wishlist",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Tools wishlist", "truing stand")
        ),
        change(
            "Lars Bakker just paid INV-304, mark it paid",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("INV-304", "paid")
        )
    )
}
