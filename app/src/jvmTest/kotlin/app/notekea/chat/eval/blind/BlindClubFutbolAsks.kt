package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the treasurer's notes cannot settle, and look-alikes whose words do settle them. */
internal object BlindClubFutbolAsks {
    val all = listOf(
        ask(
            "marcá como paga la cuota de noviembre de Rodrigo",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Pereira", "Suárez")
        ),
        ask(
            "agregale al presupuesto una línea de imprevistos de $1000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Rifa", "2027")
        ),
        ask(
            "pasá la reserva de cancha para las 20:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "marcá el pedido como entregado",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("camiseta", "pelota", "redes")
        ),
        ask(
            "anotá en la nota de Rodrigo que ya trajo el carné de salud",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pereira", "Suárez")
        ),
        ask(
            "marcá como pagado lo del árbitro",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "pasá el entrenamiento de la semana que viene al viernes",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "cambiá el premio de la rifa por una tablet",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Bicicleta", "Canasta", "Camiseta")
        ),
        change(
            "marcá como paga la cuota de octubre de Rodrigo Pereira",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Rodrigo Pereira", "Cuotas 2026")
        ),
        change(
            "marcá como pagado el árbitro del partido con Juventud del Cerrito",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Árbitros", "Juventud del Cerrito")
        ),
        answer(
            "cuánto suman los gastos del presupuesto de la rifa?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("5970")
        ),
        change(
            "pasá la reserva del amistoso con los veteranos para las 11:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Alquiler de cancha", "11:00")
        ),
        answer(
            "cuántos números vendieron entre los dos Rodrigos?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("38")
        ),
        change(
            "agregale el tag #finanzas a los dos presupuestos",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "add_tag", "propose"),
            listOf("Presupuesto", "Rifa", "finanzas")
        )
    )
}
