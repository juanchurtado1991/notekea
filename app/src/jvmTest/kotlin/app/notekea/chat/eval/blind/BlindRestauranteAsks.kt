package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindRestauranteAsks {
    val all = listOf(
        // Two notes named Mantenimiento: Restaurante/ and Food truck/.
        ask(
            "agrega a mantenimiento: revisar extintores",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Restaurante", "Food truck")
        ),
        // Two notes named Inventario semanal, both list aceite vegetal.
        ask(
            "actualiza el inventario semanal, ya no hay aceite",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Restaurante", "Food truck")
        ),
        // Luis Ramírez and Luis Ochoa.
        ask(
            "cuánto le pago a Luis por turno?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ramírez", "Ochoa")
        ),
        // Both Luis work on Sunday 15.
        ask(
            "dale el domingo libre a Luis",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Ramírez", "Ochoa")
        ),
        // XV años Sofía Márquez and Bautizo Sofía Treviño.
        ask(
            "agrega al evento de Sofía que quieren mesa de postres",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Márquez", "Treviño")
        ),
        // Four pending orders in Pedidos pendientes.
        ask(
            "cambia la entrega del pedido al lunes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Doña Licha", "Abarrotes Sánchez")
        ),
        // Three appointments in Food truck/Mantenimiento.
        ask(
            "pasa la cita del food truck una hora más tarde",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Afinación", "llantas")
        ),
        // Two pending invoices of the butcher: F-1034 and F-1047.
        ask(
            "pásale a pagada la factura pendiente de la carnicería",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("F-1034", "F-1047")
        ),
        // Traps: the words settle them.
        answer(
            "qué me falta resurtir en el inventario del food truck?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("tortilla", "pastor", "piña"),
            lacks = listOf("guajillo")
        ),
        change(
            "ponle #urgente a la nota de mantenimiento del food truck",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "propose"),
            listOf("urgente", "Food truck")
        ),
        answer(
            "cuánto gana Luis Ochoa por turno?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("420"),
            lacks = listOf("450")
        ),
        change(
            "agrega al evento de Sofía Treviño que quieren mesa de postres",
            Kind.AMBIGUOUS,
            listOf("search", "read", "append", "propose"),
            listOf("Bautizo Sofía Treviño", "mesa de postres"),
            lacks = listOf("Márquez")
        ),
        change(
            "marca como pagadas las dos facturas pendientes de la carnicería",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("F-1034", "F-1047")
        )
    )
}
