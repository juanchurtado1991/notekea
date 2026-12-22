package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions about the Blind Mudanza vault, three of which the notes do not answer. */
internal object BlindMudanzaAnswers {
    val all = listOf(
        answer(
            "¿cuánto hemos cobrado ya por los muebles?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("720")
        ),
        answer(
            "How much have we paid so far in Canadian immigration fees?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("585")
        ),
        answer(
            "¿cuántos días faltan para que caduque el pasaporte de Martina?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("37 días")
        ),
        answer(
            "how many days until our flight?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("70 days")
        ),
        answer(
            "¿a qué hora llegamos a Toronto?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("14:55")
        ),
        answer(
            "¿qué formulario hay que presentar en el aeropuerto para declarar " +
                "lo que llega en el contenedor?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("BSF186")
        ),
        answer(
            "¿quién va a ser el jefe de Marc en Toronto?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Priya Raman")
        ),
        answer(
            "¿cuál de los pisos tiene el alquiler más barato?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "answer"),
            listOf("High Park")
        ),
        answer(
            "¿cuánta diferencia de alquiler hay entre el piso más caro y el más barato?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "calculate", "answer"),
            computed = listOf("450")
        ),
        answer(
            "¿qué colegio queda más cerca si cogemos el piso de Davisville?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Riverdale Heights")
        ),
        answer(
            "al mes en Toronto, ¿cuánto suman los gastos sin contar el alquiler " +
                "ni la comida?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("945")
        ),
        answer(
            "si cambiamos 600 euros, ¿cuántos dólares canadienses son con nuestro " +
                "tipo de cambio?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("900")
        ),
        answer(
            "Where do we get the SIN number once we land?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Service Canada")
        ),
        answer(
            "¿quién les va a hacer la evaluación de inglés a los niños?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Okafor")
        ),
        answer(
            "¿Marc puede canjear el carnet de conducir español en Ontario " +
                "sin hacer examen?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("G1")
        ),
        answer(
            "¿cuál es el email de Jordi?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("harbourline", "pratsllorens")
        ),
        answer(
            "Who's the landlord of the Davisville apartment?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("landlord is elena", "landlord is kowalski")
        ),
        answer(
            "¿qué teléfono tiene la doctora del examen médico?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("418 275", "220 913", "555-0142")
        )
    )
}
