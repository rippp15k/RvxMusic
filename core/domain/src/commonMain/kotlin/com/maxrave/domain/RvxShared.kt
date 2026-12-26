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

    fun record(
        videoId: String,
        ms: Long,
        name: String,
    ) {
        val before = songs.remove(videoId).orEmpty()
        // Playing a passage again replaces what was written there the first time.
        songs[videoId] = (before.filterNot { it.ms in ms - 600..ms + 600 } + Heard(ms, name)).sortedBy { it.ms }
        if (songs.size > 30) songs.remove(songs.keys.first())
    }

    /** The chords of one line, from [from] up to [to]: the one still ringing when it starts, then each change. */
    fun between(
        videoId: String,
        from: Long,
        to: Long,
    ): List<Heard> {
        val all = songs[videoId] ?: return emptyList()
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
