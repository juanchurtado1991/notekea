package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindInmueblesChanges {
    val all = listOf(
        change(
            "tarea en Bravo Murillo 212: revisar el inventario con Paula antes del 15/01",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Bravo Murillo 212", "inventario")
        ),
        change(
            "pon Jaén 9 como reservado",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Jaén 9", "reservado")
        ),
        change(
            "etiqueta Delicias 40 con #moroso",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Delicias 40", "moroso")
        ),
        change(
            "añade a proveedores el antenista: Antenas Sol, Iván Sol, 622 310 845",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Proveedores", "Iván Sol")
        ),
        change(
            "hazme una nota con los pisos de Javier Ortega, su inquilino y su renta",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf("Toledo 14", "Ercilla 22", "Laura Pons", "Diego Salas", "1150", "890")
        ),
        change(
            "mueve Renovaciones y IPC a la carpeta Finanzas",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Renovaciones y IPC", "Finanzas")
        ),
        change(
            "renombra Candidatos a Candidatos Jaén 9",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Candidatos Jaén 9")
        ),
        change(
            "la visita de Hugo Marín pásala al viernes 13 a las 17:30",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Visitas Jaén 9", "17:30")
        ),
        change(
            "pon #pago-pendiente en los pisos que todavía no han pagado noviembre",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("pago-pendiente", "Toledo 14", "Fuencarral 88", "Delicias 40"),
            lacks = listOf(
                "Ercilla 22",
                "Alonso Cano 5",
                "Arganzuela 3",
                "Bravo Murillo 212",
                "Jaén 9"
            )
        ),
        change(
            "a los propietarios con más de un piso ponles honorarios_revisados: 2027",
            Kind.SEVERAL_NOTES,
            listOf(
                "search",
                "read",
                "set_property",
                "set_property",
                "set_property",
                "propose"
            ),
            listOf("Javier Ortega", "Carmen Vidal", "Rosa Puig"),
            lacks = listOf("Javier Lozano", "Andrés Carrasco")
        ),
        change(
            "cierra la incidencia del termo de Ercilla 22",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Incidencias abiertas", "termo")
        ),
        change(
            "enlaza la nota de Jaén 9 con sus visitas",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Jaén 9", "Visitas Jaén 9")
        )
    )
}
