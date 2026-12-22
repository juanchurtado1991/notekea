package app.notekea.search.presentation.switcher

import app.notekea.core.notes.domain.RelativePath

/** Sample values shared by the quick switcher's previews and screen tests: notes of the smoke vault. */
internal object QuickSwitcherPreviewData {
    val noteRows = listOf(
        QuickSwitcherRow(
            RelativePath("Recipes/Arepas.md"),
            "Arepas",
            listOf(0..2),
            folder = "Recipes"
        ),
        QuickSwitcherRow(
            RelativePath("Recipes/Café con leche.md"),
            "Café con leche",
            detailRanges = listOf(20..22),
            folder = "Recipes",
            detail = "Morning coffee with arepas"
        ),
        QuickSwitcherRow(
            RelativePath("Prepare dough.md"),
            "Prepare dough",
            listOf(3..5)
        )
    )

    val contentRows = listOf(
        QuickSwitcherRow(
            RelativePath("Recipes/Arepas.md"),
            "Arepas",
            detailRanges = listOf(21..24),
            folder = "Recipes",
            detail = "2 cups of pre-cooked corn flour"
        ),
        QuickSwitcherRow(
            RelativePath("Recipes/Pasta e fagioli.md"),
            "Pasta e fagioli",
            detailRanges = listOf(10..13),
            folder = "Recipes",
            detail = "Beans and corn, slowly cooked with rosemary until the soup is thick enough to hold a spoon."
        )
    )

    fun notes(): QuickSwitcherState = QuickSwitcherState(
        true,
        query = "are",
        rows = noteRows
    )

    fun content(): QuickSwitcherState = QuickSwitcherState(
        true,
        QuickSwitcherMode.CONTENT,
        "corn",
        contentRows,
        selectedIndex = 1
    )
}
