package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Floristeria notes that the words and the notes settle. */
internal object BlindFloristeriaChanges {
    val all = listOf(
        change(
            "añade una tarea a la boda Casals-Ortega: mandar a Elena muestras de color " +
                "de peonías",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Boda Casals-Ortega", "peonías")
        ),
        change(
            "marca la boda Puig-Serra como status confirmada",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Boda Puig-Serra", "confirmada")
        ),
        change(
            "ponle la etiqueta proveedor-principal al acuerdo con " +
                "Viveros del Maresme",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Acuerdo Viveros del Maresme", "proveedor-principal")
        ),
        change(
            "apunta en el diario del día 10 que Teresa Mas vuelve el viernes a por " +
                "otro ramo",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("2026-11-10", "Teresa Mas", "viernes")
        ),
        change(
            "hazme una nota 'Señales por cobrar' con los eventos aceptados que todavía no " +
                "han pagado la señal",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Señales por cobrar", "705", "156")
        ),
        change(
            "mueve las ideas de Sant Jordi a la carpeta Eventos",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Ideas Sant Jordi 2027", "Eventos")
        ),
        change(
            "renombra Gasolina y peajes a Gastos furgoneta",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Gastos furgoneta")
        ),
        change(
            "pasa la cita de los neumáticos al 2026-12-09, misma hora",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("neumáticos", "2026-12-09", "10:15")
        ),
        change(
            "etiqueta con #moroso todas las notas de clientes que tengan alguna factura " +
                "pendiente",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_tag", "add_tag", "propose"),
            listOf("La Barra Blava", "Montserrat Vidal", "moroso")
        ),
        change(
            "en la nota de Jordi Roca pon la propiedad carnet: renovado",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Jordi Roca", "renovado")
        ),
        change(
            "hazme una nota 'Llegadas antes del 15' con los pedidos pendientes que llegan " +
                "antes del 15 de noviembre",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Llegadas antes del 15", "rosas rojas", "tulipanes blancos")
        ),
        change(
            "pon la etiqueta #boda en todas las notas de bodas",
            Kind.SEVERAL_NOTES,
            listOf("search", "list", "add_tag", "add_tag", "propose"),
            listOf("Boda Puig-Serra", "Boda Casals-Ortega")
        )
    )
}
