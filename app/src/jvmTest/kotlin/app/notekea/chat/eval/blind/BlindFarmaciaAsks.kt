package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFarmaciaAsks {
    val all = listOf(
        ask(
            "agrega 'revisar extintor' al checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("checklist")
        ),
        ask(
            "en Precios deja el ibuprofeno en $1.590",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("venta")
        ),
        ask(
            "marca como recibido el pedido de Pacífico Sur",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "saca a Camila del turno del 29, la reemplaza Javiera",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Rojas", "Fuentes")
        ),
        ask(
            "Camila cambió de celular, ponle el nuevo en su nota: +56 9 4410 2277",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Rojas", "Fuentes")
        ),
        ask(
            "pasa la visita del representante al viernes",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Austral", "del Pacífico", "Pacífico Sur")
        ),
        ask(
            "en la nota de Droguería Pacífico agrega la tarea: pedir lista de precios 2027",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("del Pacífico", "Pacífico Sur")
        ),
        ask(
            "ya pagué la factura de Austral, márcala pagada",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        // Traps: they look ambiguous, but their words settle them.
        change(
            "marca como recibido el pedido de la insulina",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("P-1190"),
            lacks = listOf("P-1195")
        ),
        change(
            "agrega 'revisar extintor' al checklist de apertura",
            Kind.AMBIGUOUS,
            listOf("read", "add_task", "propose"),
            listOf("revisar extintor"),
            lacks = listOf("Normativa")
        ),
        change(
            "Camila Fuentes no puede el domingo 29, ponle a Matías en su lugar",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Turnos", "Matías")
        ),
        change(
            "cambia la visita de Valentina a las 15:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Agenda", "15:00")
        ),
        change(
            "la A-1534 la pagué hoy, márcala pagada",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("A-1534", "pagada"),
            lacks = listOf("A-1561")
        ),
        answer(
            "cuál es el celular de Camila Rojas?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("5531 0982"),
            lacks = listOf("6274 1135")
        )
    )
}
