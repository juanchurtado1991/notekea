package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Data Consultant vault, each one clear from the words and the notes. */
internal object BlindDataConsultantChanges {
    val all = listOf(
        change(
            "tag every client that still has an unpaid invoice with #unpaid",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "propose"),
            listOf("Müller Logistik", "Müller Kliniken", "unpaid")
        ),
        change(
            "add a task to my learning plan: finish chapter 6 of Notes on Calibration by " +
                "end of november",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Learning plan", "chapter 6")
        ),
        change(
            "set the Bayesian Workflows course to done",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Bayesian Workflows", "done")
        ),
        change(
            "add a line to yesterday's journal: Kliniken wants a training session " +
                "in December",
            Kind.DOCUMENT,
            listOf("date", "read", "append", "propose"),
            listOf("2026-11-10", "training session")
        ),
        change(
            "make a note called Open invoices with every unpaid invoice and its amount",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf(
                "Open invoices",
                "ML-2026-09",
                "MK-2026-04",
                "MK-2026-05",
                "4320",
                "6160",
                "1980"
            ),
            lacks = listOf("ML-2026-08", "NM-2026-12")
        ),
        change(
            "rename the Abstract note to Copenhagen abstract",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Copenhagen abstract")
        ),
        change(
            "the Logistik sprint demo moved to 10:30, update it",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("sprint demo", "10:30")
        ),
        change(
            "set Nordlicht Media to paused",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Nordlicht Media", "paused")
        ),
        change(
            "add a task to my tax note to pay the Q4 income tax before it's due",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Tax prepayments", "Q4")
        ),
        change(
            "log 4 hours for Nordlicht today, results deck prep",
            Kind.DOCUMENT,
            listOf("date", "read", "edit_note", "propose"),
            listOf("2026-W46", "Nordlicht")
        )
    )
}
