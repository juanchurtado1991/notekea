package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Streamer notes, three of them not answered by the notes. */
internal object BlindStreamerAnswers {
    val all = listOf(
        answer(
            "cuántas horas transmití en octubre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("39")
        ),
        answer(
            "cuál fue el promedio de viewers pico en los streams de noviembre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("53")
        ),
        answer(
            "cuánto gané en subs en el tercer trimestre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("397")
        ),
        answer(
            "which month before November had the most donations?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("83")
        ),
        answer(
            "cuánto llevo de donaciones este mes?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("89"),
            lacks = listOf("llevas 129")
        ),
        answer(
            "hasta cuándo tiene garantía el micrófono?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("2028")
        ),
        answer(
            "con cuánto aviso puedo terminar el contrato con Kinetiq?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("45")
        ),
        answer(
            "how many hours do I need to stream to get the Kinetiq year-end bonus?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("120")
        ),
        answer(
            "a qué fundación va la plata del maratón?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Patitas del Sumapaz"),
            lacks = listOf("va para la Fundación Lectores del Barrio")
        ),
        answer(
            "puedo pasar el maratón también por YouTube al mismo tiempo?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("15")
        ),
        answer(
            "cuántos días faltan para que termine la vigencia del acuerdo con Kinetiq?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("81 días")
        ),
        answer(
            "how many days has Café Altamira been sponsoring me?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("163 days")
        ),
        answer(
            "cuál de los dos Santis tiene más seguidores?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Morales")
        ),
        answer(
            "cuánto le debo a Mateo por los clips?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("54")
        ),
        answer(
            "who are my chat mods?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Laura Pineda", "trueno_bog")
        ),
        answer(
            "a qué hora es la reunión con Daniela?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("10:30")
        ),
        answer(
            "cuál es el teléfono de Santi Morales?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("su teléfono es", "el número es")
        ),
        answer(
            "cuánto gané en subs en noviembre?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("en noviembre ganaste", "en noviembre llevas")
        ),
        answer(
            "when does the warranty on my ring light end?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("ring light's warranty ends", "ring light is covered until")
        )
    )
}
