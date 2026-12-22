package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Hostal notes that the words and the notes make clear. */
internal object BlindHostalChanges {
    val all = listOf(
        change(
            "agrega a Pedidos una tarea: llamar a Colchones Andinos para confirmar la " +
                "entrega",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Pedidos", "Colchones Andinos")
        ),
        change(
            "Valeria Rojas ya pagó, ponle pago: pagado en su nota",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Valeria Rojas", "pagado")
        ),
        change(
            "tag Klaus Becker's note #repeat",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Klaus Becker", "repeat")
        ),
        change(
            "en el diario del 10 de noviembre anota que Valeria pidió toallas extra",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("2026-11-10", "toallas extra")
        ),
        change(
            "hazme una nota 'Llegadas próximas' con las reservas que llegan entre el 12 " +
                "y el 20 de noviembre",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Llegadas próximas", "Emily Smith", "Hana Sato")
        ),
        change(
            "mueve Objetos olvidados a la carpeta Operaciones",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Objetos olvidados", "Operaciones")
        ),
        change(
            "rename the Montaña de Colores note to Rainbow Mountain",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Rainbow Mountain")
        ),
        change(
            "la factura F-0662 de la lavandería ya está pagada, actualízala",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("F-0662", "pagada")
        ),
        change(
            "ponle #debe a las notas de los huéspedes que todavía no pagan su reserva de " +
                "noviembre",
            Kind.SEVERAL_NOTES,
            listOf("read", "list", "read", "add_tag", "add_tag", "propose"),
            listOf("Valeria Rojas", "Emily Smith", "debe")
        ),
        change(
            "add #machu-picchu to the note of every guest who booked a Machu Picchu tour",
            Kind.SEVERAL_NOTES,
            listOf("read", "list", "add_tag", "add_tag", "propose"),
            listOf("John Smith", "Emily Smith", "machu-picchu")
        ),
        change(
            "en Tarifas 2026 sube la temporada alta de la 101 a 220",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Tarifas 2026", "220")
        ),
        change(
            "crea una nota 'Comisiones por cobrar' con las comisiones de tours que me " +
                "faltan cobrar y el total",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "write_note", "propose"),
            listOf("Comisiones por cobrar", "John Smith", "Emily Smith"),
            listOf("193")
        )
    )
}
