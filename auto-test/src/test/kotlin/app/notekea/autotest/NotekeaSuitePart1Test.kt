package app.notekea.autotest

import com.testbuddy.TestBuddyJUnit
import com.testbuddy.shard

class NotekeaSuitePart1Test : TestBuddyJUnit(
    NotekeaSuite.selected().shard(
        0,
        NotekeaSuiteParts.COUNT,
        NotekeaSuiteParts::asksModel
    )
)
