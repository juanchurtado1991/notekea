package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Vet Clinic vault, each one clear from the words and the notes. */
internal object BlindVetClinicChanges {
    val all = listOf(
        change(
            "add a task to vaccine stock to reorder canine influenza",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Vaccine Stock", "canine influenza")
        ),
        change(
            "set Rook's weight to 5.2 kg",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Rook", "5.2")
        ),
        change(
            "tag Clover's note #exotic",
            Kind.DOCUMENT,
            listOf("add_tag", "propose"),
            listOf("Clover", "exotic")
        ),
        change(
            "add to my nov 9 journal that the autoclave passed its spore test",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("2026-11-09", "spore test")
        ),
        change(
            "make a note called Unpaid Invoices listing who owes me what",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf(
                "Unpaid Invoices",
                "Dana Pruitt",
                "Dana Whitcomb",
                "Ellis Thibault",
                "Marta Ashby",
                "415",
                "128",
                "74",
                "187"
            ),
            lacks = listOf("Victor Delacroix", "Ruth Hollins")
        ),
        change(
            "move my reading list into the Conference folder",
            Kind.DOCUMENT,
            listOf("move", "propose"),
            listOf("Reading List", "Conference")
        ),
        change(
            "rename Payroll October to Payroll 2026-10",
            Kind.DOCUMENT,
            listOf("rename", "propose"),
            listOf("Payroll 2026-10")
        ),
        change(
            "move Biscuit's dental surgery to 2026-11-24",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Surgeries", "Biscuit", "2026-11-24")
        ),
        change(
            "tag every owner with an unpaid invoice #overdue",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "add_tag", "add_tag", "propose"),
            listOf(
                "Dana Pruitt",
                "Dana Whitcomb",
                "Ellis Thibault",
                "Marta Ashby",
                "overdue"
            ),
            lacks = listOf("Ruth Hollins", "Victor Delacroix")
        ),
        change(
            "tag every patient whose rabies is due before the end of the year #rabies-due",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("Max Hollins", "Biscuit", "Rook", "rabies-due"),
            lacks = listOf("Max Thibault", "Pepper")
        )
    )
}
