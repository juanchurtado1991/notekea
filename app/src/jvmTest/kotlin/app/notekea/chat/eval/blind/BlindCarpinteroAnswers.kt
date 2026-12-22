package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCarpinteroAnswers {
    val all = listOf(
        answer(
            "¿cuántos días pasaron entre la señal de Iñaki Zubiaurre y la de Iñaki Larrea?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("17 días")
        ),
        answer(
            "¿cuánto me ha costado de media cada visita al taller de la furgoneta? " +
                "cuenta todas las que tengo apuntadas",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("250")
        ),
        answer(
            "¿cuánto gasté en octubre en compras que no fueran madera? " +
                "sin contar lo devuelto",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("376")
        ),
        answer(
            "¿cuánto les debo todavía a los proveedores?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("506")
        ),
        answer(
            "¿cuántas horas llevo apuntadas este mes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("55")
        ),
        answer(
            "¿cuál fue mi media de horas por semana en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("39")
        ),
        answer(
            "¿cuántos días me quedan para entregar la barra del Txoko?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("70 días")
        ),
        answer(
            "¿cuánto llevo gastado en casa este mes sin contar el alquiler?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("492")
        ),
        answer(
            "¿qué encargos tengo que entregar en diciembre?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "answer"),
            listOf("Zubiaurre", "Larrea", "Sáez")
        ),
        answer(
            "¿qué acabado va a llevar la cuna de Begoña?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("cera dura")
        ),
        answer(
            "¿con quién hablo en el Txoko para lo de la barra? y su teléfono",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Maite", "944 216 803")
        ),
        answer(
            "¿qué mascarilla tengo que ponerme para cortar MDF?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("FFP3")
        ),
        answer(
            "¿cada cuánto le cambio el filtro al aspirador de virutas?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("40 horas")
        ),
        answer(
            "¿a qué altura va al final la barra del Txoko?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("108")
        ),
        answer(
            "¿a qué hora tengo el médico?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("9:15")
        ),
        answer(
            "¿qué le devolví a Herrajes Deusto y cuánto me abonaron?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("correderas", "214")
        ),
        answer(
            "¿cuánto cobro yo por hora?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("cobras 35", "tu tarifa es de 35")
        ),
        answer(
            "¿qué teléfono tiene Koldo Arrieta?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf(
                "su teléfono es",
                "634 718 260",
                "677 210 584",
                "688 412 907",
                "944 216 803"
            )
        ),
        answer(
            "¿cuánto me costó la ingletadora?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("la ingletadora costó", "la ingletadora te costó")
        )
    )
}
