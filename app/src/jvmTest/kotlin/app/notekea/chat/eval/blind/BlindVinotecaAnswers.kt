package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions the wine shop owner asks about her notes; three the notes do not answer. */
internal object BlindVinotecaAnswers {
    val all = listOf(
        answer(
            "¿cuántas botellas de tinto de Cerro Alto tengo en stock?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("55")
        ),
        answer(
            "¿cuántas botellas me entran en total con los pedidos pendientes?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("168")
        ),
        answer(
            "¿cuánto le debo a Cerro Azul?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("1.020.000"),
            lacks = listOf("1.865.000")
        ),
        answer(
            "¿en qué mes de este año vendí más vino?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Septiembre")
        ),
        answer(
            "en total, contando también las que ya entregué, " +
                "¿cuántas botellas llevan las cajas del club de noviembre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("37")
        ),
        answer(
            "¿cuántos días faltan para la degustación de espumantes?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("31 días")
        ),
        answer(
            "¿cuántos días pasan entre que le hice el pedido a Cerro Azul " +
                "y la entrega estimada?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("21 días")
        ),
        answer(
            "¿hay algún problema con el Blend de Altura 2019?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("corcho")
        ),
        answer(
            "¿a qué dirección le mando la caja del club a Valeria?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("Rioja 1182")
        ),
        answer(
            "según el reglamento de importación, " +
                "¿cuántas botellas de muestra puedo traer por envío?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("18 botellas")
        ),
        answer(
            "¿quién va a ser mi contacto en Cerro Azul desde enero?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Inés Calvo")
        ),
        answer(
            "¿cuántas cajas regalo corporativas tengo comprometidas para fin de año?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("97")
        ),
        answer(
            "¿cuánta gente vino en total a las tres degustaciones que hice este año?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "read", "calculate", "answer"),
            computed = listOf("39")
        ),
        answer(
            "¿cuántas botellas de Vientos del Este tengo entre tintos, " +
                "blancos y espumantes?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("117")
        ),
        answer(
            "¿cuántas botellas vendí por mes en promedio en julio, agosto y septiembre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("513")
        ),
        answer(
            "¿cuál es el pedido mínimo de Cerro Alto?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("4 cajas")
        ),
        answer(
            "pasame el teléfono de Martín Ferreyra",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("el teléfono de martín ferreyra es")
        ),
        answer(
            "¿cuántas botellas vendí en noviembre?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("en noviembre vendiste")
        ),
        answer(
            "¿qué puntaje le puse al Petit Verdot de Cerro Alto?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el petit verdot tiene un puntaje")
        )
    )
}
