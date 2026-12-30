package app.notekea.feature.graph.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.graph.domain.GraphEdge

internal object GraphPreviewData {
    private const val RADIUS = 11f
    private val AREPAS = RelativePath("Recipes/Arepas.md")
    private val MENU = RelativePath("Recipes/Weekly menu.md")
    private val TASKS = RelativePath("Guides/Tasks.md")
    private val GARDEN = RelativePath("Projects/Garden plan.md")
    private val SOUP = RelativePath("Recipes/Tomato soup.md")

    val state = GraphState(
        false,
        GraphScope.THIS_NOTE,
        center = AREPAS,
        selected = MENU,
        folders = listOf("Guides", "Projects", "Recipes"),
        dots = listOf(
            GraphDot(AREPAS, "Arepas", "Recipes", 0f, 0f, 18f, 0),
            GraphDot(
                MENU,
                "Weekly menu",
                "Recipes",
                140f,
                -90f,
                RADIUS,
                1
            ),
            GraphDot(
                TASKS,
                "Tasks",
                "Guides",
                -130f,
                -80f,
                RADIUS,
                1
            ),
            GraphDot(
                GARDEN,
                "Garden plan",
                "Projects",
                40f,
                210f,
                RADIUS,
                2
            )
        ),
        lines = listOf(
            GraphEdge(AREPAS, MENU, false),
            GraphEdge(AREPAS, TASKS, false),
            GraphEdge(AREPAS, GARDEN, true)
        ),
        preview = GraphPreview(
            MENU,
            "Weekly menu",
            "Recipes",
            "Monday arepas, Tuesday tomato soup, Wednesday leftovers.",
            listOf(AREPAS),
            listOf(GARDEN, SOUP)
        )
    )
}
