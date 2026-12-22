package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTeacherChanges {
    val all = listOf(
        change(
            "add a todo to the museum trip note: call the bus company to confirm pickup",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Labor History Museum Trip", "bus company")
        ),
        change(
            "set the museum trip status to confirmed",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Labor History Museum Trip", "confirmed")
        ),
        change(
            "Omar Haddad paid the rest of his trip fee, update the slips",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Permission Slips", "Omar Haddad", "18")
        ),
        change(
            "log yesterday's Teaching Hard History webinar in my PD hours, 2 hours, pending",
            Kind.DOCUMENT,
            listOf("read", "date", "edit_note", "propose"),
            listOf("PD Hours", "Teaching Hard History", "2026-11-10")
        ),
        change(
            "make a note listing everyone who returned a slip but still owes trip money",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Jayden Morales", "Jayden Price", "Omar Haddad"),
            lacks = listOf("Diego Ramirez", "Lucas Ferreira")
        ),
        change(
            "rename the Constitution Day Lesson note to Constitution Day 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Constitution Day 2026")
        ),
        change(
            "move the Progressive Era DBQ note into the Classes folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Progressive Era DBQ", "Classes")
        ),
        change(
            "the curriculum review meeting is in room 214 now, fix it",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Curriculum review", "214")
        ),
        change(
            "tag every student note of a kid going on the museum trip with #field-trip",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Jayden Morales", "Jayden Price", "field-trip"),
            lacks = listOf("Aaliyah Grant")
        ),
        change(
            "add to yesterday's journal that Priya Raman's slip came in",
            Kind.DOCUMENT,
            listOf("date", "read", "append", "propose"),
            listOf("2026-11-10", "Priya Raman")
        ),
        change(
            "write a note called Sub Plan 2026-12-04 with the current unit of each class " +
                "the sub covers that day",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Sub Plan 2026-12-04", "Industrial Revolution", "Elections and Voting"),
            lacks = listOf("Reconstruction")
        ),
        change(
            "Isabella Cruz got 76 on her unit 2 retake, put it in the gradebook",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Period 3 Gradebook", "Isabella Cruz", "76")
        )
    )
}
