package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Electrician vault, each one settled by the words and the notes. */
internal object BlindElectricianChanges {
    val all = listOf(
        change(
            "add a task to the stairwell lighting job: swap the faulty sensor on level 3",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Strata stairwell lighting", "level 3")
        ),
        change(
            "Holt shed job's finished, set its status to complete",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Holt shed power", "complete")
        ),
        change(
            "tag the Patel solar prep note #ev-charger",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Patel solar prep", "ev-charger")
        ),
        change(
            "add to yesterday's journal: Fraser board passed inspection",
            Kind.DOCUMENT,
            listOf("date", "search", "append", "propose"),
            listOf("2026-11-10", "passed inspection")
        ),
        change(
            "new note called Unpaid invoices listing what's still owed, with amounts",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Unpaid invoices", "INV-1043", "INV-1045", "INV-1046"),
            lacks = listOf("INV-1047", "INV-1044")
        ),
        change(
            "move the wiring rules notes into a new Reference folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Wiring rules notes", "Reference")
        ),
        change(
            "rename Holt shed power to Holt shed sub-board",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Holt shed power", "Holt shed sub-board")
        ),
        change(
            "tag every customer with an unpaid invoice #owes",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "list", "add_tag", "propose"),
            listOf("Raj Patel", "Greg Holt", "Morrison Strata", "owes"),
            lacks = listOf("Kelly Nguyen", "Kelly Fraser")
        ),
        change(
            "got the label printer, tick it off my wishlist",
            Kind.DOCUMENT,
            listOf("search", "tasks", "edit_note", "propose"),
            listOf("Wishlist", "label printer")
        ),
        change(
            "set the Fraser job's status to waiting on asbestos",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Fraser switchboard upgrade", "waiting on asbestos")
        ),
        change(
            "log Tayla's hours for the week of 2026-11-09: 31 on site, no TAFE",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Hours", "2026-11-09", "31")
        ),
        change(
            "add ESC-2026-130 to the certificate log for the Nguyen kitchen, issued today",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "date", "edit_note", "propose"),
            listOf("Safety certificates", "ESC-2026-130", "Nguyen")
        )
    )
}
