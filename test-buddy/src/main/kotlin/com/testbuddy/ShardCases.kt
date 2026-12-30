package com.testbuddy

/** Cases are dealt by turns; manual ones and those [together] picks stay in part 0. */
public fun Suite.shard(
    index: Int,
    count: Int,
    together: (AutomatedCase) -> Boolean = { false }
): Suite {
    require(count > 0 && index in 0 until count) { "Part $index of $count does not exist" }

    val shardManual = if (index == 0) manual else emptyList()
    val (kept, rest) = automated.partition(together)
    val first = if (index == 0) kept else emptyList()

    return withCases(
        first + rest.filterIndexed { position, _ ->
            position % count == index
        },
        shardManual
    )
}
