package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Blind Floristeria requests that must be asked back, and traps whose words settle them. */
internal object BlindFloristeriaAsks {
    val all = listOf(
        ask(
            "mueve la cita de la furgoneta al viernes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("ITV", "neumáticos")
        ),
        ask(
            "añade 10 jarrones al inventario",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Tienda", "Eventos")
        ),
        ask(
            "pon en la nota de Montserrat que prefiere que le escriban por WhatsApp",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Puig", "Vidal")
        ),
        ask(
            "marca el seguro como renovado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Tienda", "Furgoneta")
        ),
        ask(
            "pasa el pedido de Viveros del Maresme al lunes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("rosas", "hortensias")
        ),
        ask(
            "cambia la fecha de la boda al sábado siguiente",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Puig", "Casals")
        ),
        ask(
            "sube la suscripción semanal a 45 €",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("La Barra Blava", "Miramar", "Ribas")
        ),
        ask(
            "pasa la cita con Montserrat Puig a las 19:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("ramo", "finca")
        ),
        answer(
            "¿a qué hora es la ITV de la furgo?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("8:30")
        ),
        answer(
            "¿cuánto ha pagado de señal Montserrat Puig?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("960")
        ),
        change(
            "en el inventario de la tienda deja la cinta de raso en 2 rollos",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("cinta de raso")
        ),
        change(
            "añade a la nota de Montserrat Vidal la tarea de confirmar el número de " +
                "centros de mesa",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Montserrat Vidal", "centros de mesa")
        ),
        answer(
            "¿cuánto pagamos al año entre los dos seguros?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("955")
        )
    )
}
