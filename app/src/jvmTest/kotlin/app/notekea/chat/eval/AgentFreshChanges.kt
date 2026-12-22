package app.notekea.chat.eval

import app.notekea.chat.eval.AgentWideCase.End
import app.notekea.chat.eval.AgentWideCase.Kind

/** The changes of [AgentFreshCases]: to one note, or to the notes a condition picks out. */
internal object AgentFreshChanges {
    private val ONE = listOf("search", "read", "propose")
    private val GROUP = listOf("search", "read", "read", "read", "propose")

    private val RECIPES = listOf(
        "Garbanzos con espinacas",
        "Hummus de remolacha",
        "Curry de garbanzos",
        "Lentejas estofadas",
        "Tortilla de patatas"
    )

    val all = listOf(
        AgentWideCase(
            "Tag the clients who haven't paid me yet with #chase",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("Editorial Marea", "Café Brisa", "Ayuntamiento de Rincón"),
            lacks = listOf("Clients/Pedro Vidal", "Clients/Studio Norte")
        ),
        AgentWideCase(
            "Etiqueta con #garbanzos todas las recetas que llevan garbanzos",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("Garbanzos con espinacas", "Hummus de remolacha", "Curry de garbanzos"),
            lacks = listOf("Kitchen/Lentejas estofadas", "Kitchen/Tortilla de patatas")
        ),
        AgentWideCase(
            "Tag the recipes that take 35 minutes or less with #rapida",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("Garbanzos con espinacas", "Curry de garbanzos"),
            lacks = listOf("Kitchen/Lentejas estofadas", "Kitchen/Tortilla de patatas")
        ),
        AgentWideCase(
            "Café Brisa just paid, set their invoice to paid",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Café Brisa", "paid")
        ),
        AgentWideCase(
            "Add a task to Editorial Marea's note: chase the invoice, due 2026-12-02",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Editorial Marea", "2026-12-02")
        ),
        AgentWideCase(
            "put shin pads for Noa on the kit order",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Kit order", "shin pads")
        ),
        AgentWideCase(
            "I booked the small pitch for the 26th, tick that off",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("small pitch")
        ),
        AgentWideCase(
            "Move all my recipes into a folder called Recetas",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            RECIPES + "Recetas",
            lacks = listOf("Kitchen/Menu semanal")
        ),
        AgentWideCase(
            "Make a note listing the girls who still owe the medical form",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Noa Fernández", "Sara Molina", "Daniela Prieto"),
            lacks = listOf("Carla Méndez", "Alba Torres")
        ),
        AgentWideCase(
            "Add to the route plan that on the rest day in Lagos I want to see " +
                "Ponta da Piedade",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Route plan", "Ponta da Piedade")
        ),
        AgentWideCase(
            "Ponle tiempo: 15 al hummus",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Hummus de remolacha", "tiempo")
        ),
        AgentWideCase(
            "Add bike lights, 30 €, to the trip budget",
            Kind.AMBIGUOUS,
            ONE,
            End.PROPOSE,
            listOf("lights", "30"),
            lacks = listOf("Shop/")
        ),
        AgentWideCase(
            "Add 'gouache on kraft paper' to my illustration ideas",
            Kind.AMBIGUOUS,
            ONE,
            End.PROPOSE,
            listOf("gouache"),
            lacks = listOf("Garden/")
        ),
        AgentWideCase(
            "Write me a note with what each client still owes me",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("950", "380", "700")
        ),
        AgentWideCase(
            "Ya compré el ajo, márcalo en las semillas",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Ajo morado")
        ),
        AgentWideCase(
            "Tag every note in the Care folder with #papa",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("Care plan Ramón", "Medication", "Appointments", "Carer hours October"),
            lacks = listOf("People/Ramón Alvarado", "People/Lucía Benítez")
        ),
        AgentWideCase(
            "Mark order #1044 as shipped",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("1044", "shipped")
        ),
        AgentWideCase(
            "Add level: A2 to the CIPLE note",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("level", "A2")
        ),
        AgentWideCase(
            "Add a task to book a taxi for dad's neurology appointment, due 2026-11-18",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("taxi", "2026-11-18")
        ),
        AgentWideCase(
            "Create a note 'October carer invoice' with the carer's hours per week " +
                "and the total I have to pay her",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "propose"),
            End.PROPOSE,
            listOf("October carer invoice"),
            listOf("87 h", "870")
        ),
        AgentWideCase(
            "Haz una lista de la compra con los ingredientes de las recetas del menú " +
                "de esta semana",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("vinagre", "chorizo", "huevos", "leche de coco"),
            lacks = listOf("tahini")
        ),
        AgentWideCase(
            "Link the Christmas tournament from my Home note",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Home", "Torneo de Navidad")
        ),
        AgentWideCase(
            "Apunta en la nota de Marco que la próxima clase es el 17 de noviembre",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Marco Silva", "17")
        ),
        AgentWideCase(
            "Add season: 2026-27 to the notes in the Football folder that don't have it yet",
            Kind.SEVERAL_NOTES,
            GROUP,
            End.PROPOSE,
            listOf("Torneo de Navidad", "Kit order", "Club code of conduct"),
            lacks = listOf("Football/Roster", "Football/Match log", "Football/Training plan")
        ),
        AgentWideCase(
            "Move Studio Norte to an Archive folder, that project is dead",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Studio Norte", "Archive")
        ),
        AgentWideCase(
            "done with the gestor call, tick it off in my journal",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("gestor")
        ),
        AgentWideCase(
            "Marco raised his rate to 30 € a lesson, update his note",
            Kind.SEVERAL_NOTES,
            ONE,
            End.PROPOSE,
            listOf("Marco Silva", "30")
        ),
        AgentWideCase(
            "Crea una nota «Resumen de la temporada» con los resultados de la liga",
            Kind.LONG_NOTE,
            ONE,
            End.PROPOSE,
            listOf("Rincón", "Teatinos", "Puerto de la Torre", "Los Olivos", "Churriana")
        )
    )
}
