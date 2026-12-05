package app.notekea.suggestions.domain

/**
 * What Notekea can do, taught a tip at a time from the basics up (`docs/suggestions.md`, "Tips"). A tip is learnt,
 * and never shown, once the person does what it teaches: one of the steps of [learntBy], as the app's trail names
 * them (`IntentTrail`). [tryIt] is what its Try it opens; none when nothing can be opened for it.
 */
enum class Tip(
    val level: TipLevel,
    val learntBy: Set<String>,
    val tryIt: TipTry?
) {
    NOTE_WITH_CHAT(
        level = TipLevel.START,
        learntBy = setOf("Chat: OnActionConfirm"),
        tryIt = TipTry.CHAT
    ),
    LINK_NOTES(
        level = TipLevel.START,
        learntBy = setOf("Editor: OnNoteLinkRequest"),
        tryIt = TipTry.NOTE_LINK
    ),
    FIND_A_NOTE(
        level = TipLevel.START,
        learntBy = setOf("QuickSwitcher: OnConfirm", "QuickSwitcher: OnRowClick"),
        tryIt = TipTry.QUICK_SWITCHER
    ),
    FIRST_TASK(
        level = TipLevel.START,
        learntBy = setOf(
            "Editor: OnTaskToggle",
            "Editor: OnTaskToggleShortcut",
            "Tasks: OnTaskToggle"
        ),
        tryIt = TipTry.TASKS
    ),
    TEMPLATES(
        level = TipLevel.ORGANIZE,
        learntBy = setOf(
            "TemplatePicker: OnConfirm",
            "TemplatePicker: OnRowClick",
            "VaultTree: OnNoteFromTemplate"
        ),
        tryIt = TipTry.TEMPLATES
    ),
    BOOKMARKS(
        level = TipLevel.ORGANIZE,
        learntBy = setOf("VaultTree: OnToggle", "Editor: OnBookmarkToggle"),
        tryIt = TipTry.BOOKMARK
    ),
    TAGS(
        level = TipLevel.ORGANIZE,
        learntBy = setOf("TagPicker: OnConfirm", "TagPicker: OnRowClick", "Editor: OnTagRequest"),
        tryIt = TipTry.TAGS
    ),
    PROPERTIES(
        level = TipLevel.ORGANIZE,
        learntBy = setOf("Editor: OnAdd", "Editor: OnValueChange"),
        tryIt = null
    ),
    ASK_YOUR_NOTES(
        level = TipLevel.CHAT,
        learntBy = setOf("Chat: OnSend", "Chat: OnFollowUp"),
        tryIt = TipTry.CHAT
    ),
    REMEMBER(level = TipLevel.CHAT, learntBy = setOf("Chat: OnRemember"), tryIt = TipTry.CHAT),
    SEARCH_THE_WEB(
        level = TipLevel.WEB,
        learntBy = setOf("Chat: OnSourcesRead", "Chat: OnSiteSearch", "Chat: OnSourceToggle"),
        tryIt = TipTry.CHAT
    ),
    KEEP_A_PAGE(
        level = TipLevel.WEB,
        learntBy = setOf(
            "Clip: OnClip",
            "Clip: OnClipPage",
            "Clip: OnClipSection",
            "Clip: OnClipAll",
            "Clip: OnClipDeep",
            "Chat: OnSiteClip"
        ),
        tryIt = TipTry.WEB_CLIP
    ),
    STUDY_CARDS(
        level = TipLevel.STUDY,
        learntBy = setOf("Study: OnAnswer", "Study: OnReveal"),
        tryIt = TipTry.STUDY
    ),
    CARD_BY_HAND(
        level = TipLevel.STUDY,
        learntBy = setOf("Editor: OnCardAdd"),
        tryIt = TipTry.CARD
    ),
    CHARTS(
        level = TipLevel.MORE,
        learntBy = setOf("Charts: OnCreate", "Editor: OnChartInsert"),
        tryIt = TipTry.CHARTS
    ),
    COLOR_THEMES(
        level = TipLevel.MORE,
        learntBy = setOf("Appearance: OnThemeChoose"),
        tryIt = null
    ),
    SYNC_WITH_GIT(
        level = TipLevel.MORE,
        learntBy = setOf("SyncSettings: OnConnect"),
        tryIt = TipTry.SYNC
    ),
    WORKS_IN_OBSIDIAN(level = TipLevel.MORE, learntBy = emptySet(), tryIt = null);

    companion object {
        /** The tips a [step] of the trail teaches. */
        fun learntBy(step: String): List<Tip> = entries.filter {
            step in it.learntBy
        }
    }
}
