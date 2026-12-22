package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the care home vault, each one clear from the words and the notes. */
internal object BlindCareHomeChanges {
    val all = listOf(
        change(
            "add a task to the christmas market trip note: confirm the wheelchair space " +
                "with Moorlink",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Christmas Market Trip", "wheelchair")
        ),
        change(
            "set Stanley's status to settled",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Stanley Moss", "settled")
        ),
        change(
            "tag Ruth with volunteer-lead",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Ruth Okafor", "volunteer-lead")
        ),
        change(
            "add to yesterday's log that Stanley joined craft club for the first time",
            Kind.DOCUMENT,
            listOf("date", "read", "append", "propose"),
            listOf("2026-11-10", "Stanley")
        ),
        change(
            "make a new note listing everyone going on the christmas market trip " +
                "with their room numbers",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "write_note", "propose"),
            listOf("Arthur Lyle", "Stanley Moss", "Margaret Kaye")
        ),
        change(
            "move volunteer induction into the volunteers folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Volunteer Induction", "Volunteers")
        ),
        change(
            "rename the canal boat trip note to Canal Boat Trip - Cancelled",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Canal Boat Trip - Cancelled")
        ),
        change(
            "move Delia Frost's booking to 15:00",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Delia Frost", "15:00")
        ),
        change(
            "tag every resident who has a family meeting coming up with family-review",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "propose"),
            listOf("Margaret Kaye", "Stanley Moss", "Margaret Booth"),
            lacks = listOf("Arthur Lyle")
        ),
        change(
            "add a task to renew the DBS on every volunteer whose DBS runs out " +
                "before march 2027",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_task", "propose"),
            listOf("Tom Ashby", "Ruth Okafor"),
            lacks = listOf("Gwen Hollis")
        ),
        change(
            "add an order to supplies orders: SO-108, 2026-11-11, PlayWell Games, " +
                "christmas crackers, £27.60, pending",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("SO-108", "27.60")
        ),
        change(
            "give seaside day a rating of 5",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Seaside Day", "rating")
        )
    )
}
