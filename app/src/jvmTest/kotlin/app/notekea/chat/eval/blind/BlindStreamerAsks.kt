package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Streamer notes cannot settle, then look-alikes whose words do settle them. */
internal object BlindStreamerAsks {
    val all = listOf(
        ask(
            "mueve el collab con Santi al sábado",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Morales", "Herrera")
        ),
        ask(
            "add Santi as a mod in the chat rules",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Morales", "Herrera")
        ),
        ask(
            "en el presupuesto cambia el disponible a 300.000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("equipo")
        ),
        ask(
            "agrega maratón de juegos de terror a mis ideas",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("contenido")
        ),
        ask(
            "cancela el pedido de Sonar Audio",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("brazo", "XLR")
        ),
        ask(
            "en el calendario de contenido pasa el video pendiente al 2026-11-20",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hollow Lantern", "Orbe", "setup")
        ),
        ask(
            "mark the pending invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Nébula", "Orbe")
        ),
        ask(
            "anota en la nota de Laura que cumple años el 3 de diciembre",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pineda", "Quintero")
        ),
        change(
            "mueve el collab con Santi Herrera al sábado 28",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Santi Herrera", "Collabs pendientes")
        ),
        change(
            "marca como pagada la factura de Teclados Orbe",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("FAC-025", "pagada")
        ),
        change(
            "en el presupuesto de equipo sube el tope a 1.800.000",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("1.800.000")
        ),
        change(
            "add speedrun relay to my collab ideas",
            Kind.AMBIGUOUS,
            listOf("search", "append", "propose"),
            listOf("speedrun relay")
        ),
        answer(
            "what time are the collabs with both Santis?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("20:00", "16:00")
        )
    )
}
