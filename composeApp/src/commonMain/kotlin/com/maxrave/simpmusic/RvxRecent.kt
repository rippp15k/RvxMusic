package com.maxrave.simpmusic

import com.maxrave.common.LOCAL_PLAYLIST_ID
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import kotlinx.coroutines.flow.MutableStateFlow

/** Playlists and albums played last, newest first. The platform app loads and persists them. */
object RvxRecent {
    data class Item(
        val id: String,
        val name: String,
        val art: String?,
    )

    val items = MutableStateFlow<List<Item>>(emptyList())
    var save: (List<Item>) -> Unit = {}

    /** How many times each id was started; orders the own playlists in the Library. */
    val counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    var saveCounts: (Map<String, Int>) -> Unit = {}
    private var lastStarted: String? = null

    /** Ids that open a page of their own; radios and single songs are not kept. */
    private fun opens(id: String) =
        id.startsWith(LOCAL_PLAYLIST_ID) ||
            (!id.startsWith("RDAMVM") && listOf("PL", "VLPL", "RD", "OLAK", "MPRE").any { id.startsWith(it) })

    fun record(data: QueueData.Data?) {
        val id = data?.playlistId ?: return
        if (data.playlistType == PlaylistType.RADIO || !opens(id)) return
        // Queue names look like: Playlist "Title".
        val raw = data.playlistName.orEmpty()
        val name = if (raw.count { it == '"' } >= 2) raw.substringAfter('"').substringBeforeLast('"') else raw
        if (name.isBlank()) return
        val art =
            (data.firstPlayedTrack ?: data.listTracks.firstOrNull())
                ?.thumbnails
                ?.lastOrNull()
                ?.url
        if (id != lastStarted) {
            lastStarted = id
            counts.value = counts.value + (id to (counts.value[id] ?: 0) + 1)
            saveCounts(counts.value)
        }
        val next = (listOf(Item(id, name, art)) + items.value.filter { it.id != id }).take(12)
        if (next == items.value) return
        items.value = next
        save(next)
    }
}
