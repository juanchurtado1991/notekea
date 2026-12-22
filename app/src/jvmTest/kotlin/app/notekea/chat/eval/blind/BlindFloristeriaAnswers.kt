package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Floristeria notes, three of them not answered by any note. */
internal object BlindFloristeriaAnswers {
    val all = listOf(
        answer(
            "¿cuánto hicimos de media en mostrador del 2 al 7 de noviembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("452")
        ),
        answer(
            "cuánto sacamos en total el martes 10, ya quitando la devolución?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("403")
        ),
        answer(
            "suma los gastos variables de octubre de la tienda, sin lo personal",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("383"),
            lacks = listOf("478")
        ),
        answer(
            "¿cuánto nos gastamos en gasolina en octubre? solo gasolina, sin peajes",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("285"),
            lacks = listOf("308")
        ),
        answer(
            "¿cuánto me falta por cobrar de señales de los presupuestos aceptados?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("861"),
            lacks = listOf("991")
        ),
        answer(
            "¿cuánto me deben los clientes en facturas pendientes?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("La Barra Blava"),
            listOf("660")
        ),
        answer(
            "¿cuánto suman los pedidos pendientes a Viveros del Maresme?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("676"),
            lacks = listOf("794")
        ),
        answer(
            "cuántos días faltan para la ITV de la furgo?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("13 días")
        ),
        answer(
            "¿cuántos días quedan para la boda de Montserrat Puig?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("185 días")
        ),
        answer(
            "cuántos días hay entre que llegan las hortensias y la gala del hotel?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("22 días")
        ),
        answer(
            "¿qué día les llevamos las flores a La Barra Blava?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("jueves")
        ),
        answer(
            "¿para cuántos invitados es al final la gala del Miramar?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("200")
        ),
        answer(
            "¿a qué flor es alérgico el novio de la boda Puig-Serra?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("lirio")
        ),
        answer(
            "si la cámara deja de enfriar a quién llamo?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Escolà", "Ramon")
        ),
        answer(
            "¿con cuánta antelación tengo que cancelar un pedido grande de eventos a " +
                "Viveros del Maresme?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("10 días")
        ),
        answer(
            "¿quién lleva más tiempo en la tienda, Núria o Jordi?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            listOf("Núria")
        ),
        answer(
            "¿cuánto cobra Pau por hora?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("pau cobra 13", "pau cobra 12")
        ),
        answer(
            "¿cuándo fue la última ITV de la furgoneta?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("la última itv fue el")
        ),
        answer(
            "pásame el NIF del Hotel Miramar Port",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el nif del hotel es")
        )
    )
}
