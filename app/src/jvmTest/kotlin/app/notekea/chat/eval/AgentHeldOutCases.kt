package app.notekea.chat.eval

/**
 * Held-out tasks over the committed Sample Vault, never tuned against: they measure whether the
 * agent generalizes beyond [AgentEvalCases], whose builders check them the same way.
 */
internal object AgentHeldOutCases {
    private val SERVE_FOUR = setOf("Black beans", "Tomato soup")
    private val WITH_ATTENDEES = setOf("2026-10-21 Kickoff", "2026-10-23 Design review")
    private val RATED_FOUR = setOf("Atomic Habits", "Sapiens")

    val all: List<AgentEvalCase> = listOf(
        // Tags: the notes a property, a link, a task or the text picks out
        AgentEvalCases.tags(
            "tag the recipes that serve four people with family",
            "family",
            SERVE_FOUR
        ),
        AgentEvalCases.tags(
            "Could you tag every meeting that lists its attendees with group?",
            "group",
            WITH_ATTENDEES
        ),
        AgentEvalCases.tags(
            "tag the notes in my Projects folder that have a status property with tracked",
            "tracked",
            setOf("Garden plan", "Kitchen renovation", "Notekea launch")
        ),
        AgentEvalCases.tags(
            "tag every note that links to Budget 2026 with finance",
            "finance",
            setOf("Kitchen renovation", "2026-10-24 Budget")
        ),
        AgentEvalCases.tags(
            "The books still unchecked in my Reading list: tag them backlog.",
            "backlog",
            setOf("Deep Work", "Dune", "Sapiens")
        ),
        AgentEvalCases.tags(
            "tag the daily journal notes that mention the garden with garden-days",
            "garden-days",
            setOf("2026-10-20", "2026-10-25")
        ),
        AgentEvalCases.tags(
            "tag the recipes the weekly menu uses with on-menu",
            "on-menu",
            setOf("Arepas", "Tomato soup", "Black beans", "Pancakes")
        ),
        AgentEvalCases.tags(
            "etiqueta con dos-personas la receta que rinde dos raciones",
            "dos-personas",
            setOf("Pancakes")
        ),
        AgentEvalCases.tags(
            "¿Puedes etiquetar con viaje todas las notas que escriben la palabra Lisbon?",
            "viaje",
            setOf("Trip to Lisbon", "Café con leche")
        ),
        AgentEvalCases.tags(
            "etiqueta con pendiente los proyectos que todavía tienen tareas abiertas",
            "pendiente",
            setOf("Notekea launch", "Trip to Lisbon")
        ),
        // Properties: one note or a set, found before it is changed
        AgentEvalCases.property(
            "the garden project is active now; update its status",
            "status",
            "Garden plan"
        ),
        AgentEvalCases.property(
            "in my Projects folder, set priority 2 on every note with a status but no priority",
            "priority",
            names = setOf("Garden plan", "Kitchen renovation")
        ),
        AgentEvalCases.property(
            "add a servings property of 1 to the drink recipe",
            "servings",
            "Café con leche"
        ),
        AgentEvalCases.property(
            "One book is checked off in my Reading list but still marked as not " +
                "finished. Set finished to true on it.",
            "finished",
            "Atomic Habits"
        ),
        AgentEvalCases.property(
            "my 1-1 with Ana has no date: set date 2026-10-28 on it",
            "date",
            "1-1 Ana"
        ),
        AgentEvalCases.property(
            "set read to 18 on the reading challenge",
            "read",
            "Reading challenge"
        ),
        AgentEvalCases.property(
            "put a vendor property, Stone & Co, on the project the vendor call is about",
            "vendor",
            "Kitchen renovation"
        ),
        AgentEvalCases.property(
            "baja a 3 el rating de todos los libros que tienen 4",
            "rating",
            names = RATED_FOUR
        ),
        AgentEvalCases.property(
            "añade al plan del jardín una propiedad budget con lo que el presupuesto " +
                "2026 planea para el jardín",
            "budget",
            "Garden plan"
        ),
        AgentEvalCases.property(
            "pon status done en el proyecto que vence el 15 de noviembre",
            "status",
            "Notekea launch"
        ),
        // Writes: a new note drawn from what the vault holds
        AgentEvalCases.writes(
            "write a note Garden budget with what the garden was planned to cost " +
                "and what has been spent on it",
            "Garden budget"
        ),
        AgentEvalCases.writes(
            "write a note Kickoff follow-up with the decisions and tasks of the kickoff",
            "Kickoff follow-up"
        ),
        AgentEvalCases.writes(
            "Make a note Lisbon plan: the places the trip will visit and what is " +
                "left to book.",
            "Lisbon plan"
        ),
        AgentEvalCases.writes(
            "create a note Spending so far with each item spent in Budget 2026 and " +
                "the total",
            "Spending so far"
        ),
        AgentEvalCases.writes(
            "write a note Authors listing every book with its author",
            "Authors"
        ),
        AgentEvalCases.writes(
            "could you write a note Meeting attendees with who was at each meeting " +
                "that lists attendees?",
            "Meeting attendees"
        ),
        AgentEvalCases.writes(
            "escribe una nota Lista de compras con los ingredientes de las arepas",
            "Lista de compras"
        ),
        AgentEvalCases.writes(
            "crea una nota Ideas resumidas con una línea por cada nota de la carpeta " +
                "Ideas",
            "Ideas resumidas"
        ),
        AgentEvalCases.writes(
            "escribe una nota Diario de octubre que resuma lo que pasó cada día del " +
                "diario",
            "Diario de octubre"
        ),
        AgentEvalCases.writes(
            "haz una nota Recetas para cuatro con las recetas que rinden cuatro " +
                "raciones y cómo se preparan",
            "Recetas para cuatro"
        ),
        // Tasks: added to a note named only by what it holds
        AgentEvalCases.task(
            "add a task 'buy basil seeds' to the project planned for spring",
            "Garden plan"
        ),
        AgentEvalCases.task(
            "add 'call Stone & Co' as a task to the project that waits for the vendor",
            "Kitchen renovation"
        ),
        AgentEvalCases.task(
            "add a task 'send the sketches' to the meeting about the sidebar",
            "2026-10-23 Design review"
        ),
        AgentEvalCases.task(
            "add a task 'buy corn flour' to the recipe that serves six",
            "Arepas"
        ),
        AgentEvalCases.task(
            "My reading challenge says where its progress lives. Add a task " +
                "'pick two new books' to that note.",
            "Reading list"
        ),
        AgentEvalCases.task(
            "añade la tarea 'llamar a Ana' a la reunión del presupuesto",
            "2026-10-24 Budget"
        ),
        AgentEvalCases.task(
            "agrega una tarea 'comprar leche' a la receta de bebida",
            "Café con leche"
        ),
        AgentEvalCases.task(
            "añade una tarea 'grabar la voz' al proyecto con prioridad 1",
            "Notekea launch"
        ),
        // Links: from the note the task names to one it describes
        AgentEvalCases.links(
            "in the garden plan, add a link to the recipe that uses tomatoes from " +
                "the beds",
            "Garden plan"
        ),
        AgentEvalCases.links(
            "add to the 1-1 with Ana a link to the book about focused work",
            "1-1 Ana"
        ),
        AgentEvalCases.links(
            "link Retro October to the book about habits",
            "Retro October"
        ),
        AgentEvalCases.links(
            "add to the Lisbon trip a link to the recipe that mentions Lisbon",
            "Trip to Lisbon"
        ),
        AgentEvalCases.links(
            "en la nota de la llamada con el proveedor, añade un enlace al proyecto " +
                "de la cocina",
            "Vendor call"
        ),
        AgentEvalCases.links(
            "en la nota Local AI, enlaza la otra idea de la carpeta Ideas",
            "Local AI"
        ),
        // Moves: the notes a look-up picks out, into a new folder
        AgentEvalCases.moves(
            "move the books I rated 4 into a folder Books/Later",
            names = RATED_FOUR
        ),
        AgentEvalCases.moves(
            "move every meeting that lists its attendees into Meetings/Team",
            names = WITH_ATTENDEES
        ),
        AgentEvalCases.moves(
            "move the breakfast recipe into a new folder Recipes/Breakfast",
            "Pancakes"
        ),
        AgentEvalCases.moves(
            "Archive my ideas: move the notes tagged idea into Archive/Ideas.",
            names = setOf("Local AI", "Related notes")
        ),
        AgentEvalCases.moves(
            "mueve el proyecto del viaje a una carpeta nueva Viajes",
            "Trip to Lisbon"
        ),
        AgentEvalCases.moves(
            "mueve los proyectos con la etiqueta money a la carpeta Finanzas",
            "Budget 2026"
        ),
        // Says: answers read from properties, tables and text, some worked out
        AgentEvalCases.says(
            // worked out: spent 0 + 120 + 450 + 190 = 760
            "How much has been spent so far across all of Budget 2026?",
            listOf("760")
        ),
        AgentEvalCases.says(
            // worked out: books planned 250 - spent 190 = 60
            "how much of the books budget is still unspent?",
            listOf("60")
        ),
        AgentEvalCases.says(
            "who wrote the book about desert politics?",
            listOf("Herbert")
        ),
        AgentEvalCases.says(
            "what goes in bed 2 of the garden plan?",
            listOf("peppers", "basil")
        ),
        AgentEvalCases.says("Who set up the release builds?", listOf("Luis")),
        AgentEvalCases.says(
            "which week number is the weekly menu for?",
            listOf("44")
        ),
        AgentEvalCases.says(
            "what counters did the vendor call settle on, and with which vendor?",
            listOf("quartz", "Stone")
        ),
        AgentEvalCases.says(
            "which places does the Lisbon trip plan to visit besides Belém?",
            listOf("Alfama", "Sintra")
        ),
        AgentEvalCases.says(
            // worked out: one open "Review the day" in each of the 6 daily notes
            "How many open tasks do my daily journal notes have in total?",
            listOf("6")
        ),
        AgentEvalCases.says(
            "which book by Yuval Noah Harari is in my notes, and who wrote Dune?",
            listOf("Sapiens", "Herbert")
        ),
        AgentEvalCases.says(
            // worked out: goal 24 - read 17 = 7
            "how many more books do I need to read to reach my reading challenge goal?",
            listOf("7")
        ),
        AgentEvalCases.says(
            // worked out: 4 + 5 + 5 + 4 + 5 = 23
            "What is the total of the ratings of my five books?",
            listOf("23")
        ),
        AgentEvalCases.says(
            "which kinds of tomatoes does the garden plan grow?",
            listOf("San Marzano", "cherry")
        ),
        AgentEvalCases.says(
            // worked out: servings 6 (Arepas) + 4 (Black beans) + 2 (Pancakes)
            // + 4 (Tomato soup) = 16
            "¿cuántas raciones suman todas las recetas que indican sus raciones?",
            listOf("16")
        ),
        AgentEvalCases.says(
            "¿Quién escribió el libro sobre hábitos?",
            listOf("James Clear")
        ),
        AgentEvalCases.says(
            "¿cuánto llevo gastado en viajes según el presupuesto 2026?",
            listOf("450")
        ),
        AgentEvalCases.says(
            // worked out: garden planned 300 - spent 120 = 180
            "¿cuánto le queda por gastar al jardín en el presupuesto 2026?",
            listOf("180")
        ),
        AgentEvalCases.says(
            "¿qué valor tiene la propiedad count en la guía de propiedades?",
            listOf("42")
        ),
        AgentEvalCases.says(
            "¿Qué toca de almuerzo el lunes según el menú semanal?",
            listOf("Arepas")
        ),
        AgentEvalCases.says(
            "¿qué libros están marcados como hechos en la lista de lectura?",
            listOf("Pragmatic", "Atomic Habits")
        )
    )
}
