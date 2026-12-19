package app.notekea.chat.presentation.view

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.resources.Res
import app.notekea.resources.chat_action_add_tag
import app.notekea.resources.chat_action_add_task
import app.notekea.resources.chat_action_append_text
import app.notekea.resources.chat_action_bookmark
import app.notekea.resources.chat_action_change_chart
import app.notekea.resources.chat_action_change_line
import app.notekea.resources.chat_action_clip_url
import app.notekea.resources.chat_action_close_tabs
import app.notekea.resources.chat_action_complete_task
import app.notekea.resources.chat_action_create_chart
import app.notekea.resources.chat_action_create_folder
import app.notekea.resources.chat_action_create_note
import app.notekea.resources.chat_action_forget
import app.notekea.resources.chat_action_link_notes
import app.notekea.resources.chat_action_make_cards
import app.notekea.resources.chat_action_move
import app.notekea.resources.chat_action_notes_from_text
import app.notekea.resources.chat_action_open
import app.notekea.resources.chat_action_panel
import app.notekea.resources.chat_action_remember
import app.notekea.resources.chat_action_remove_line
import app.notekea.resources.chat_action_rename
import app.notekea.resources.chat_action_rewrite_note
import app.notekea.resources.chat_action_search
import app.notekea.resources.chat_action_set_property
import app.notekea.resources.chat_action_source
import app.notekea.resources.chat_action_split
import app.notekea.resources.chat_action_theme
import app.notekea.resources.chat_action_trash
import app.notekea.resources.chat_action_write_from_notes
import org.jetbrains.compose.resources.StringResource

/** What a change card's line says [step] does: by its kind, a chart there already drawn again being changed. */
internal fun verbOf(step: ActionStep): StringResource {
    val isRedrawn = step.kind == ActionKind.CREATE_CHART && step.notes.isNotEmpty()
    return if (isRedrawn) Res.string.chat_action_change_chart else verbOf(kind = step.kind)
}

// By the change's kind ("Create a note", "Rewrite the note").
private fun verbOf(kind: ActionKind): StringResource = when (kind) {
    ActionKind.CREATE_NOTE -> Res.string.chat_action_create_note
    ActionKind.CREATE_CHART -> Res.string.chat_action_create_chart
    ActionKind.WRITE_FROM_NOTES -> Res.string.chat_action_write_from_notes
    ActionKind.NOTES_FROM_TEXT -> Res.string.chat_action_notes_from_text
    ActionKind.CLIP_URL -> Res.string.chat_action_clip_url
    ActionKind.MAKE_CARDS -> Res.string.chat_action_make_cards
    ActionKind.APPEND_TEXT -> Res.string.chat_action_append_text
    ActionKind.SET_PROPERTY -> Res.string.chat_action_set_property
    ActionKind.ADD_TAG -> Res.string.chat_action_add_tag
    ActionKind.ADD_TASK -> Res.string.chat_action_add_task
    ActionKind.COMPLETE_TASK -> Res.string.chat_action_complete_task
    ActionKind.CHANGE_LINE -> Res.string.chat_action_change_line
    ActionKind.REMOVE_LINE -> Res.string.chat_action_remove_line
    ActionKind.REWRITE_NOTE -> Res.string.chat_action_rewrite_note
    ActionKind.LINK_NOTES -> Res.string.chat_action_link_notes
    ActionKind.BOOKMARK -> Res.string.chat_action_bookmark
    ActionKind.CREATE_FOLDER -> Res.string.chat_action_create_folder
    ActionKind.RENAME -> Res.string.chat_action_rename
    ActionKind.MOVE -> Res.string.chat_action_move
    ActionKind.TRASH -> Res.string.chat_action_trash
    ActionKind.REMEMBER -> Res.string.chat_action_remember
    ActionKind.FORGET -> Res.string.chat_action_forget
    ActionKind.OPEN_NOTE, ActionKind.OPEN_TODAY -> Res.string.chat_action_open
    ActionKind.SEARCH -> Res.string.chat_action_search
    ActionKind.SPLIT_PANE -> Res.string.chat_action_split
    ActionKind.CLOSE_OTHER_TABS -> Res.string.chat_action_close_tabs
    ActionKind.TOGGLE_SOURCE -> Res.string.chat_action_source
    ActionKind.SET_THEME -> Res.string.chat_action_theme
    else -> Res.string.chat_action_panel
}
