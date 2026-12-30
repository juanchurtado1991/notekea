package app.notekea.shell.domain

import app.notekea.core.common.files.RelativePath

data class Workspace(val panes: List<EditorPane> = listOf(EditorPane()), val activePane: Int = 0) {
    /** The file shown in the active pane, or null when it has no tab. */
    val activePath: RelativePath?
        get() = panes.getOrNull(activePane)?.activePath

    val isSplit: Boolean
        get() = panes.size == MAX_PANES

    fun find(path: RelativePath): Pair<Int, Int>? = panes.withIndex().firstNotNullOfOrNull { (pane, it) ->
        it
            .tabs
            .indexOf(element = path)
            .takeIf { tab -> tab >= 0 }
            ?.let { tab ->
                pane to tab
            }
    }

    fun paneOpening(path: RelativePath): Int = find(path)?.first ?: activePane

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

        return withPane(activePane, EditorPane(tabs, active))
    }

    fun select(pane: Int, tab: Int): Workspace {
        val target = panes.getOrNull(pane) ?: return this
        if (tab !in target.tabs.indices) return this

        return withPane(index = pane, pane = target.copy(active = tab)).copy(activePane = pane)
    }

    fun cycle(step: Int): Workspace {
        val pane = panes[activePane]
        if (pane.tabs.isEmpty()) return this

        return select(activePane, (pane.active + step).mod(pane.tabs.size))
    }

    fun jump(number: Int): Workspace {
        val pane = panes[activePane]
        val tab = if (number >= LAST_TAB_NUMBER) pane.tabs.lastIndex else number - 1
        return select(activePane, tab)
    }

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

        return withPane(pane, EditorPane(tabs, active)).withoutEmptyPanes()
    }

    fun closeOthers(pane: Int, tab: Int): Workspace {
        val path = panes
            .getOrNull(pane)
            ?.tabs
            ?.getOrNull(index = tab) ?: return this

        return withPane(index = pane, pane = EditorPane(listOf(path), 0)).copy(activePane = pane)
    }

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
            .withPane(index = other, pane = EditorPane(tabs, index))
            .copy(activePane = other)
    }

    fun compare(path: RelativePath, other: RelativePath): Workspace {
        val opened = open(path)
        val pane = opened.activePane
        val isTogether = opened.find(other)?.first == pane
        return if (isTogether) opened.move(other, MAX_PANES - 1 - pane, 0) else opened.openBeside(other)
    }

    fun splitRight(): Workspace {
        val path = activePath ?: return this
        if (isSplit) return this
        return move(path, 1, 0)
    }

    fun move(path: RelativePath, toPane: Int, toIndex: Int): Workspace {
        val (fromPane, fromTab) = find(path) ?: return this
        if (toPane >= MAX_PANES) return this

        val withoutTab = withPane(
            fromPane,
            panes[fromPane].let { pane ->
                val tabs = pane.tabs.filterIndexed { index, _ -> index != fromTab }

                val active = if (pane.active > fromTab) pane.active - 1 else pane.active

                EditorPane(tabs, active.coerceAtMost(tabs.lastIndex))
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
            .withPane(index = toPane, pane = EditorPane(tabs, index))
            .copy(activePane = toPane)

        return moved.withoutEmptyPanes()
    }

    fun focus(pane: Int): Workspace = if (pane in panes.indices) copy(activePane = pane) else this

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

    fun without(path: RelativePath): Workspace = closeWhere { it.isWithin(path) }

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

    private fun withoutEmptyPanes(): Workspace {
        val hasNoEmptyPane = panes.size < MAX_PANES || panes.none { it.tabs.isEmpty() }
        if (hasNoEmptyPane) return this

        val kept = panes
            .withIndex()
            .filter { it.value.tabs.isNotEmpty() }
            .ifEmpty { listOf(panes.withIndex().first()) }

        val active = kept.indexOfFirst { it.index == activePane }.takeIf { it >= 0 } ?: 0

        return Workspace(kept.map { it.value }, active)
    }

    companion object {
        val GRAPH = RelativePath(".notekea-graph")

        val QUERY = RelativePath(".notekea-query")

        val TASKS = RelativePath(".notekea-tasks")
        val STUDY = RelativePath(".notekea-study")

        val CHARTS = RelativePath(".notekea-charts")

        val MEETINGS = RelativePath(".notekea-meetings")

        val SUGGESTIONS = RelativePath(".notekea-suggestions")

        val TOOL_TABS = setOf(GRAPH, QUERY, TASKS, STUDY, CHARTS, MEETINGS, SUGGESTIONS)
        const val MAX_PANES = 2
        private const val LAST_TAB_NUMBER = 9
        val EMPTY = Workspace()
    }
}
