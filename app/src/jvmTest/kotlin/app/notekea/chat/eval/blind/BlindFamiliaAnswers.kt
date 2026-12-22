package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Familia notes, three of them not answered by the notes. */
internal object BlindFamiliaAnswers {
    val all = listOf(
        answer(
            "en qué materia va perdiendo Valentina?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Química", "61")
        ),
        answer(
            "quién sacó mejor promedio en el tercer periodo, Valentina o Samuel?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("Valentina"),
            listOf("86")
        ),
        answer(
            "a qué hora sale el vuelo de regreso de Cartagena?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("7:45")
        ),
        answer(
            "What's the hotel booking code for the Cartagena trip?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("CM-48217")
        ),
        answer(
            "cuántos días faltan para el viaje a Cartagena?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("38 días")
        ),
        answer(
            "cuántos días faltan para el cumple de Andrés?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("14 días")
        ),
        answer(
            "hay alguien de nosotros que no pueda comer mariscos en Cartagena?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Andrés")
        ),
        answer(
            "How many mg of losartan does grandma Rosa take per dose?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("50")
        ),
        answer(
            "cuál es el promedio de las glucometrías del abuelo en noviembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("130")
        ),
        answer(
            "quién tiene las llaves de repuesto del apartamento de la abuela Rosa?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Efraín")
        ),
        answer(
            "a qué es alérgico el abuelo Hernando?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("dipirona")
        ),
        answer(
            "cuánto hemos pagado de nuestro bolsillo este año en gastos médicos " +
                "de los niños?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("457"),
            lacks = listOf("777", "517", "837")
        ),
        answer(
            "cuánto me falta pagar del tour de islas y los traslados del viaje?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("930")
        ),
        answer(
            "qué refuerzo de vacuna le falta a Lucía y en cuántos días es?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            listOf("DPT"),
            listOf("29 días")
        ),
        answer(
            "Where is Lucía's pediatrician appointment on the 19th?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Calle 127", "504")
        ),
        answer(
            "qué nota sacó Samuel en química?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("61")
        ),
        answer(
            "What time does the school bus pick up Valentina?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("6:25")
        ),
        answer(
            "a qué hora es la cita del cardiólogo del abuelo Hernando?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("10:00")
        )
    )
}
