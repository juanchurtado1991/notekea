package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Blind Translator requests that must be asked back, and traps whose words settle them. */
internal object BlindTranslatorAsks {
    val all = listOf(
        ask(
            "add 'double-check the dates' to my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("admin")
        ),
        ask(
            "move my call with Tom to Thursday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hartley", "Okafor")
        ),
        ask(
            "mark the Verba Translations invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("INV-2026-040", "INV-2026-042")
        ),
        ask(
            "push the deadline of the Verba job to 2026-11-22",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("leaflet", "UI strings")
        ),
        ask(
            "move my appointment to 17:00, same day",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("accountant", "dentist", "physio")
        ),
        ask(
            "tag the glossary #reviewed",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pharma", "Wine", "Software")
        ),
        ask(
            "rename the Verba client note to Verba (old)",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Verba Translations", "Verba Global")
        ),
        ask(
            "change the due date of the overdue invoice to 2026-11-30",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("INV-2026-036", "INV-2026-039", "INV-2026-040")
        ),
        answer(
            "how much does Verba Translations owe me?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("693"),
            lacks = listOf("2145")
        ),
        change(
            "mark the Okafor invoice from 2026-10-20 as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("INV-2026-041", "paid")
        ),
        change(
            "move my call with Tom Okafor to 2026-11-18 at 16:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Tom Okafor", "2026-11-18"),
            lacks = listOf("Hartley")
        ),
        change(
            "add 'double-check the dates' to the Admin checklist",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("double-check the dates", "Admin"),
            lacks = listOf("Jobs/Checklist")
        ),
        change(
            "tag all my glossaries #reference",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "propose"),
            listOf("Pharma EN-PT", "Wine EN-PT", "Software UI EN-PT", "reference")
        )
    )
}
