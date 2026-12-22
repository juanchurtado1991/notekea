package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Streamer notes, each one clear from its words and the notes. */
internal object BlindStreamerChanges {
    val all = listOf(
        change(
            "agrega una tarea en Metas 2026: comprar micrófono de respaldo",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Metas 2026", "micrófono de respaldo")
        ),
        change(
            "ya me pagaron la FAC-023, márcala como pagada",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("FAC-023", "pagada")
        ),
        change(
            "set the status of the Nébula Sillas contract to cerrado",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Patrocinio Nébula Sillas", "cerrado")
        ),
        change(
            "ponle la etiqueta cobro-pendiente a cada contrato de patrocinio que tenga " +
                "una factura sin pagar",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "list", "add_tag", "add_tag", "propose"),
            listOf("Nébula Sillas", "Teclados Orbe", "cobro-pendiente")
        ),
        change(
            "agrega al registro de noviembre un stream de hoy: 2 h de Just Chatting, " +
                "41 de pico",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Registro de streams noviembre", "41")
        ),
        change(
            "crea una nota Resumen sponsors 2026 con cada patrocinador y cuánto me paga",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf(
                "Resumen sponsors 2026",
                "Café Altamira",
                "Nébula Sillas",
                "Teclados Orbe",
                "800.000"
            ),
            lacks = listOf("750.000")
        ),
        change(
            "renombra Clips para editar a Clips Mateo",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Clips para editar", "Clips Mateo")
        ),
        change(
            "move the Maratón benéfica note into the Stream folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Maratón benéfica", "Stream")
        ),
        change(
            "en el calendario de contenido pasa el video Top 5 sustos de Hollow Lantern " +
                "al 2026-11-24",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Top 5 sustos de Hollow Lantern", "2026-11-24")
        ),
        change(
            "ponle rating 4 a la nota de la serie de Hollow Lantern",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Serie Hollow Lantern", "rating")
        ),
        change(
            "in my pending collabs, add the task elegir juego under every collab " +
                "that has no game yet",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Herrera", "Natalia Vega", "elegir juego")
        ),
        change(
            "me llegó hoy el brazo del micrófono, márcalo como entregado en pedidos",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("brazo articulado", "entregado")
        )
    )
}
