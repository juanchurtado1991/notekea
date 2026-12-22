package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Familia notes cannot settle, then traps whose words do settle them. */
internal object BlindFamiliaAsks {
    val all = listOf(
        ask(
            "ponme un recordatorio para la reunión con la profe Marta",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Gil", "Quintero")
        ),
        ask(
            "cambia la cita del pediatra para el viernes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Lucía", "Samuel")
        ),
        ask(
            "Move Lucía's pediatrician appointment one week later",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("19")
        ),
        ask(
            "agrega una línea de imprevistos de 200 mil al presupuesto",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Viaje", "Casa")
        ),
        ask(
            "añade ibuprofeno a la nota de medicamentos",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("abuelos")
        ),
        ask(
            "What's Dr. Felipe's copay?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Arango", "Cárdenas")
        ),
        ask(
            "cancela la cita del odontólogo del sábado",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Valentina", "Samuel")
        ),
        ask(
            "Samuel ya terminó la tarea, márcala como hecha",
            Kind.AMBIGUOUS,
            listOf("search", "tasks", "ask_user"),
            listOf("maqueta", "geometría")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "a qué hora es la reunión con Marta Quintero?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("12:30")
        ),
        change(
            "Move Samuel's pediatrician appointment to 2026-12-02, same time",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Citas pediatra", "2026-12-02", "3:00")
        ),
        change(
            "agrega 150 mil de parqueadero del aeropuerto al presupuesto del viaje",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Viaje", "parqueadero"),
            lacks = listOf("Casa/Presupuesto")
        ),
        answer(
            "cuánto es el copago con cada uno de los dos doctores Felipe?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "answer"),
            listOf("Arango", "Cárdenas", "38", "25")
        ),
        answer(
            "en qué categoría del presupuesto de la casa nos pasamos en noviembre?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Transporte")
        ),
        change(
            "Add vitamin D 1000 IU in the morning to grandpa Hernando's medicines",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Hernando", "vitamin")
        )
    )
}
