package com.maxrave.simpmusic

import kotlinx.coroutines.flow.MutableStateFlow

/** Listening days in a row. The platform app loads, saves and tells the time. */
object RvxStreak {
    /** A day counts once this many seconds were played on it. */
    const val DAY_SECONDS = 30

    /** Seconds played per local day, keyed by days since 1970. */
    val days = MutableStateFlow<Map<Long, Int>>(emptyMap())
    var save: (Map<Long, Int>) -> Unit = {}

    /** Local day number and hour of the day. */
    var now: () -> Pair<Long, Int> = { 0L to 12 }

    fun add(seconds: Int) {
        val today = now().first
        val next = days.value.toMutableMap()
        next[today] = (next[today] ?: 0) + seconds
        // About four years are kept: the last flame colour needs a streak of 1000 days.
        next.keys.removeAll { it < today - 1500 }
        days.value = next
        save(next)
    }

    fun listened(
        map: Map<Long, Int>,
        day: Long,
    ) = (map[day] ?: 0) >= DAY_SECONDS

    /** Days in a row up to today; a day not yet played does not break it until it is over. */
    fun streak(
        map: Map<Long, Int>,
        today: Long,
    ): Int {
        var day = if (listened(map, today)) today else today - 1
        var count = 0
        while (listened(map, day)) {
            count++
            day--
        }
        return count
    }
}
