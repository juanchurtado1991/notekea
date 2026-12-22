package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindYogaStudioChanges {
    val all = listOf(
        change(
            "tag every member who has an unpaid invoice with #unpaid",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "add_tag", "propose"),
            listOf("Grace Holloway", "Omar Haddad"),
            lacks = listOf("Lena Fraser", "Tom Becker")
        ),
        change(
            "add a task to the inversions workshop to chase the two people who haven't paid",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Inversions Workshop", "Ruby Santos", "Kai Lindgren")
        ),
        change(
            "set the retreat's status to confirmed",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Blue Mountains Retreat", "confirmed")
        ),
        change(
            "Nina just paid her retreat deposit today, update the bookings",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Nina", "Bookings")
        ),
        change(
            "make a new note in Retreat listing everyone still coming and their room type",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Daniel Cho", "Amara Obi", "single")
        ),
        change(
            "log today's lunch express in november attendance, 11 people",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Attendance November", "Lunch Express")
        ),
        change(
            "rename Workshop Ideas to Workshop Backlog",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Workshop Backlog")
        ),
        change(
            "move Suppliers into the Finance folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Suppliers", "Finance")
        ),
        change(
            "mark Grace Holloway's renewal invoice as paid in Renewals",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Grace Holloway", "Renewals")
        ),
        change(
            "write up a note for Jasper's sunday class idea from what's in my journal",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Hatha Foundations", "08:30")
        ),
        change(
            "add a task to the pay log to pay Jasper what he's still owed",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "add_task", "propose"),
            listOf("Pay Log November"),
            listOf("160"),
            listOf("320")
        ),
        change(
            "add December's rent to the Rent note, same amount as November",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Rent", "6,624")
        )
    )
}
