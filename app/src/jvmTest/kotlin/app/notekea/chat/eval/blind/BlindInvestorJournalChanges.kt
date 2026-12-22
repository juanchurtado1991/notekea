package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Investor Journal vault that the words and the notes settle. */
internal object BlindInvestorJournalChanges {
    val all = listOf(
        change(
            "add a task to my brokerage note to update the holdings table " +
                "after the 14 Nov NGI buy",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Brokerage", "holdings")
        ),
        change(
            "set the house deposit goal to paused",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("House deposit", "paused")
        ),
        change(
            "tag the northgate PDS with #to-reread",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Northgate", "to-reread")
        ),
        change(
            "log a 400 savings deposit for today in the november contributions",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("2026-11", "400")
        ),
        change(
            "make a Contacts note in Plans with the numbers for " +
                "Martin Hale, Martin Osei and Ruth",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf("Contacts", "03 9387 2214", "1300 448 902", "0412 655 038")
        ),
        change(
            "move the 2026-09-14 journal entry into Journal/Archive",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("2026-09-14", "Archive")
        ),
        change(
            "rename Reinvestment plan to DRP settings",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Reinvestment plan", "DRP settings")
        ),
        change(
            "tag every contributions month that had a failed debit with #failed-debit",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "read", "add_tag", "propose"),
            listOf("2026-08", "2026-10", "failed-debit"),
            lacks = listOf("2026-07", "2026-09")
        ),
        change(
            "add to my goals: review insurance cover before 2027-03-01",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Goals", "review insurance cover")
        ),
        change(
            "link my Savings note to the Emergency fund note",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Savings", "Emergency fund")
        ),
        change(
            "add the brokerage for the 3 Nov SAU buy to my fees log",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "edit_note", "propose"),
            listOf("Fees", "5.50", "SAU")
        ),
        change(
            "set next_review on my brokerage note to 2027-01-15",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Brokerage", "next_review", "2027-01-15")
        )
    )
}
