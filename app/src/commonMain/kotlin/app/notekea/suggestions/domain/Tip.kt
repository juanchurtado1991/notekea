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
        TipLevel.START,
        setOf("Chat: OnActionConfirm"),
        TipTry.CHAT
    ),
    LINK_NOTES(TipLevel.START, setOf("Editor: OnNoteLinkRequest"), null),
    FIND_A_NOTE(
        TipLevel.START,
        setOf("QuickSwitcher: OnConfirm", "QuickSwitcher: OnRowClick"),
        TipTry.QUICK_SWITCHER
    ),
    FIRST_TASK(
        TipLevel.START,
        setOf(
            "Editor: OnTaskToggle",
            "Editor: OnTaskToggleShortcut",
            "Tasks: OnTaskToggle"
        ),
        TipTry.TASKS
    ),
    TEMPLATES(
        TipLevel.ORGANIZE,
        setOf(
            "TemplatePicker: OnConfirm",
            "TemplatePicker: OnRowClick",
            "VaultTree: OnNoteFromTemplate"
        ),
        TipTry.TEMPLATES
    ),
    BOOKMARKS(
        TipLevel.ORGANIZE,
        setOf("VaultTree: OnToggle", "Editor: OnBookmarkToggle"),
        null
    ),
    TAGS(
        TipLevel.ORGANIZE,
        setOf("TagPicker: OnConfirm", "TagPicker: OnRowClick", "Editor: OnTagRequest"),
        TipTry.TAGS
    ),
    PROPERTIES(
        TipLevel.ORGANIZE,
        setOf("Editor: OnAdd", "Editor: OnValueChange"),
        null
    ),
    ASK_YOUR_NOTES(
        TipLevel.CHAT,
        setOf("Chat: OnSend", "Chat: OnFollowUp"),
        TipTry.CHAT
    ),
    REMEMBER(TipLevel.CHAT, setOf("Chat: OnRemember"), TipTry.CHAT),
    SEARCH_THE_WEB(
        TipLevel.WEB,
        setOf("Chat: OnSourcesRead", "Chat: OnSiteSearch", "Chat: OnSourceToggle"),
        TipTry.CHAT
    ),
    KEEP_A_PAGE(
        TipLevel.WEB,
        setOf(
            "Clip: OnClip",
            "Clip: OnClipPage",
            "Clip: OnClipSection",
            "Clip: OnClipAll",
            "Clip: OnClipDeep",
            "Chat: OnSiteClip"
        ),
        TipTry.WEB_CLIP
    ),
    STUDY_CARDS(
        TipLevel.STUDY,
        setOf("Study: OnAnswer", "Study: OnReveal"),
        TipTry.STUDY
    ),
    CARD_BY_HAND(TipLevel.STUDY, setOf("Editor: OnCardAdd"), null),
    CHARTS(
        TipLevel.MORE,
        setOf("Charts: OnCreate", "Editor: OnChartInsert"),
        TipTry.CHARTS
    ),
    COLOR_THEMES(
        TipLevel.MORE,
        setOf("Appearance: OnThemeChoose"),
        null
    ),
    SYNC_WITH_GIT(
        TipLevel.MORE,
        setOf("SyncSettings: OnConnect"),
        TipTry.SYNC
    ),
    WORKS_IN_OBSIDIAN(TipLevel.MORE, emptySet(), null);

    companion object {
        private val BY_STEP: Map<String, List<Tip>> = entries
            .flatMap { tip ->
                tip.learntBy.map {
                    it to tip
                }
            }.groupBy(
                { it.first },
                { it.second }
            )

        /** The tips a [step] of the trail teaches. */
        fun learntBy(step: String): List<Tip> = BY_STEP[step].orEmpty()
    }
}
