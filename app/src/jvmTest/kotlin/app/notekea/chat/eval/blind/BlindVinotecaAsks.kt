package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle what looks ambiguous. */
internal object BlindVinotecaAsks {
    val all = listOf(
        ask(
            "agregá al presupuesto 2027 una línea de $ 150.000 para imprevistos",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("club")
        ),
        ask(
            "anotá en la nota de Martín que en diciembre paga por transferencia",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Gálvez", "Ferreyra")
        ),
        ask(
            "mové la degustación a las 21 hs",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Luján", "Blancos")
        ),
        ask(
            "cambiá la entrega del pedido pendiente al 30 de noviembre",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Cerro Azul", "Vientos del Este")
        ),
        ask(
            "bajá a 30 el stock del Malbec Reserva",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Cerro Azul", "Cerro Alto")
        ),
        ask(
            "agregame una tarea para llamar a Lucía el lunes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pereyra", "Bustos")
        ),
        ask(
            "marcá como pagado el pedido de la clínica",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("del Parque", "San Roque")
        ),
        ask(
            "marcá como hecho lo del técnico",
            Kind.AMBIGUOUS,
            listOf("tasks", "ask_user"),
            listOf("cámara de frío", "aire acondicionado")
        ),
        change(
            "pasá la degustación de Blancos de verano a las 21:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Blancos de verano", "21:00")
        ),
        change(
            "anotale a Martín Ferreyra que en enero pausa la caja",
            Kind.AMBIGUOUS,
            listOf("read", "append", "propose"),
            listOf("Martín Ferreyra", "enero")
        ),
        answer(
            "en el presupuesto 2027 del club, ¿cuánto tengo para envíos?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("640.000"),
            lacks = listOf("720.000")
        ),
        change(
            "bajá a 30 el stock del Malbec Reserva de Cerro Alto",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Cerro Alto", "30")
        ),
        change(
            "marcá como hechas las dos llamadas al técnico",
            Kind.AMBIGUOUS,
            listOf("tasks", "edit_note", "propose"),
            listOf("cámara de frío", "aire acondicionado")
        )
    )
}
