package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCooperativaAnswers {
    val all = listOf(
        answer(
            "cuántos kilos de espadín recibimos en octubre sin contar lo rechazado?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("7990")
        ),
        answer(
            "cuánto llevamos pagado por las entregas de octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("63495")
        ),
        answer(
            "cuánto le tengo que pagar a Aurelio ya con su anticipo descontado?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("11175")
        ),
        answer(
            "cuánto gastamos de diésel en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4630")
        ),
        answer(
            "cuánto nos queda del presupuesto de reparaciones de la camioneta?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("1050")
        ),
        answer(
            "cuánto se cobra ahorita por usar la camioneta para algo personal?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("300")
        ),
        answer(
            "cuántos días faltan para que se venza el seguro de la camioneta?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("109 días")
        ),
        answer(
            "por qué le rechazaron el agave a Marcelina y cuándo puede volver a entregar?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("enero")
        ),
        answer(
            "qué dice el estatuto si alguien falta a tres asambleas seguidas?",
            Kind.LONG_NOTE,
            listOf("search", "find", "answer"),
            listOf("voto")
        ),
        answer(
            "si le entregamos a la destilería un lote de 100 mil pesos con dos semanas " +
                "de retraso, de cuánto es la pena?",
            Kind.LONG_NOTE,
            listOf("search", "find", "calculate", "answer"),
            computed = listOf("6000")
        ),
        answer(
            "quién va a fumigar la bodega del maíz?",
            Kind.LONG_NOTE,
            listOf("search", "find", "answer"),
            listOf("Fumigaciones del Valle")
        ),
        answer(
            "cuántos socios activos tenemos?",
            Kind.DOCUMENT,
            listOf("search", "read", "count", "answer"),
            computed = listOf("13 socios")
        ),
        answer(
            "cuánto le falta a Bartolo para completar su aportación?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "find", "calculate", "answer"),
            computed = listOf("1300")
        ),
        answer(
            "doña Rosa Hernández entregó más agave en octubre o en noviembre?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("1,840", "1,260", "octubre")
        ),
        answer(
            "cuántos días lleva Bartolo en la coop?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("100 días")
        ),
        answer(
            "cuál es el teléfono de Fermín?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el teléfono de fermín es", "su teléfono es")
        ),
        answer(
            "cuánto pagamos de seguro de la camioneta en 2025?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("en 2025 pagamos", "en 2025 se pagaron")
        ),
        answer(
            "a cómo nos paga la tortillería el maíz amarillo?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("amarillo a \$8", "amarillo a 8 pesos", "amarillo también a")
        )
    )
}
