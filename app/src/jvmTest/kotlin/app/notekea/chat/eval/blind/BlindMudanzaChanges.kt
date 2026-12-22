package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Mudanza vault that the words and the notes make clear. */
internal object BlindMudanzaChanges {
    val all = listOf(
        change(
            "marca como hecha la traducción jurada del libro de familia",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("libro de familia")
        ),
        change(
            "marca el piso de High Park como descartado",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("High Park", "descartado")
        ),
        change(
            "tag my documents note with #urgent",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Documentos", "urgent")
        ),
        change(
            "crea la nota del diario de hoy: he llamado al Riverdale Heights y nos piden " +
                "el contrato de alquiler",
            Kind.DOCUMENT,
            listOf("date", "write_note", "propose"),
            listOf("Riverdale Heights"),
            listOf("2026-11-11")
        ),
        change(
            "Write a new note comparing the three apartments: rent, bedrooms and rating",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "write_note", "propose"),
            listOf("Leslieville", "Davisville", "High Park")
        ),
        change(
            "mueve la nota de Jordi Vidal a una carpeta nueva llamada Contactos Toronto",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Jordi Vidal", "Contactos Toronto")
        ),
        change(
            "rename my Gastos trámites note to Tasas IRCC",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Tasas IRCC")
        ),
        change(
            "cambia la hora del examen médico a las 11:30",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("11:30", "médico")
        ),
        change(
            "añade la etiqueta #con-garaje a los pisos que ofrecen plaza de garaje",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Davisville", "High Park")
        ),
        change(
            "pon el nivel de inglés de Pau en B2",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Pau", "B2")
        ),
        change(
            "añade al inventario que la bici de Martina va en el contenedor",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Inventario", "Martina")
        ),
        change(
            "add a task to Marc's job offer note: send the signed relocation form by Nov 20",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Marc", "relocation")
        ),
        change(
            "etiqueta con #toronto a todos los contactos que viven en Toronto",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Kowalski", "Jordi")
        )
    )
}
