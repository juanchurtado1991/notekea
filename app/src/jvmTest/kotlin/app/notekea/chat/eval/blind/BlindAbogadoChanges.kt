package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindAbogadoChanges {
    val all = listOf(
        change(
            "agrégale a Lucía Fernández una tarea: pedir la constancia de ingresos " +
                "de Óscar antes del 20 de noviembre",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Lucía Fernández", "constancia de ingresos")
        ),
        change(
            "cámbiale el status a Ramiro Olvera a archivado",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Ramiro Olvera", "archivado")
        ),
        change(
            "ponle #adeudo a cada cliente que tenga una factura pendiente",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("Constructora Arista", "Lucía Fernández", "Héctor Galindo"),
            lacks = listOf("Mario Fernández", "Ramiro Olvera", "Patricia Ibarra")
        ),
        change(
            "hazme una nota Audiencias pendientes con todas las audiencias que vienen, " +
                "ordenadas por fecha",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf(
                "Audiencias pendientes",
                "Mario Fernández",
                "Lucía Fernández",
                "Héctor Galindo"
            ),
            lacks = listOf("constitucional")
        ),
        change(
            "mueve a Ramiro Olvera a una carpeta Archivo",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Ramiro Olvera", "Archivo")
        ),
        change(
            "en la carta de encargo sube el anticipo del 40% al 50%",
            Kind.LONG_NOTE,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Carta de encargo", "50%")
        ),
        change(
            "anota en la nota de Mario que la empresa subió su oferta a $120,000",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("Mario Fernández", "120000")
        ),
        change(
            "crea en Contactos una nota para la Lic. Mónica Esparza, la nueva abogada del " +
                "ferretero en lo de Arista",
            Kind.DOCUMENT,
            listOf("search", "write_note", "propose"),
            listOf("Mónica Esparza", "Contactos")
        ),
        change(
            "la audiencia de alimentos de Lucía se pasó al 2026-12-16 a las 13:00, " +
                "actualízala",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Lucía Fernández", "2026-12-16")
        ),
        change(
            "ponle a Patricia Ibarra la propiedad expediente: SUC-0412/2026",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Patricia Ibarra", "SUC-0412/2026")
        ),
        change(
            "hazme una nota en Honorarios con lo que me debe cada cliente",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Honorarios", "24000", "19000", "11000"),
            lacks = listOf("9500")
        ),
        change(
            "agrega a mi bitácora de ayer que hablé con Beatriz sobre el embargo de cuentas",
            Kind.DOCUMENT,
            listOf("date", "search", "append", "propose"),
            listOf("2026-11-10", "Beatriz")
        )
    )
}
