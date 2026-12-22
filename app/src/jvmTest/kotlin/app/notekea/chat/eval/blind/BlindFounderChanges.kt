package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFounderChanges {
    val all = listOf(
        change(
            "add a task to Sofia's note: send her the sales playbook before she starts",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Sofia Reyes", "sales playbook")
        ),
        change(
            "set the status on the term sheet note to signed",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Term Sheet", "signed")
        ),
        change(
            "tag every customer note that has an unpaid invoice with #collections",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "add_tag", "propose"),
            listOf(
                "Lonestar Freight",
                "Pecan Street Distribution",
                "Brazos Supply",
                "collections"
            ),
            lacks = listOf("Hill Country Cold Chain")
        ),
        change(
            "make me a journal note for tomorrow with everything I've got on that day",
            Kind.SEVERAL_NOTES,
            listOf("date", "search", "read", "read", "write_note", "propose"),
            listOf("Ben Achebe", "Pecan Street", "10:00", "14:00")
        ),
        change(
            "rename Pitch Deck Feedback to Deck Feedback v3",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Deck Feedback v3")
        ),
        change(
            "move the Legal note into the Fundraising folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Legal", "Fundraising")
        ),
        change(
            "add brazos' november invoice: INV-1075, $2,400, unpaid, due 2026-12-01",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Brazos Supply", "INV-1075")
        ),
        change(
            "kai thornton's onsite moved to 2026-11-18 at 10:00, update it",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Kai Thornton", "10:00")
        ),
        change(
            "write a new note November Investor Update with october MRR, churn " +
                "and cash in the bank",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "write_note", "propose"),
            listOf("36480", "1.1", "842000")
        ),
        change(
            "tag owen pratt's note with #lead-investor",
            Kind.DOCUMENT,
            listOf("read", "add_tag", "propose"),
            listOf("Owen Pratt", "lead-investor")
        ),
        change(
            "elliot's phone screen got pushed to 17:00 same day, change it",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Elliot Shaw", "17:00")
        ),
        change(
            "add a task on the lonestar note: confirm EDI timeline with Marcus",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Lonestar Freight", "EDI timeline")
        )
    )
}
