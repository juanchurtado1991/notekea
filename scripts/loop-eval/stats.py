#!/usr/bin/env python3
"""stats.py interval <right> <total> | paired <lost> <won>

How sure a measurement is: the 95 % interval of a rate (Wilson), and whether a change that lost some tasks and won
others is better or worse than chance (exact McNemar test, the tasks that did not change left out).
"""
import math
import sys

Z = 1.96  # 95 %


def interval(right, total):
    """The 95 % Wilson interval of right/total, as two rates."""
    if total == 0:
        return 0.0, 1.0
    rate = right / total
    middle = (rate + Z * Z / (2 * total)) / (1 + Z * Z / total)
    half = Z * math.sqrt(rate * (1 - rate) / total + Z * Z / (4 * total * total)) / (1 + Z * Z / total)
    return max(0.0, middle - half), min(1.0, middle + half)


def paired(lost, won):
    """The two-sided exact McNemar p-value: how likely a split this uneven is when the change does nothing."""
    changed = lost + won
    if changed == 0:
        return 1.0
    fewer = min(lost, won)
    tail = sum(math.comb(changed, k) for k in range(fewer + 1)) / 2 ** changed
    return min(1.0, 2 * tail)


def said_interval(right, total):
    low, high = interval(right, total)
    return "%d/%d = %.1f %% (95 %%: %.1f–%.1f %%)" % (right, total, 100 * right / max(total, 1), 100 * low, 100 * high)


def said_paired(lost, won):
    p = paired(lost, won)
    verdict = "a real difference" if p < 0.05 else "within chance"
    return "lost %d, won %d: p = %.3f, %s" % (lost, won, p, verdict)


if __name__ == "__main__":
    kind, first, second = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
    print(said_interval(first, second) if kind == "interval" else said_paired(first, second))
