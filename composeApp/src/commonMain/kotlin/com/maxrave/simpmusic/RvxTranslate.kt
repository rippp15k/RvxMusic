package com.maxrave.simpmusic

import kotlinx.coroutines.flow.MutableStateFlow

/** Machine translation of lyric lines into Indonesian. The platform app fills in the request and the saving. */
object RvxTranslate {
    /** Same number of lines back (blank where nothing needs showing), or null when there is nothing or it failed. */
    var translate: (suspend (List<String>) -> List<String>?)? = null

    /** Whether translations are shown under the lyrics. */
    val enabled = MutableStateFlow(true)
    var saveEnabled: ((Boolean) -> Unit)? = null

    /** What to tell the reader when no translation is on screen; null when there is one. */
    val status = MutableStateFlow<String?>(null)

    /** Asks again for the lyrics on screen. */
    var retry: (() -> Unit)? = null

    fun toggle() {
        enabled.value = !enabled.value
        saveEnabled?.invoke(enabled.value)
    }
}
