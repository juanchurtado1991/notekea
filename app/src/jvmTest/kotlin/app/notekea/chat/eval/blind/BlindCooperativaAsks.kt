package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCooperativaAsks {
    val all = listOf(
        ask(
            "mueve la entrega programada de doña Rosa al 22 de noviembre",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hernández", "Méndez")
        ),
        ask(
            "agrega en la nota de doña Rosa que ya entregó copia de su INE",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hernández", "Méndez")
        ),
        ask(
            "pasa la cita con la destilería al viernes 20",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "agrega 3000 de imprevistos al presupuesto",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("camioneta")
        ),
        ask(
            "agrega al final de la nota de octubre: cerrado el 2026-11-11",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Entregas", "Pagos")
        ),
        ask(
            "cambia la entrega a la tortillería a 7 toneladas",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("lote")
        ),
        ask(
            "cancela la entrega del 28",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hernández", "Celestino")
        ),
        ask(
            "pasa la cita a las 9 de la mañana",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("destilería", "tortillería")
        ),
        ask(
            "ponle status renovar al contrato",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("agave", "maíz")
        ),
        answer(
            "cuántos días faltan para la firma de la adenda?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "date", "answer"),
            computed = listOf("14 días")
        ),
        answer(
            "cuántos kilos entregó doña Rosa Méndez en octubre en total?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1390")
        ),
        change(
            "en el presupuesto de la camioneta sube combustible a 32000",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Camioneta", "32000")
        ),
        change(
            "mueve las entregas programadas de las dos doñas Rosas al 22 de noviembre",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Rosa Hernández", "Rosa Méndez")
        ),
        change(
            "en la nota de entregas de octubre agrega que Marcelina vuelve a entregar " +
                "en enero",
            Kind.AMBIGUOUS,
            listOf("search", "read", "append", "propose"),
            listOf("Entregas", "Marcelina", "enero")
        )
    )
}
