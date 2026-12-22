package app.notekea.autotest

import com.testbuddy.TestBuddyJUnit
import com.testbuddy.shard

/** Part 3 of the automated cases of Notekea's Auto-Test; the parts run at the same time, each in its own JVM. */
class NotekeaSuitePart3Test : TestBuddyJUnit(
    NotekeaSuite.selected().shard(
        2,
        NotekeaSuiteParts.COUNT,
        NotekeaSuiteParts::asksModel
    )
)
