package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the bakery vault cannot settle (ask back), and look-alikes whose words settle them. */
internal object BlindPanaderiaAsks {
    val all = listOf(
        ask(
            "ya pagaron la factura pendiente de Quispe, márcala como pagada",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Julio", "Marleny")
        ),
        ask(
            "cambia el turno del sábado de Luis a la tarde",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Condori", "Apaza")
        ),
        ask(
            "cancela el pedido de Valle Sur",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("mantequilla", "azúcar")
        ),
        ask(
            "pasa la cita del sábado con Saúl a las 11",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("horno", "amasadora")
        ),
        ask(
            "en Presupuesto ponle status aprobado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("insumos", "planilla")
        ),
        ask(
            "agrega a Pendientes: revisar todo el lunes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pedidos", "Clientes")
        ),
        ask(
            "a Quispe súbele el crédito a 45 días",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Julio", "Marleny")
        ),
        ask(
            "adelanta el pedido pendiente al jueves",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("harina", "azúcar")
        ),
        ask(
            "corrige el monto de la factura del Hostal Los Tunales a 480",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("512", "448")
        ),
        change(
            "Marleny ya me pagó su factura pendiente, márcala como pagada",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("0233", "pagada")
        ),
        change(
            "pasa la entrega de la mantequilla al viernes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("P-119", "mantequilla")
        ),
        answer(
            "cuánto suma el presupuesto de insumos de noviembre?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("9210")
        ),
        change(
            "en los pendientes de clientes agrega: cotizar 50 panetones para Julio Quispe",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Clientes", "cotizar 50 panetones")
        ),
        answer(
            "qué día descansa Luis el repartidor?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("martes")
        )
    )
}
