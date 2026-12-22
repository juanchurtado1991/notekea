package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindAcademiaIdiomasAsks {
    val all = listOf(
        ask(
            "pon el presupuesto como aprobado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("presupuesto")
        ),
        ask(
            "mete en el presupuesto una partida de 150 € para otros gastos",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("presupuesto")
        ),
        ask(
            "añádeme una tarea para revisar con Lucía sus horas de noviembre",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moreno", "Herrera")
        ),
        ask(
            "apunta en la ficha de Lucía que el lunes 16 no puede venir",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moreno", "Herrera")
        ),
        ask(
            "pasa la prueba de nivel al lunes 16 a la misma hora",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Irene", "Tomás", "Nuria")
        ),
        ask(
            "cambia el grupo de B1 al aula 4",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("mañana", "tarde")
        ),
        ask(
            "marca como cobrado el pago pendiente de Marta",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("octubre", "noviembre")
        ),
        ask(
            "marca como recibido el pedido de Sonotec",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Proyector", "Auriculares")
        ),
        change(
            "marca como aprobado el presupuesto de eventos",
            Kind.AMBIGUOUS,
            listOf("read", "set_property", "propose"),
            listOf("presupuesto", "aprobado"),
            lacks = listOf("gestión")
        ),
        answer(
            "¿cuántas horas a la semana tiene Lucía Herrera?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("9 horas")
        ),
        change(
            "sube a 98 € la cuota de los dos grupos de B1",
            Kind.AMBIGUOUS,
            listOf("read", "set_property", "propose"),
            listOf("mañana", "tarde", "98")
        ),
        change(
            "marca como cobrados los dos pagos pendientes de Marta Giménez",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Marta Giménez", "octubre", "noviembre")
        ),
        answer(
            "¿cuántas horas sumaron las dos Lucías en octubre?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("122")
        )
    )
}
