package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindApplicantChanges {
    val all = listOf(
        change(
            "I just submitted Rainier State, set its status to submitted",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Rainier State University", "submitted")
        ),
        change(
            "tag the pacific robotics grant #stem",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Pacific Robotics Grant", "stem")
        ),
        change(
            "add to Dr. Abernathy's note that she prefers printed drafts with wide margins",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("Ruth Abernathy", "printed drafts")
        ),
        change(
            "make a new note called Fees Paid listing the application fees I've " +
                "already paid",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Fees Paid", "Northbridge", "Cascade Pacific", "Sound Valley")
        ),
        change(
            "move the PTSA senior award note into the financial aid folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Lakeview PTSA Senior Award", "Financial Aid")
        ),
        change(
            "rename Feedback Log to Essay Feedback Log",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Essay Feedback Log")
        ),
        change(
            "tag every scholarship whose deadline is still this year with #urgent",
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
            listOf(
                "Greenlake Civic League Award",
                "Pacific Robotics Grant",
                "urgent"
            )
        ),
        change(
            "add a task 'send thank-you card' to the note of each recommender whose " +
                "letter is already submitted",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_task", "add_task", "propose"),
            listOf("Daniel Ortiz", "Grace Lee", "thank-you card")
        ),
        change(
            "drop my rainier state tour rating to 6",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Rainier State Tour", "6")
        ),
        change(
            "add to my nov 10 journal that i submitted the css profile",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("2026-11-10", "CSS Profile")
        ),
        change(
            "write a note in financial aid comparing the sound valley offer with rainier " +
                "state's estimate",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "write_note", "propose"),
            listOf("Sound Valley", "Rainier State", "16,750")
        ),
        change(
            "Dr. Abernathy's letter is in, mark it submitted in my rec letters",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Recommendation Letters", "Abernathy", "submitted")
        )
    )
}
