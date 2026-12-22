package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Grad Student vault cannot settle, and traps whose words do settle them. */
internal object BlindGradStudentAsks {
    val all = listOf(
        ask(
            "what's the total in my budget?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Lab", "Travel")
        ),
        ask(
            "add a task in Tom's note: call him about the March trip",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Tom Ellery", "Tom Kessler")
        ),
        ask(
            "put a 90 for Jordan on lab report 3",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Jordan Price", "Jordan Webb")
        ),
        ask(
            "cancel my confocal booking",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-11-13", "2026-11-18", "2026-11-20")
        ),
        ask(
            "mark the LabWare order as delivered",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("ORD-2304", "ORD-2322")
        ),
        ask(
            "move the echinoderm dissection lab to the 18th",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-11-17", "2026-11-19")
        ),
        ask(
            "change the fertilisation rate of the spawning with 3 females to 90%",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-09-08", "2026-11-02")
        ),
        ask(
            "mark the pending conference cost as reimbursed",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hotel", "Poster printing")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "what's the field station Tom's phone number?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("555 0142"),
            lacks = listOf("555 0187")
        ),
        change(
            "give Jordan from section 04 an 85 on lab report 3",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Jordan Webb", "85"),
            lacks = listOf("Jordan Price")
        ),
        change(
            "cancel the confocal backup slot",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("2026-11-20")
        ),
        change(
            "add a 45 USD line for bait bags to my travel budget, fieldwork category",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("bait bags", "45")
        ),
        change(
            "mark both LabWare orders as delivered",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("ORD-2304", "ORD-2322", "delivered")
        )
    )
}
