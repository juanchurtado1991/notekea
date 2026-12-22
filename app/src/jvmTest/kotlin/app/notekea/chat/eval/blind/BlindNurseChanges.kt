package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindNurseChanges {
    val all = listOf(
        change(
            "add 'return the flat keys' to my move checklist",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Move Checklist", "return the flat keys")
        ),
        change(
            "I've gone with Swiftvan, set chosen: Swiftvan on the removal quotes note",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Removal Quotes", "Swiftvan")
        ),
        change(
            "tag my critical care module note #revalidation",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Critical Care Module", "revalidation")
        ),
        change(
            "log today in my overtime log: stayed 1.5 h late after handover, " +
                "26.10 an hour, not claimed yet",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Overtime Log", "1.5", "not claimed yet")
        ),
        change(
            "make a new note called Move Week with the completion date, moving day " +
                "and key pick-up time from my house move note",
            Kind.LONG_NOTE,
            listOf("search", "read", "write_note", "propose"),
            listOf("Move Week", "13:00")
        ),
        change(
            "AK has stepped down, move her handover into a Handover/Archive folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Bed 2 AK", "Archive")
        ),
        change(
            "rename my study days note to Study Days 2026-27",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Study Days 2026-27")
        ),
        change(
            "change the GP appointment to 17:10",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Appointments", "17:10")
        ),
        change(
            "tag every handover note of a ventilated patient #ventilated",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "read", "add_tag", "propose"),
            listOf("Bed 3 JM", "Bed 9 LP"),
            lacks = listOf("Bed 5 RT", "Bed 7 JM")
        ),
        change(
            "paid all the unpaid bills this morning, mark them paid",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Bills", "Water", "Car insurance")
        ),
        change(
            "RT went up to the ward today, set his handover status to stepped down",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Bed 5 RT", "stepped down")
        ),
        change(
            "write a note called Cert Renewals listing the certificates that expire " +
                "in 2027 with their expiry dates",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "write_note", "propose"),
            listOf("Cert Renewals", "Manual handling", "Safeguarding", "IV therapy"),
            lacks = listOf("Fire safety")
        )
    )
}
