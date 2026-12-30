package app.notekea.autotest

import com.testbuddy.TestBuddyJUnit
import com.testbuddy.shard

class NotekeaSuitePart3Test : TestBuddyJUnit(
    NotekeaSuite.selected().shard(
        2,
        NotekeaSuiteParts.COUNT,
        NotekeaSuiteParts::asksModel
    )
)
