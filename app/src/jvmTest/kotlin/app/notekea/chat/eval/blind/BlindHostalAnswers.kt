package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Hostal notes, three of them not answered by the notes. */
internal object BlindHostalAnswers {
    val all = listOf(
        answer(
            "cuánto le debo a la lavandería?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("425")
        ),
        answer(
            "cuánto llevo cobrado en comisiones de tours este mes?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("123")
        ),
        answer(
            "cuánto me falta cobrar de las reservas de noviembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2120")
        ),
        answer(
            "what do my november Booking reservations add up to, minus the cancelled one?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1480")
        ),
        answer(
            "cuánto le toca a Booking de comisión por la reserva de Emily Smith?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("96")
        ),
        answer(
            "how much did I spend on supplies in november, not counting breakfast stuff?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("329")
        ),
        answer(
            "average score of my Booking and Hostelworld reviews?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("8.5")
        ),
        answer(
            "how many days till the Ortiz family arrives?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("39 days")
        ),
        answer(
            "how many days between Klaus Becker's two check-ins?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("54 days")
        ),
        answer(
            "cuántos días faltan para que venza el certificado ITSE?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("105 días")
        ),
        answer(
            "qué observación dejó pendiente el inspector de Defensa Civil?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("luz de emergencia")
        ),
        answer(
            "a qué hora se cierra la puerta principal?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("23:30")
        ),
        answer(
            "hasta qué hora se puede pedir el box breakfast?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("20:00")
        ),
        answer(
            "Emily Smith tiene alguna alergia?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("maní")
        ),
        answer(
            "de quién es el cargador olvidado y cuándo vuelve al hostal?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Klaus Becker", "28")
        ),
        answer(
            "cuál es el teléfono de Emily Smith?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el teléfono de emily smith es")
        ),
        answer(
            "qué puntaje le dio Valeria Rojas al hostal?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("valeria rojas le dio un", "valeria rojas le puso un")
        ),
        answer(
            "what time does the train leave for Emily's Machu Picchu tour?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf(
                "train leaves at 04:30",
                "train leaves at 4:30",
                "train departs at 04:30"
            )
        )
    )
}
