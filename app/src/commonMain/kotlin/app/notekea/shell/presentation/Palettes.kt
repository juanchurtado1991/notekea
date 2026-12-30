package app.notekea.shell.presentation

import app.notekea.feature.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherViewModel
import app.notekea.feature.templates.presentation.TemplatePickerIntent
import app.notekea.feature.templates.presentation.TemplatePickerViewModel
import app.notekea.feature.tree.presentation.tags.TagPickerIntent
import app.notekea.feature.tree.presentation.tags.TagPickerViewModel

/** The window's palettes. Opening one closes the others: one left under it would keep the keyboard. */
internal class Palettes(
    val switcher: QuickSwitcherViewModel,
    val tags: TagPickerViewModel,
    val templates: TemplatePickerViewModel
) {
    fun onSwitcher(intent: QuickSwitcherIntent) {
        if (intent is QuickSwitcherIntent.OnOpen) {
            closeTags()
            closeTemplates()
        }

        switcher.onIntent(intent)
    }

    fun onTags(intent: TagPickerIntent) {
        if (intent is TagPickerIntent.OnOpen) {
            closeSwitcher()
            closeTemplates()
        }

        tags.onIntent(intent)
    }

    fun onTemplates(intent: TemplatePickerIntent) {
        if (intent is TemplatePickerIntent.OnOpen) {
            closeSwitcher()
            closeTags()
        }

        templates.onIntent(intent)
    }

    private fun closeSwitcher() {
        if (switcher.state.value.isOpen) switcher.onIntent(QuickSwitcherIntent.OnClose)
    }

    private fun closeTags() {
        if (tags.state.value.isOpen) tags.onIntent(TagPickerIntent.OnClose)
    }

    private fun closeTemplates() {
        if (templates.state.value.isOpen) templates.onIntent(TemplatePickerIntent.OnClose)
    }
}
