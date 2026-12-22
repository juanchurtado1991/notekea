package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindRestauranteAnswers {
    val all = listOf(
        answer(
            "cuánto le debo todavía a la carnicería?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("11700"),
            lacks = listOf("20750")
        ),
        answer(
            "cuántos días faltan para la boda Hernández Ruvalcaba?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("24 días")
        ),
        answer(
            "cuánto me queda por orden de birria " +
                "ya quitando lo que cuestan los ingredientes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("54")
        ),
        answer(
            "qué me deja más ganancia por orden, la torta ahogada " +
                "o los tacos al pastor? y cuánto me queda en la que gana?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("torta ahogada"),
            listOf("56.5")
        ),
        answer(
            "cuánto les voy a pagar esta semana a Carmen y a Diego " +
                "sin contar propinas?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("4000")
        ),
        answer(
            "cuánto suman los pedidos que todavía no me llegan?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("9185"),
            lacks = listOf("18115")
        ),
        answer(
            "cuánto vendí en octubre sin contar eventos y ya quitando las devoluciones?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("276000"),
            lacks = listOf("324000")
        ),
        answer(
            "el food truck vendió más en septiembre o en octubre? " +
                "de cuánto fue la diferencia?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("septiembre"),
            listOf("5550")
        ),
        answer(
            "cuándo se le vence la licencia a Luis Ochoa?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("18 de febrero")
        ),
        answer(
            "según el reglamento, hasta cuándo tengo para pagar el aguinaldo?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("15 de diciembre")
        ),
        answer(
            "de cuánto fue la multa de la inspección sanitaria del año pasado?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("4,350")
        ),
        answer(
            "qué día se descompuso la plancha del truck?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("6 de noviembre")
        ),
        answer(
            "cuántos días llevamos desde la última fumigación del restaurante?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("44 días")
        ),
        answer(
            "cuánto llevo cobrado en anticipos de los eventos?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("50000"),
            lacks = listOf("61000")
        ),
        answer(
            "cuánto me falta por cobrar de los eventos de diciembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("84800")
        ),
        answer(
            "cuál es el teléfono de Doña Licha?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("3615 2290", "3826 4417", "3637 1945", "3150 8806")
        ),
        answer(
            "cuánto vendió el food truck en agosto?",
            Kind.SEVERAL_NOTES,
            listOf("search", "list", "answer"),
            lacks = listOf("98300", "92750")
        ),
        answer(
            "cuándo fue la última inspección sanitaria del food truck?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        )
    )
}
