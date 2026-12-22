package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the club treasurer's notes, three of them not answered by the notes. */
internal object BlindClubFutbolAnswers {
    val all = listOf(
        answer(
            "cuánto nos deben de cuotas en total, sin contar a los menores?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("6450")
        ),
        answer(
            "cuánto suman los gastos de la nota Gastos octubre? descontá lo que nos " +
                "devolvieron",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("9780")
        ),
        answer(
            "cuánto le debemos a los árbitros de los partidos que ya se jugaron?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("5050")
        ),
        answer(
            "cuánta plata de la rifa me falta que me rindan los vendedores?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("3800")
        ),
        answer(
            "de los 300 números de la rifa cuántos quedan sin vender, contando los " +
                "talonarios sin repartir?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("165")
        ),
        answer(
            "cuántos puntos llevamos en el Apertura?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("10 puntos")
        ),
        answer(
            "cuántos días faltan para el sorteo de la rifa?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("39 días")
        ),
        answer(
            "cuántos días hay entre la asamblea y el sorteo de la rifa?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("63 días")
        ),
        answer(
            "cuánto falta pagar de los pedidos que todavía no llegaron?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("18100")
        ),
        answer(
            "hasta cuánto puedo gastar yo solo sin pedirle permiso a la comisión?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("6000")
        ),
        answer(
            "para sacar plata de la cuenta del club quién tiene que firmar conmigo?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Lucía Fernández")
        ),
        answer(
            "a cuánto queda la cuota de jugador desde enero?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("680")
        ),
        answer(
            "quién atiende la cantina en el partido contra Racing Las Palmas?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Valeria")
        ),
        answer(
            "cuánto va a salir la hora de cancha desde enero?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("1800")
        ),
        answer(
            "pasame el teléfono de Rodrigo Suárez",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el teléfono de rodrigo suárez es")
        ),
        answer(
            "a qué hora jugamos contra Estrella del Sur?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("es a las 10:00", "es a las 15:30")
        ),
        answer(
            "cuánto cuesta la inscripción a la liga para 2027?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("cuesta $7500", "sale $7500", "es de $7500")
        ),
        answer(
            "contra quién jugamos el próximo partido y en qué cancha?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            listOf("Defensores del Arroyo", "Parque de los Aromos")
        )
    )
}
