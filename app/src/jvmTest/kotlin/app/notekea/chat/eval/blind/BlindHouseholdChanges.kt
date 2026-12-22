package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHouseholdChanges {
    val all = listOf(
        change(
            "add 'buy rock salt' to winter prep",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Winter Prep", "rock salt")
        ),
        change(
            "mark the water bill as paid",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Bills and Subscriptions", "Water")
        ),
        change(
            "set the status of the 2025 tax return to assessed",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Tax Return 2025", "assessed")
        ),
        change(
            "tag our insurance and loan notes that renew before april 2027 " +
                "with #renewal-soon",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Car Insurance", "Mortgage", "renewal-soon"),
            lacks = listOf("Home Insurance Policy")
        ),
        change(
            "add to the garage sale log that the next sale is planned for May 2027",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("Garage Sale Log", "May 2027")
        ),
        change(
            "make a note called Reno Contacts with Daniel's and our insurance broker's " +
                "phone and email",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Reno Contacts", "416-555-0161", "416-555-0133")
        ),
        change(
            "move the 2025 tax return into an Archive folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Tax Return 2025", "Archive")
        ),
        change(
            "rename winter prep to Winter Prep 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Winter Prep 2026")
        ),
        change(
            "add 'book a call with the accountant before Feb' to the tax documents " +
                "checklist",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Tax Documents 2026", "accountant")
        ),
        change(
            "update lisbon saved to 4,480 in savings goals",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Savings Goals", "4,480")
        ),
        change(
            "write a note called Debts with what we still owe on the mortgage and the car " +
                "loan, and the total",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "write_note", "propose"),
            listOf("Debts", "548,912.37", "14,236.55"),
            listOf("563148.92")
        ),
        change(
            "add the renovation tag to appliance orders",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Appliance Orders", "renovation")
        )
    )
}
