package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindGameDevChanges {
    val all = listOf(
        change(
            "add 'translate the store description to French' to the store page checklist",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Store Page Launch Checklist", "French")
        ),
        change(
            "set the design doc's status to review",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Design Document", "review")
        ),
        change(
            "tag theo's note with #playtester",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Theo Marchand", "playtester")
        ),
        change(
            "add a line to the festival submission note: trailer exported on 2026-11-11",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("Festival Submission", "trailer exported")
        ),
        change(
            "make a note called Unpaid Invoices listing every invoice i haven't paid yet",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "write_note", "propose"),
            listOf("Unpaid Invoices", "SO-03", "SO-04", "SD-04"),
            lacks = listOf("SO-01", "PN-01")
        ),
        change(
            "move hana's note into the Business folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Hana Brodeur", "Business")
        ),
        change(
            "rename Mossback Revenue to Mossback Revenue 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Mossback Revenue 2026")
        ),
        change(
            "change B-05 severity to high",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("B-05", "high")
        ),
        change(
            "tag every contract that still has an unpaid invoice with #unpaid",
            Kind.SEVERAL_NOTES,
            listOf(
                "search",
                "read",
                "read",
                "read",
                "read",
                "add_tag",
                "add_tag",
                "propose"
            ),
            listOf("Sam Okafor Contract", "Sam Delisle Contract"),
            lacks = listOf("Lou Bastien", "Priya Nair Contract")
        ),
        change(
            "add a task to the backlog for each open critical bug, with the bug id",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "add_task", "add_task", "propose"),
            listOf("Feature Backlog", "B-03", "B-09"),
            lacks = listOf("B-06")
        ),
        change(
            "set the festival submission status to submitted",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Festival Submission", "submitted")
        ),
        change(
            "add a task to my meetings note: bring the october receipts to the accountant",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Meetings", "receipts")
        )
    )
}
