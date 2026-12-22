package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Familia notes, each clear from its words. */
internal object BlindFamiliaChanges {
    val all = listOf(
        change(
            "agrégale a Valentina la tarea: plan de mejoramiento de química " +
                "para el 20 de nov",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Valentina - Colegio", "plan de mejoramiento")
        ),
        change(
            "Add insect repellent to the packing list",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Lista de equipaje")
        ),
        change(
            "Valentina ya entregó el laboratorio de química, márcalo",
            Kind.DOCUMENT,
            listOf("search", "tasks", "edit_note", "propose"),
            listOf("laboratorio de química")
        ),
        change(
            "ya pagué la pensión de noviembre de Lucía, actualízalo",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Pensiones", "pagado")
        ),
        change(
            "ponle a la nota del abuelo Hernando la propiedad proxima_cita: 2026-11-27",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Abuelo Hernando", "2026-11-27")
        ),
        change(
            "ponle el tag #reprobó a cada boletín que tenga una materia por debajo de 65",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "add_tag", "propose"),
            listOf("Boletín Valentina 3er periodo"),
            lacks = listOf("Boletín Samuel")
        ),
        change(
            "hazme una nota Resumen salud Samuel con su alergia, sus medicamentos " +
                "y sus próximas citas de pediatra y odontólogo",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "write_note", "propose"),
            listOf("Resumen salud Samuel", "maní", "2026-11-26", "2026-11-14")
        ),
        change(
            "mueve la nota de Gloria Pineda a la carpeta Abuelos",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Gloria Pineda", "Abuelos")
        ),
        change(
            "Rename the Cartagena trip plan to Cartagena 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Plan Cartagena diciembre", "Cartagena 2026")
        ),
        change(
            "la cita de odontología de Lucía pásala al 2026-12-05 a la misma hora",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Citas odontólogo", "2026-12-05", "10:20")
        ),
        change(
            "anota en el diario de hoy que Samuel ganó el partido de fútbol 3 a 1",
            Kind.DOCUMENT,
            listOf("list", "date", "write_note", "propose"),
            listOf("Diario", "3 a 1"),
            listOf("2026-11-11")
        ),
        change(
            "Add a to-do in Pendientes de la casa to replace Samuel's adrenaline " +
                "autoinjector before it expires, with the expiry date",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_task", "propose"),
            listOf("Pendientes de la casa", "2027")
        )
    )
}
