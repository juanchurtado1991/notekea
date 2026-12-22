package app.notekea.shell.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * The editor's tabs: one pane, or two side by side ([MAX_PANES]), and the [activePane] the keyboard works in. A path is
 * open in one tab at most, so two editors never write the same note. Changes return a new workspace; a second pane left
 * without tabs closes.
 */
data class Workspace(
    val panes: List<EditorPane> = listOf(EditorPane()),
    val activePane: Int = 0
) {
    /** The file shown in the active pane, or null when it has no tab. */
    val activePath: RelativePath?
        get() = panes.getOrNull(activePane)?.activePath

    val isSplit: Boolean
        get() = panes.size == MAX_PANES

    /** Where [path] is open, as its pane and tab, or null. */
    fun find(path: RelativePath): Pair<Int, Int>? = panes.withIndex().firstNotNullOfOrNull { (pane, it) ->
        it
            .tabs
            .indexOf(element = path)
            .takeIf { tab -> tab >= 0 }
            ?.let { tab ->
                pane to tab
            }
    }

    /** The pane that shows [path] once opened: the one holding its tab, else the active one. */
    fun paneOpening(path: RelativePath): Int = find(path)?.first ?: activePane

    /**
     * Opens [path]: goes to its tab when open, else adds a tab after the active pane's active tab. A tab opened
     * [inBackground] does not leave the current one.
     */
    fun open(path: RelativePath, inBackground: Boolean = false): Workspace {
        find(path)?.let { (pane, tab) ->
            return if (inBackground) {
                this
            } else {
                select(pane, tab)
            }
        }

        val pane = panes[activePane]
        val index = pane.active + 1

        val tabs = pane.tabs.toMutableList().apply { add(index, path) }

        val isActiveKept = inBackground && pane.active != EditorPane.NONE
        val active = if (isActiveKept) pane.active else index

        return withPane(
            activePane,
            EditorPane(tabs, active)
        )
    }

    fun select(pane: Int, tab: Int): Workspace {
        val target = panes.getOrNull(pane) ?: return this
        if (tab !in target.tabs.indices) return this

        return withPane(
            index = pane,
            pane = target.copy(active = tab)
        ).copy(activePane = pane)
    }

    /** The active pane's tab [step] places away, wrapping around at both ends. */
    fun cycle(step: Int): Workspace {
        val pane = panes[activePane]
        if (pane.tabs.isEmpty()) return this

        return select(
            activePane,
            (pane.active + step).mod(pane.tabs.size)
        )
    }

    /** The active pane's [number]th tab; 9 is always the last one, as in browsers. */
    fun jump(number: Int): Workspace {
        val pane = panes[activePane]
        val tab = if (number >= LAST_TAB_NUMBER) pane.tabs.lastIndex else number - 1
        return select(activePane, tab)
    }

    /** Closes a tab; the one to its right becomes active (the one to its left at the end), as in browsers. */
    fun close(pane: Int, tab: Int): Workspace {
        val target = panes.getOrNull(pane) ?: return this
        if (tab !in target.tabs.indices) return this

        val tabs = target.tabs.filterIndexed { index, _ -> index != tab }

        val active = when {
            tabs.isEmpty() -> EditorPane.NONE
            tab < target.active -> target.active - 1
            tab == target.active -> tab.coerceAtMost(tabs.lastIndex)
            else -> target.active
        }

        return withPane(
            pane,
            EditorPane(tabs, active)
        ).withoutEmptyPanes()
    }

    fun closeOthers(pane: Int, tab: Int): Workspace {
        val path = panes
            .getOrNull(pane)
            ?.tabs
            ?.getOrNull(index = tab) ?: return this

        return withPane(
            index = pane,
            pane = EditorPane(listOf(path), 0)
        ).copy(activePane = pane)
    }

    /**
     * Opens [path] beside the active pane: goes to its tab when open; otherwise adds it after the other pane's active
     * tab, creating that pane if needed, and makes the other pane active.
     */
    fun openBeside(path: RelativePath): Workspace {
        find(path)?.let { (pane, tab) ->
            return select(pane, tab)
        }

        val other = if (isSplit) MAX_PANES - 1 - activePane else 1
        val split = if (isSplit) this else copy(panes + EditorPane())
        val target = split.panes[other]
        val index = target.active + 1

        val tabs = target.tabs.toMutableList().apply { add(index, path) }

        return split
            .withPane(
                index = other,
                pane = EditorPane(tabs, index)
            ).copy(activePane = other)
    }

    /** Shows [path] and [other] side by side, [other] moved to the other pane when one pane holds both. */
    fun compare(path: RelativePath, other: RelativePath): Workspace {
        val opened = open(path)
        val pane = opened.activePane
        val isTogether = opened.find(other)?.first == pane
        return if (isTogether) opened.move(other, MAX_PANES - 1 - pane, 0) else opened.openBeside(other)
    }

    /**
     * Split right: the active tab moves to a new pane on the right, which becomes active. With two panes, or no tab,
     * nothing changes.
     */
    fun splitRight(): Workspace {
        val path = activePath ?: return this
        if (isSplit) return this
        return move(path, 1, 0)
    }

    /** Moves the tab of [path] to [toPane] at [toIndex], which may create the second pane; it becomes active. */
    fun move(path: RelativePath, toPane: Int, toIndex: Int): Workspace {
        val (fromPane, fromTab) = find(path) ?: return this
        if (toPane >= MAX_PANES) return this

        val withoutTab = withPane(
            fromPane,
            panes[fromPane].let { pane ->
                val tabs = pane.tabs.filterIndexed { index, _ -> index != fromTab }

                val active = if (pane.active > fromTab) pane.active - 1 else pane.active

                EditorPane(
                    tabs,
                    active.coerceAtMost(tabs.lastIndex)
                )
            }
        )

        val panesBefore = if (toPane < withoutTab.panes.size) {
            withoutTab.panes
        } else {
            withoutTab.panes + EditorPane()
        }

        val target = panesBefore[toPane]

        val index = toIndex.coerceIn(0, target.tabs.size)

        val tabs = target.tabs.toMutableList().apply { add(index, path) }

        val moved = Workspace(panes = panesBefore, activePane = activePane)
            .withPane(
                index = toPane,
                pane = EditorPane(tabs, index)
            ).copy(activePane = toPane)

        return moved.withoutEmptyPanes()
    }

    /** Makes [pane] the one the keyboard works in. */
    fun focus(pane: Int): Workspace = if (pane in panes.indices) copy(activePane = pane) else this

    /** Follows a rename or move: the tabs of [from], or of anything inside it when it is a folder, now show [to]. */
    fun renamed(from: RelativePath, to: RelativePath): Workspace = copy(
        panes.map { pane ->
            pane.copy(
                pane.tabs.map {
                    if (it.isWithin(from)) {
                        it.rebased(from, to)
                    } else {
                        it
                    }
                }
            )
        }
    )

    /** Closes the tabs of [path], or of anything inside it when it is a folder. */
    fun without(path: RelativePath): Workspace = closeWhere { it.isWithin(path) }

    /** Closes the tabs whose file is not in [existing] (files deleted while the vault was closed). */
    fun keepingOnly(existing: Set<RelativePath>): Workspace = closeWhere {
        it !in existing && it !in TOOL_TABS
    }

    private fun closeWhere(predicate: (RelativePath) -> Boolean): Workspace {
        var workspace = this

        while (true) {
            val (pane, tab) = workspace.panes.withIndex().firstNotNullOfOrNull { (pane, it) ->
                it
                    .tabs
                    .indexOfFirst(predicate)
                    .takeIf { tab -> tab >= 0 }
                    ?.let { tab ->
                        pane to tab
                    }
            } ?: return workspace

            workspace = workspace.close(pane, tab)
        }
    }

    private fun withPane(index: Int, pane: EditorPane): Workspace = copy(
        panes.mapIndexed { i, it ->
            if (i == index) pane else it
        }
    )

    /** Drops panes without tabs while another pane remains, keeping the active pane on one that still exists. */
    private fun withoutEmptyPanes(): Workspace {
        val hasNoEmptyPane = panes.size < MAX_PANES || panes.none { it.tabs.isEmpty() }
        if (hasNoEmptyPane) return this

        val kept = panes
            .withIndex()
            .filter { it.value.tabs.isNotEmpty() }
            .ifEmpty { listOf(panes.withIndex().first()) }

        val active = kept.indexOfFirst { it.index == activePane }.takeIf { it >= 0 } ?: 0

        return Workspace(
            kept.map { it.value },
            active
        )
    }

    companion object {
        /** The graph's tab: no vault file, and the name of none, since it starts with a dot. */
        val GRAPH = RelativePath(".notekea-graph")

        /** The Query tab, no vault file either. */
        val QUERY = RelativePath(".notekea-query")

        /** The Tasks tab, no vault file either. */
        val TASKS = RelativePath(".notekea-tasks")
        val STUDY = RelativePath(".notekea-study")

        /** The Charts tab: the list of the vault's charts. */
        val CHARTS = RelativePath(".notekea-charts")

        /** The Suggestions tab. */
        val SUGGESTIONS = RelativePath(".notekea-suggestions")

        /** The tabs that show a tool of the vault, not one of its files. */
        val TOOL_TABS = setOf(GRAPH, QUERY, TASKS, STUDY, CHARTS, SUGGESTIONS)
        const val MAX_PANES = 2
        private const val LAST_TAB_NUMBER = 9
        val EMPTY = Workspace()
    }
}
