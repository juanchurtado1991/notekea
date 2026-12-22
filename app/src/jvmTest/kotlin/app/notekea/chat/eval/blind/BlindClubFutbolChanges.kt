package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the club treasurer's notes, each one settled by the words and the notes. */
internal object BlindClubFutbolChanges {
    val all = listOf(
        change(
            "agregá a mis pendientes: cobrarle a Matías Cabrera setiembre, " +
                "octubre y noviembre",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Pendientes", "Matías Cabrera")
        ),
        change(
            "ponele status cerrado a Gastos octubre",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Gastos octubre", "cerrado")
        ),
        change(
            "agregale el tag #moroso a la nota de Rodrigo Pereira",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Rodrigo Pereira", "moroso")
        ),
        change(
            "anotá en caja chica: 2026-11-11 cal para marcar la cancha −$480",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("Caja chica", "480")
        ),
        change(
            "haceme una nota Deudores noviembre con los socios que deben noviembre",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf(
                "Deudores noviembre",
                "Rodrigo Suárez",
                "Matías Cabrera",
                "Andrés Larrosa",
                "Joaquín Silveira"
            )
        ),
        change(
            "mové la nota de Néstor Píriz a Personas",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Néstor Píriz", "Personas")
        ),
        change(
            "renombrá Rifa fin de año a Rifa Navidad 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Rifa Navidad 2026")
        ),
        change(
            "las camisetas ahora llegan el 2026-11-28, cambialo en pedidos",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Pedidos", "2026-11-28")
        ),
        change(
            "poné el tag #debe-rifa en las notas de los vendedores que no rindieron todo",
            Kind.SEVERAL_NOTES,
            listOf("read", "calculate", "search", "add_tag", "add_tag", "propose"),
            listOf("Valeria Rodríguez", "Rodrigo Pereira", "debe-rifa")
        ),
        change(
            "en alquiler de cancha agregá una tarea: pagarle a Néstor la seña " +
                "del amistoso",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Alquiler de cancha", "seña")
        ),
        change(
            "en plantel primera linkeá a Rodrigo Suárez a su nota",
            Kind.DOCUMENT,
            listOf("read", "link", "propose"),
            listOf("Plantel primera", "Rodrigo Suárez")
        ),
        change(
            "escribime una nota Resumen rifa para la comisión: cuántos números " +
                "se vendieron, cuánto se rindió y quién debe",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "write_note", "propose"),
            listOf("Resumen rifa", "Valeria Rodríguez", "Rodrigo Pereira"),
            listOf("135", "23200", "3800")
        )
    )
}
