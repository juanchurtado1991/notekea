package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes the caregiver asks for, each settled by its words and the vault. Written blind. */
internal object BlindCaregiverChanges {
    val all = listOf(
        change(
            "add a task to dad's appointments: fast after midnight before " +
                "the december bloodwork",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Appointments", "fast")
        ),
        change(
            "the lab claim appeal went through, mark CL-4510 approved",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("CL-4510", "approved")
        ),
        change(
            "tag mom's health summary with memory-care",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Health Summary", "memory-care")
        ),
        change(
            "set reviewed to 2026-11-11 on the care plan",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Care Plan", "reviewed", "2026-11-11")
        ),
        change(
            "log today's PT for mom: 340 ft with the cane, 25 min, Kara happy",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Physical Therapy Log", "340")
        ),
        change(
            "make me a note with every upcoming appointment for both of them, in date order",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Okafor", "Ilic", "Moravec", "Amsel")
        ),
        change(
            "move the october bills note into an Archive folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Bills Paid October", "Archive")
        ),
        change(
            "rename the november timesheets note to Aide Timesheets 2026-11",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Aide Timesheets 2026-11")
        ),
        change(
            "dad's podiatry appt is now at 15:30, change it",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("podiatry", "15:30")
        ),
        change(
            "whichever sister hasn't sent november's money yet, " +
                "add a reminder task to her note",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "add_task", "propose"),
            listOf("Theresa Harlan")
        ),
        change(
            "Dr. Vasquez upped dad's metformin to 1000 mg, update his meds",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("metformin", "1000 mg")
        ),
        change(
            "add Kara Lindqvist (mom's PT) 937-555-0188 to the emergency contacts",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Emergency Contacts", "Kara Lindqvist", "555-0188")
        )
    )
}
