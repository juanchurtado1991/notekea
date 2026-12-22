package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindConductorAsks {
    val all = listOf(
        ask(
            "mueve la cita del taller al viernes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "agrega a la nota de Toño que cierra los domingos",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ramírez", "Villaseñor")
        ),
        ask(
            "agrega una tarea en la nota del seguro: cotizar la renovación",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "agrega al presupuesto un renglón de imprevistos de $1,000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("casa")
        ),
        ask(
            "cambia la cita de Toño Villaseñor para el 20",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("alineación", "rótulas")
        ),
        ask(
            "marca la multa como pagada",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("vuelta prohibida")
        ),
        ask(
            "en viajes largos cámbiale la tarifa al viaje del aeropuerto, fueron $520",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Chapala", "Zapopan")
        ),
        ask(
            "marca como pagado el pago pendiente de la escuela de Sofi, ya lo hice",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("colegiatura", "material")
        ),
        answer(
            "cuánto le he pagado a Toño Ramírez este año? sin el alternador que devolvió",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4650")
        ),
        change(
            "cambia la cita con Toño Ramírez a las 11:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Citas taller", "11:00")
        ),
        answer(
            "cuántos días faltan para que venza el seguro del carro?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "date", "answer"),
            computed = listOf("65 días")
        ),
        change(
            "en el presupuesto del carro sube la gasolina a $8,500",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Presupuesto", "8,500")
        ),
        change(
            "agrega a las notas de los dos Toños que ya no abren en domingo",
            Kind.AMBIGUOUS,
            listOf("search", "append", "append", "propose"),
            listOf("Toño Ramírez", "Toño Villaseñor")
        )
    )
}
