package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the food bank vault that the words and the notes make clear. */
internal object BlindFoodBankChanges {
    val all = listOf(
        change(
            "add a todo to my Nov 10 journal: order 2 cases of hairnets",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("2026-11-10", "hairnets")
        ),
        change(
            "Luis moved to Pittsburgh, set his status to inactive",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Luis Ortega", "inactive")
        ),
        change(
            "tag Riverside Grocers as #top-donor",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Riverside Grocers", "top-donor")
        ),
        change(
            "log this morning's freezer reading: 07:50, freezer -3, cooler 37, by Nadia",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Freezer log", "-3", "07:50")
        ),
        change(
            "make a note November donors so far, each donor and their pounds this month",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "write_note", "propose"),
            listOf("November donors so far", "Harlan", "730"),
            listOf("1390", "1360", "403")
        ),
        change(
            "move the Orientation note into Operations",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Orientation", "Operations")
        ),
        change(
            "rename Mobile pantry to Mobile pantry routes",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Mobile pantry routes")
        ),
        change(
            "Hunting Park stop is moving to 11:00–13:00, update the mobile pantry",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Hunting Park", "11:00")
        ),
        change(
            "tag volunteers whose food handler cert runs out this year with #cert-renewal",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Grace Kim", "Marcus Bell", "cert-renewal")
        ),
        change(
            "tag every donor that hasn't given anything in November with #lapsed",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "list", "add_tag", "propose"),
            listOf("Ostrowski Deli", "lapsed")
        ),
        change(
            "I just recounted the warehouse, set the inventory's last count to 2026-11-11",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Inventory", "2026-11-11")
        ),
        change(
            "link the grant report draft to Distribution days October",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Grant report draft", "Distribution days October")
        )
    )
}
