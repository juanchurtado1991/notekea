package app.notekea.suggestions.presentation.view

import app.notekea.resources.Res
import app.notekea.resources.tip_ask_your_notes_body
import app.notekea.resources.tip_ask_your_notes_prompt
import app.notekea.resources.tip_ask_your_notes_title
import app.notekea.resources.tip_bookmarks_body
import app.notekea.resources.tip_bookmarks_title
import app.notekea.resources.tip_card_by_hand_body
import app.notekea.resources.tip_card_by_hand_title
import app.notekea.resources.tip_charts_body
import app.notekea.resources.tip_charts_title
import app.notekea.resources.tip_color_themes_body
import app.notekea.resources.tip_color_themes_title
import app.notekea.resources.tip_find_a_note_body
import app.notekea.resources.tip_find_a_note_title
import app.notekea.resources.tip_first_task_body
import app.notekea.resources.tip_first_task_title
import app.notekea.resources.tip_keep_a_page_body
import app.notekea.resources.tip_keep_a_page_title
import app.notekea.resources.tip_link_notes_body
import app.notekea.resources.tip_link_notes_title
import app.notekea.resources.tip_note_with_chat_body
import app.notekea.resources.tip_note_with_chat_prompt
import app.notekea.resources.tip_note_with_chat_title
import app.notekea.resources.tip_properties_body
import app.notekea.resources.tip_properties_title
import app.notekea.resources.tip_remember_body
import app.notekea.resources.tip_remember_prompt
import app.notekea.resources.tip_remember_title
import app.notekea.resources.tip_search_the_web_body
import app.notekea.resources.tip_search_the_web_prompt
import app.notekea.resources.tip_search_the_web_title
import app.notekea.resources.tip_study_cards_body
import app.notekea.resources.tip_study_cards_title
import app.notekea.resources.tip_sync_with_git_body
import app.notekea.resources.tip_sync_with_git_title
import app.notekea.resources.tip_tags_body
import app.notekea.resources.tip_tags_title
import app.notekea.resources.tip_templates_body
import app.notekea.resources.tip_templates_title
import app.notekea.resources.tip_works_in_obsidian_body
import app.notekea.resources.tip_works_in_obsidian_title
import app.notekea.suggestions.domain.Tip
import org.jetbrains.compose.resources.StringResource

/** A tip's title, as its card says it. */
fun titleOf(tip: Tip): StringResource = when (tip) {
    Tip.NOTE_WITH_CHAT -> Res.string.tip_note_with_chat_title
    Tip.LINK_NOTES -> Res.string.tip_link_notes_title
    Tip.FIND_A_NOTE -> Res.string.tip_find_a_note_title
    Tip.FIRST_TASK -> Res.string.tip_first_task_title
    Tip.TEMPLATES -> Res.string.tip_templates_title
    Tip.BOOKMARKS -> Res.string.tip_bookmarks_title
    Tip.TAGS -> Res.string.tip_tags_title
    Tip.PROPERTIES -> Res.string.tip_properties_title
    Tip.ASK_YOUR_NOTES -> Res.string.tip_ask_your_notes_title
    Tip.REMEMBER -> Res.string.tip_remember_title
    Tip.SEARCH_THE_WEB -> Res.string.tip_search_the_web_title
    Tip.KEEP_A_PAGE -> Res.string.tip_keep_a_page_title
    Tip.STUDY_CARDS -> Res.string.tip_study_cards_title
    Tip.CARD_BY_HAND -> Res.string.tip_card_by_hand_title
    Tip.CHARTS -> Res.string.tip_charts_title
    Tip.COLOR_THEMES -> Res.string.tip_color_themes_title
    Tip.SYNC_WITH_GIT -> Res.string.tip_sync_with_git_title
    Tip.WORKS_IN_OBSIDIAN -> Res.string.tip_works_in_obsidian_title
}

/** What a tip teaches, in a sentence or two. */
fun bodyOf(tip: Tip): StringResource = when (tip) {
    Tip.NOTE_WITH_CHAT -> Res.string.tip_note_with_chat_body
    Tip.LINK_NOTES -> Res.string.tip_link_notes_body
    Tip.FIND_A_NOTE -> Res.string.tip_find_a_note_body
    Tip.FIRST_TASK -> Res.string.tip_first_task_body
    Tip.TEMPLATES -> Res.string.tip_templates_body
    Tip.BOOKMARKS -> Res.string.tip_bookmarks_body
    Tip.TAGS -> Res.string.tip_tags_body
    Tip.PROPERTIES -> Res.string.tip_properties_body
    Tip.ASK_YOUR_NOTES -> Res.string.tip_ask_your_notes_body
    Tip.REMEMBER -> Res.string.tip_remember_body
    Tip.SEARCH_THE_WEB -> Res.string.tip_search_the_web_body
    Tip.KEEP_A_PAGE -> Res.string.tip_keep_a_page_body
    Tip.STUDY_CARDS -> Res.string.tip_study_cards_body
    Tip.CARD_BY_HAND -> Res.string.tip_card_by_hand_body
    Tip.CHARTS -> Res.string.tip_charts_body
    Tip.COLOR_THEMES -> Res.string.tip_color_themes_body
    Tip.SYNC_WITH_GIT -> Res.string.tip_sync_with_git_body
    Tip.WORKS_IN_OBSIDIAN -> Res.string.tip_works_in_obsidian_body
}

/** The request a tip writes in the chat for its Try it; null for a tip whose Try it opens something else. */
fun promptOf(tip: Tip): StringResource? = when (tip) {
    Tip.NOTE_WITH_CHAT -> Res.string.tip_note_with_chat_prompt
    Tip.ASK_YOUR_NOTES -> Res.string.tip_ask_your_notes_prompt
    Tip.REMEMBER -> Res.string.tip_remember_prompt
    Tip.SEARCH_THE_WEB -> Res.string.tip_search_the_web_prompt
    else -> null
}
