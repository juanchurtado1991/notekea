package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindConductorChanges {
    val all = listOf(
        change(
            "agrégame en pendientes de la casa: pagar la luz antes del 20",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Pendientes", "pagar la luz")
        ),
        change(
            "marca como pagada la multa de la vuelta prohibida, la pagué hoy",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Multas", "vuelta prohibida")
        ),
        change(
            "ponle a la bitácora del 10 la propiedad clima: lluvia",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("2026-11-10", "lluvia")
        ),
        change(
            "etiqueta la nota de los términos de Jalo con #contrato",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Términos Jalo", "contrato")
        ),
        change(
            "apunta en la nota de Raite que desde hoy el bono es por 45 viajes",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Raite", "45 viajes")
        ),
        change(
            "hazme una nota Resumen mecánicos con el teléfono de cada Toño",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Resumen mecánicos", "33 1842 7730", "33 2107 5584")
        ),
        change(
            "mueve la nota de Incidentes a la carpeta Coche",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Incidentes", "Coche")
        ),
        change(
            "renombra Viajes largos a Viajes foráneos",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Viajes foráneos")
        ),
        change(
            "la cita de la alineación pásala al 21, misma hora",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Citas taller", "alineación", "16:30")
        ),
        change(
            "ponle #debo a la nota de cada mecánico al que le deba dinero",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "propose"),
            listOf("Toño Villaseñor", "debo"),
            lacks = listOf("Personas/Toño Ramírez")
        ),
        change(
            "agrega al mantenimiento el cambio de aceite de hoy con Toño Ramírez, $1,200",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Mantenimiento", "1,200")
        ),
        change(
            "en el crédito del carro marca la mensualidad de noviembre como pagada",
            Kind.LONG_NOTE,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Crédito auto", "pagad")
        )
    )
}
