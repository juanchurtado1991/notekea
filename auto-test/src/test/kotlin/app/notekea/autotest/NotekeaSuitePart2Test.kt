package app.notekea.autotest

import com.testbuddy.TestBuddyJUnit
import com.testbuddy.shard

/** Part 2 of the automated cases of Notekea's Auto-Test; the parts run at the same time, each in its own JVM. */
class NotekeaSuitePart2Test : TestBuddyJUnit(
    NotekeaSuite.selected().shard(
        1,
        NotekeaSuiteParts.COUNT,
        NotekeaSuiteParts::asksModel
    )
)
