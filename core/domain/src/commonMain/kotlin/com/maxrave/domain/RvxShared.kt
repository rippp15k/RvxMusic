package com.maxrave.domain

import kotlinx.coroutines.flow.MutableStateFlow

/** Guitar chord view: the player writes what it hears, the player screen shows it. */
object RvxChords {
    val enabled = MutableStateFlow(false)
    val chord = MutableStateFlow<String?>(null)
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
