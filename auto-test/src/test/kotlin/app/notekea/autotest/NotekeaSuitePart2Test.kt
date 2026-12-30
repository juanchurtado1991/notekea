package app.notekea.autotest

import com.testbuddy.TestBuddyJUnit
import com.testbuddy.shard

class NotekeaSuitePart2Test : TestBuddyJUnit(
    NotekeaSuite.selected().shard(
        1,
        NotekeaSuiteParts.COUNT,
        NotekeaSuiteParts::asksModel
    )
)
