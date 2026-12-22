package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHobbiesChanges {
    val all = listOf(
        change(
            "add rain jacket to my packing list",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Packing list", "rain jacket")
        ),
        change(
            "set the status of the scotland itinerary to booked",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Itinerary", "booked")
        ),
        change(
            "tag the salt orchard note with #favourite",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("The Salt Orchard", "favourite")
        ),
        change(
            "add eki (station) to my travel vocab",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Vocabulary - Travel", "eki")
        ),
        change(
            "finished a house of tides today, 4 stars. put it in my reading log",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "edit_note", "propose"),
            listOf("Reading log", "A House of Tides", "Clara Moniz", "356")
        ),
        change(
            "write me a new note with what my two past trips cost in total, each one",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "write_note", "propose"),
            listOf("Kyoto", "Azores"),
            listOf("3834", "1232")
        ),
        change(
            "move the packing list into the scotland 2027 folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Packing list", "Scotland 2027")
        ),
        change(
            "the onion sets arrived, mark that order as delivered",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("GS-2305", "delivered")
        ),
        change(
            "tag every friend who is in the book club with #bookclub",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("Rita Almeida", "Inês Carvalho", "Tomás Pereira", "bookclub"),
            lacks = listOf("Rita Fonseca")
        ),
        change(
            "paid kenji today, mark the unpaid lessons in my lesson notes as paid",
            Kind.LONG_NOTE,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Lesson notes", "2026-10-28", "2026-11-04")
        ),
        change(
            "rename my photo walks note to Lisbon photo walks",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Lisbon photo walks")
        ),
        change(
            "picked the first winter lettuce today, 0.8 kg. log it in the garden log",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "append", "propose"),
            listOf("Garden log 2026", "0.8")
        )
    )
}
