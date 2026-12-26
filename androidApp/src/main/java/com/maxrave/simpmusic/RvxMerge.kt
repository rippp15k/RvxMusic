package com.maxrave.simpmusic

/** The pure rules of two-way sync, kept apart so they can be tested without a phone. */
internal object RvxMerge {
    /**
     * What a playlist should hold, from this phone ([local]), the account ([remote], null when it has
     * none) and what both held at the last sync ([base], null when never synced here).
     * A side that did not change takes the other one whole, order included.
     */
    fun playlist(
        local: List<String>,
        remote: List<String>?,
        base: List<String>?,
    ): List<String> {
        if (remote == null || remote == local) return local
        // First meeting (new phone, reinstall): keep everything from both.
        if (base == null) return local + remote.filter { it !in local.toSet() }
        if (remote == base) return local
        if (local == base) return remote
        val before = base.toSet()
        val there = remote.toSet()
        val here = local.toSet()
        return local.filter { !(it in before && it !in there) } + remote.filter { it !in before && it !in here }
    }

    /** One setting: the changed side wins, this phone winning a tie; a new phone takes the account's. */
    fun <T> value(
        local: T?,
        remote: T?,
        base: T?,
    ): T? =
        when {
            remote == null -> local
            local == null || base == null -> remote
            local != base -> local
            else -> remote
        }
}
