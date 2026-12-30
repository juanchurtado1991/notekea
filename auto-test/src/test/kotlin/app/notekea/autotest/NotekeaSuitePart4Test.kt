package app.notekea.autotest

import com.testbuddy.TestBuddyJUnit
import com.testbuddy.shard

class NotekeaSuitePart4Test : TestBuddyJUnit(
    NotekeaSuite.selected().shard(
        3,
        NotekeaSuiteParts.COUNT,
        NotekeaSuiteParts::asksModel
    )
)
