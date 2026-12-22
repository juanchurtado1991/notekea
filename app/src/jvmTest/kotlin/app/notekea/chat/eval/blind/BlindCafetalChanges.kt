package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCafetalChanges {
    val all = listOf(
        change(
            "agregá a El Higuerón la tarea de chapear la calle de abajo",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("El Higuerón", "chapear")
        ),
        change(
            "poné el status de Alto Palmira como en cosecha",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Alto Palmira", "en cosecha")
        ),
        change(
            "ponele la etiqueta #cobrar a cada comprador que tenga una factura pendiente",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Hotel Las Nubes", "Mauricio Rodríguez", "cobrar"),
            lacks = listOf("Esteban")
        ),
        change(
            "agregale a la nota de José Vindas que hoy pidió un adelanto de ₡15.000",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("José Vindas", "15.000")
        ),
        change(
            "haceme una nota que se llame Pendientes de cobro con las facturas que me deben",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Pendientes de cobro", "F-0124", "F-0127", "F-0131"),
            lacks = listOf("960")
        ),
        change(
            "mové Renovación de lotes a la carpeta Cosecha",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Renovación de lotes", "Cosecha")
        ),
        change(
            "cambiale el nombre a Catación noviembre por Catación 2026-11-05",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Catación 2026-11-05")
        ),
        change(
            "en la planilla de la semana 45 poné a Kendall Ortiz como pagado",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Kendall Ortiz", "semana 45")
        ),
        change(
            "ponele #revisar-broca a los lotes que están arriba de 1500 metros",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("La Quebrada", "Alto Palmira", "revisar-broca"),
            lacks = listOf("El Higuerón")
        ),
        change(
            "en los pedidos del agroservicio marcá el de los canastos como recibido hoy",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("canastos", "recibido")
        ),
        change(
            "en la nota del hotel cambiá el contacto, ahora es Marco Calderón",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Hotel Las Nubes", "Marco Calderón")
        ),
        change(
            "haceme una nota nueva Cosecha a la fecha con los kg de fruta de cada lote " +
                "hasta hoy, sin contar lo rechazado en el recibidor",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "write_note", "propose"),
            listOf("Cosecha a la fecha"),
            listOf("830", "490")
        )
    )
}
