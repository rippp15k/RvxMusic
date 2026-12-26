package com.maxrave.domain

import kotlinx.coroutines.flow.MutableStateFlow

/** Guitar chord view: the player writes what it hears, the player screen shows it. */
object RvxChords {
    val enabled = MutableStateFlow(false)
    val chord = MutableStateFlow<String?>(null)

    /** A chord and the moment in the song it was heard. */
    data class Heard(val ms: Long, val name: String)

    /** What has been heard of each song so far, so the chords can sit under their own lines like subtitles. */
    private val songs = LinkedHashMap<String, List<Heard>>()

    /** How far into each song has been listened to: lines past this have no chords yet. */
    private val reached = HashMap<String, Long>()

    fun record(
        videoId: String,
        ms: Long,
        name: String,
    ) {
        val before = songs.remove(videoId).orEmpty()
        reached[videoId] = maxOf(reached[videoId] ?: 0L, ms)
        // Once written, a passage keeps its chords: hearing it again must not reshuffle them.
        val written = before.isNotEmpty() && before.last().ms > ms && before.any { it.ms in ms - 2_000..ms + 2_000 }
        songs[videoId] = if (written) before else (before.filterNot { it.ms == ms } + Heard(ms, name)).sortedBy { it.ms }
        if (songs.size > 30) {
            val oldest = songs.keys.first()
            songs.remove(oldest)
            reached.remove(oldest)
        }
    }

    /** The chords of one line, from [from] up to [to]: the one still ringing when it starts, then each change. */
    fun between(
        videoId: String,
        from: Long,
        to: Long,
    ): List<Heard> {
        val all = songs[videoId] ?: return emptyList()
        // Not sung yet: nothing is shown, rather than whatever is ringing now.
        if (from > (reached[videoId] ?: 0L) + 400) return emptyList()
        val ringing = all.lastOrNull { it.ms <= from && from - it.ms < 8_000 }
        val out = ArrayList<Heard>()
        for (heard in listOfNotNull(ringing) + all.filter { it.ms > from && it.ms < to }) {
            if (out.lastOrNull()?.name != heard.name) out += heard
        }
        return out.take(8)
    }
}

/** Anonymous visitor cookie, used only while no account cookie exists. Kept in memory. */
object RvxGuest {
    var cookie: String? = null
}

/** When playback last stopped, in wall clock milliseconds. */
object RvxPlayback {
    @kotlin.concurrent.Volatile
    var pausedAt = 0L
}
