package com.maxrave.simpmusic

import kotlinx.coroutines.flow.MutableStateFlow

/** RvxMusic (Google) account state. The platform app fills it in. */
object RvxAccount {
    val name = MutableStateFlow<String?>(null)
    var signIn: () -> Unit = {}
    var signOut: () -> Unit = {}
    var openProfile: () -> Unit = {}
    var importPlaylist: () -> Unit = {}
    val importing = MutableStateFlow(false)

    /** Counts changes that arrived from the account, so open lists can reload. */
    val changed = MutableStateFlow(0)
}
