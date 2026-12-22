package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHistoryThesisChanges {
    val all = listOf(
        change(
            "add a task to chapter 4: check the 1852 Dundee flax prices",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Chapter 4 Flax and linen", "1852")
        ),
        change(
            "set chapter 3's status to revised",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Chapter 3 Timber duties", "revised")
        ),
        change(
            "tag the Bergen workshop note #presented",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("North Sea Trade Workshop Bergen", "presented")
        ),
        change(
            "log today in my writing log: chapter 4, 980 words",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("Writing log", "980")
        ),
        change(
            "make a note called Pending claims listing the expense claims I'm " +
                "still waiting on",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Pending claims", "Hull train", "Utrecht registration"),
            lacks = listOf("Bergen flight")
        ),
        change(
            "move the annual review note into the Thesis folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Annual review", "Thesis")
        ),
        change(
            "rename the Utrecht conference note to Utrecht 2027",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Utrecht 2027")
        ),
        change(
            "move my NRS visit on 2026-11-19 to 2026-11-26",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("National Records of Scotland", "2026-11-26")
        ),
        change(
            "tag every book note I rated 4 or more with #core",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "propose"),
            listOf(
                "Merchants of the Northern Sea",
                "Timber and Empire",
                "Ports and Paperwork"
            ),
            lacks = listOf("The Flax Frontier", "Baltic Credit Networks")
        ),
        change(
            "tag the chapters that are still under their target word count #behind",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "add_tag", "propose"),
            listOf(
                "Chapter 1 Introduction",
                "Chapter 3 Timber duties",
                "Chapter 4 Flax and linen"
            ),
            lacks = listOf("Chapter 2 Leith merchants")
        ),
        change(
            "add to the NRS note that CE57/1/12 is back from conservation",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("National Records of Scotland", "conservation")
        ),
        change(
            "link chapter 3 to Timber and Empire",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Chapter 3 Timber duties", "Timber and Empire")
        )
    )
}
