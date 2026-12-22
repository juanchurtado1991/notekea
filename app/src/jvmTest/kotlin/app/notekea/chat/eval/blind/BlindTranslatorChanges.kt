package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Translator vault that the words and the notes settle. */
internal object BlindTranslatorChanges {
    val all = listOf(
        change(
            "add a task to the leaflet job: ask Tom about the dosage table",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("leaflet", "dosage table")
        ),
        change(
            "set the status of the wine labels job to delivered",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("wine labels", "delivered")
        ),
        change(
            "tag the Northlight NDA note #legal",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("NDA Northlight", "legal")
        ),
        change(
            "add to yesterday's journal: called Rita about the label sizes",
            Kind.DOCUMENT,
            listOf("date", "search", "append", "propose"),
            listOf("2026-11-10", "label sizes")
        ),
        change(
            "write a note called Overdue invoices listing each overdue one " +
                "with client and amount",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf(
                "Overdue invoices",
                "INV-2026-036",
                "INV-2026-039",
                "INV-2026-040",
                "935",
                "1320",
                "405"
            ),
            lacks = listOf("INV-2026-041", "INV-2026-042", "INV-2026-043")
        ),
        change(
            "move the 2026-10-28 journal note into a new Archive folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("2026-10-28", "Archive")
        ),
        change(
            "rename the Software UI EN-PT glossary to UI strings EN-PT",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Software UI EN-PT", "UI strings EN-PT")
        ),
        change(
            "change the due date of INV-2026-043 to 2026-12-20",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("INV-2026-043", "2026-12-20")
        ),
        change(
            "tag every client with an overdue invoice #chase",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "propose"),
            listOf(
                "Verba Global",
                "Northlight Localization",
                "Verba Translations",
                "chase"
            ),
            lacks = listOf("Okafor Studio", "Quinta do Vale Azul")
        ),
        change(
            "set priority: high on every job due before 2026-11-21",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "set_property", "propose"),
            listOf("Patient leaflet", "UI strings", "high"),
            lacks = listOf("wine labels", "game dialogue", "museum brochure")
        ),
        change(
            "link the leaflet job to the pharma glossary",
            Kind.SEVERAL_NOTES,
            listOf("search", "search", "link", "propose"),
            listOf("Pharma EN-PT", "leaflet")
        ),
        change(
            "make a Rates summary note with every client's per-word rate",
            Kind.SEVERAL_NOTES,
            listOf(
                "search",
                "read",
                "read",
                "read",
                "read",
                "read",
                "write_note",
                "propose"
            ),
            listOf("Rates summary", "0.09", "0.11", "0.10", "0.14", "0.12")
        )
    )
}
