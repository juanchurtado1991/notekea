package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the resident doctor vault, each clear from the words and the notes. */
internal object BlindResidentDoctorChanges {
    val all = listOf(
        change(
            "add a todo to my CCU note: return the CCU badge by monday",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Cardiology CCU", "return the CCU badge")
        ),
        change(
            "the abstract got in! set its status to accepted",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Abstract - Thiazide hyponatremia", "accepted")
        ),
        change(
            "tag the endocarditis case #infectious-disease",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Endocarditis", "infectious-disease")
        ),
        change(
            "add to today's journal: pre-rounded on 9 patients before 6am",
            Kind.DOCUMENT,
            listOf("date", "read", "append", "propose"),
            listOf("2026-11-11", "pre-rounded on 9 patients")
        ),
        change(
            "make a new note called Step 3 snapshot with my exam dates and my " +
                "practice form scores",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Step 3 snapshot", "58", "74")
        ),
        change(
            "move the night float note into an Archive folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Night float", "Archive")
        ),
        change(
            "rename the syncope case to Case 05 - Vasovagal syncope",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Vasovagal syncope")
        ),
        change(
            "form D was actually 75 not 74, fix it",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Form D", "75")
        ),
        change(
            "tag every case from the CCU with #ccu",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_tag", "add_tag", "propose"),
            listOf("Endocarditis", "Syncope")
        ),
        change(
            "add a task to every attending's note: send a holiday card",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_task", "add_task", "add_task", "propose"),
            listOf("Daniel Kim", "Grace Kim", "Okafor")
        ),
        change(
            "put a task in the conference trip note: apply for the travel grant by 11/24",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Conference trip", "travel grant")
        ),
        change(
            "tag the cases I already presented at morning report with #presented",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_tag", "add_tag", "propose"),
            listOf("DKA", "AKI on CKD")
        )
    )
}
