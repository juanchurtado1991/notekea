package app.notekea.feature.tree.presentation.tags

sealed interface TagPickerEffect {
    data class TagChosen(val name: String) : TagPickerEffect

    data object Dismissed : TagPickerEffect
}
