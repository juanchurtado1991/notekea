package app.notekea.core.notes.domain.links

/** Decides how a link's target is resolved and rewritten. */
enum class LinkKind {
    /** `[text](<Recipes/Café con leche.md>)`: the target as is, spaces included. */
    MARKDOWN_ANGLE,

    /** `[text](Recipes/Caf%C3%A9.md)`: the target URL-encoded. */
    MARKDOWN_ENCODED,

    /** `[[Note]]`, `[[folder/Note|alias]]`, `![[Note#Heading]]`. */
    WIKI
}
