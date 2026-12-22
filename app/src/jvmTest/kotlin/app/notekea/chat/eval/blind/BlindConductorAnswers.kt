package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindConductorAnswers {
    val all = listOf(
        answer(
            "cuánto saqué con Raite en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("9500")
        ),
        answer(
            "cuánto llevo de Jalo en noviembre sin contar propinas",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("7260")
        ),
        answer(
            "cuánto he juntado de propinas este mes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("470")
        ),
        answer(
            "cuánto llevo de mi bolsa en gasolina en noviembre? lo de los vales no cuenta",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4127")
        ),
        answer(
            "cuánto le he pagado a Toño Villaseñor este año?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("6000")
        ),
        answer(
            "cuánto debo de multas?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1955")
        ),
        answer(
            "cuántos días faltan para la verificación?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("23 días")
        ),
        answer(
            "según el último estado de cuenta, cuánto debo todavía del carro?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("171,480")
        ),
        answer(
            "qué calificación mínima pide Jalo para no darte de baja?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("4.6")
        ),
        answer(
            "cuánto me va a cobrar Jalo de comisión en diciembre?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("28")
        ),
        answer(
            "cuánto pagué de deducible cuando me chocaron?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("9,800")
        ),
        answer(
            "cuánto me retiene Raite de ISR?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("2.1")
        ),
        answer(
            "cuántos km hice el martes 10?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("217")
        ),
        answer(
            "cuánto me falta para la meta del enganche?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("19300")
        ),
        answer(
            "quién me puso el alternador y cuánta garantía da en eso?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Ramírez", "6 meses")
        ),
        answer(
            "cuántos días pasaron del choque de septiembre a que me entregaron el carro?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("15 días")
        ),
        answer(
            "pásame el cel de Don Chuy",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("el número de don chuy es", "su número es", "su cel es")
        ),
        answer(
            "cuánto saqué con Raite en septiembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("en septiembre sacaste", "en septiembre ganaste")
        ),
        answer(
            "cuánto me va a cobrar Toño Villaseñor por la alineación?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("la alineación cuesta", "la alineación te cuesta")
        )
    )
}
