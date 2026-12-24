package com.maxrave.simpmusic

import kotlinx.coroutines.flow.MutableStateFlow

/** Battery saver switch. The platform app loads and persists it. */
object RvxPower {
    val saver = MutableStateFlow(false)
    var save: (Boolean) -> Unit = {}

    fun set(on: Boolean) {
        saver.value = on
        save(on)
    }
}
