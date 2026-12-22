package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Blind Hostal requests that must be asked back, and traps whose words settle them. */
internal object BlindHostalAsks {
    val all = listOf(
        ask(
            "mueve la visita del gasfitero al lunes 16",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("14", "26")
        ),
        ask(
            "cambia la entrega del pedido para el viernes",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("toallas", "café")
        ),
        ask(
            "agrega al presupuesto una línea de pintura por S/ 400",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "ponle la etiqueta #cerrado a la nota Noviembre",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Reservas", "Tours")
        ),
        ask(
            "pasa el turno del sábado de Lucía al domingo",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Huamán", "Condori")
        ),
        ask(
            "al huésped Smith ponle la etiqueta #vip",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("John", "Emily")
        ),
        ask(
            "move the Smith booking in november to room 201",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("John", "Emily")
        ),
        ask(
            "reschedule the maintenance visit to 11:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("14", "19", "26")
        ),
        change(
            "pasa la visita del electricista a las 17:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Mantenimiento", "17:00")
        ),
        change(
            "en el presupuesto de 2027 sube marketing a 3500",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("marketing", "3500")
        ),
        answer(
            "cuánto suman las reservas de noviembre de los dos Smith?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("1360")
        ),
        change(
            "a Lucía Condori agrégale la tarea 'entregar llaves del depósito' antes de " +
                "sus vacaciones",
            Kind.AMBIGUOUS,
            listOf("read", "add_task", "propose"),
            listOf("Lucía Condori", "entregar llaves del depósito")
        ),
        change(
            "in Tours/Noviembre add a row: 2026-11-26, Valle Sagrado, Pierre Lambert, " +
                "Qosqo Andes Travel, 1 person, 120",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Pierre Lambert", "Valle Sagrado")
        )
    )
}
