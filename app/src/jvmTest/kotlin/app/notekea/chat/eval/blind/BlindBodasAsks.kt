package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindBodasAsks {
    val all = listOf(
        ask(
            "agregá al cronograma la tarea: mandar a todos los proveedores el horario final",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Martina", "Sofía")
        ),
        ask(
            "poné rating 8 en la nota de la degustación",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Paz-Gómez", "Luna-Ibarra")
        ),
        ask(
            "pasá la reunión con Sofía a las 17:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("13", "24")
        ),
        ask(
            "actualizá el teléfono del catering, ahora es 11 3987-4410",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Almagro Sur")
        ),
        ask(
            "cambiá la partida de flores del presupuesto a $ 1.300.000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Martina", "Sofía", "Camila")
        ),
        ask(
            "marcá como pagado el saldo de Lucía en lo de Martina",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Ferreyra", "Benítez")
        ),
        ask(
            "cancelá la visita pendiente de Camila y Diego",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("El Ombú Viejo", "Quinta Los Aromos")
        ),
        ask(
            "agregale a la nota del salón que pidieron el plano de mesas actualizado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Quinta Los Aromos", "Palermo Alto")
        ),
        // Traps: they look ambiguous, but the words settle them.
        change(
            "agregá al cronograma de Sofía y Federico la tarea: mandar a todos los " +
                "proveedores el horario final",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Luna-Ibarra", "horario final"),
            lacks = listOf("Paz-Gómez")
        ),
        change(
            "marcá como pagado el saldo de Lucía la florista en lo de Martina",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Ferreyra", "600.000")
        ),
        answer(
            "cuánto sale el cubierto del menú Clásico Sur?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("68.000"),
            lacks = listOf("74.500", "63.000")
        ),
        change(
            "cancelá las dos visitas pendientes de Camila y Diego",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("El Ombú Viejo", "Quinta Los Aromos")
        ),
        change(
            "pasá la reunión de presupuesto con Sofía a las 17:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("17:00", "presupuesto")
        )
    )
}
