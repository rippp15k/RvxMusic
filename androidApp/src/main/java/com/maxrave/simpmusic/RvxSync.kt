package com.maxrave.simpmusic

import android.content.Context
import android.util.Base64
import android.util.Log
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.SongRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Keeps this phone and the account the same: playlists here, the rest in [RvxCloud].
 * While the app is on screen, a change on either side is passed on within a few seconds.
 */
object RvxSync {
    const val BASE = "https://gnvrbxlsycdlapypeygs.supabase.co"
    const val KEY = "sb_publishable_ePWOloHzFEs1TGD4OUdjgg_FAXEM_pe"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var job: Job? = null
    private var live: Job? = null

    /** Someone else saved first: read again and merge. */
    class Conflict : Exception("changed elsewhere")

    /** One pass soon (app start, app left, after an import). */
    @Synchronized
    fun start(context: Context) {
        val app = context.applicationContext
        if (job?.isActive == true || account(app).getString("refresh_token", null) == null) return
        job = scope.launch { runCatching { pass(app) }.onFailure { e -> Log.w("RvxSync", "sync failed: ${e.message}") } }
    }

    /** Real time, for as long as the app is on screen. */
    @Synchronized
    fun watch(context: Context) {
        val app = context.applicationContext
        if (live?.isActive == true || account(app).getString("refresh_token", null) == null) return
        live =
            scope.launch {
                launch { RvxRealtime.listen(app) { wake.trySend(Unit) } }
                // Changes made on this phone are noticed by looking; this is a few small local reads.
                launch {
                    var last: Int? = null
                    var ticks = 0
                    while (isActive) {
                        val now = runCatching { fingerprint() }.getOrNull()
                        // Once a minute regardless, for listening time and the streak.
                        if (now != last || ++ticks >= 15) {
                            last = now
                            ticks = 0
                            wake.trySend(Unit)
                        }
                        delay(4_000)
                    }
                }
                for (signal in wake) {
                    // Several changes in a row become one pass.
                    delay(700)
                    runCatching { pass(app) }.onFailure { e -> Log.w("RvxSync", "live sync failed: ${e.message}") }
                }
            }
    }

    @Synchronized
    fun unwatch() {
        live?.cancel()
        live = null
    }

    /** One full pass, waited for; throws when anything was not saved. Used before signing out. */
    fun syncNow(context: Context) {
        val app = context.applicationContext
        check(!ImportService.running) { "import still running" }
        runBlocking(Dispatchers.IO) { pass(app) }
    }

    private suspend fun pass(app: Context) =
        lock.withLock {
            // Never cut off halfway: a half-applied playlist would later read as songs removed by hand.
            withContext(NonCancellable) {
                // An import is still filling its playlist; it asks for a pass when done.
                if (ImportService.running) return@withContext
                val koin = GlobalContext.get()
                val songs = koin.get<SongRepository>()
                val playlists = koin.get<LocalPlaylistRepository>()
                var tries = 0
                while (true) {
                    try {
                        // Both run even if one fails, so one broken table does not stop the other.
                        val first = runCatching { sync(app, playlists, songs) }
                        val second = runCatching { RvxCloud.sync(app, songs, accessToken(app)) }
                        if (first.getOrDefault(false) or second.getOrDefault(false)) RvxAccount.changed.value++
                        first.getOrThrow()
                        second.getOrThrow()
                        break
                    } catch (e: Conflict) {
                        if (++tries >= 4) throw e
                    }
                }
            }
        }

    /** Changes when a playlist, a like or a setting changes. */
    private suspend fun fingerprint(): Int {
        val koin = GlobalContext.get()
        val playlists = koin.get<LocalPlaylistRepository>()
        var hash = koin.get<SongRepository>().getLikedSongs().first().map { it.videoId }.hashCode()
        playlists.getAllLocalPlaylists().first().forEach { playlist ->
            hash = 31 * hash + playlist.title.hashCode()
            hash = 31 * hash + playlists.getPlaylistRows(playlist.id).map { it.songId }.hashCode()
        }
        return 31 * hash + RvxCloud.settingsHash()
    }

    /** The account id carried inside the access token. */
    fun userId(token: String): String =
        JSONObject(String(Base64.decode(token.split(".")[1], Base64.URL_SAFE))).getString("sub")

    @Synchronized
    fun stop(context: Context) {
        val app = context.applicationContext
        val running = job
        job?.cancel()
        job = null
        unwatch()
        scope.launch {
            running?.join()
            // After any pass in progress, so nothing writes the memory of the last sync back.
            lock.withLock { app.getSharedPreferences("sync", Context.MODE_PRIVATE).edit().clear().commit() }
        }
    }

    private fun account(context: Context) = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    private class Row(
        val tracks: List<JSONObject>,
        val deleted: Boolean,
        val version: Long,
    )

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

    /** Returns true when something on this phone was changed. */
    private suspend fun sync(
        context: Context,
        playlists: LocalPlaylistRepository,
        songs: SongRepository,
    ): Boolean {
        val token = accessToken(context)
        val state = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
        fun fetch() =
            JSONArray(request("GET", "/rest/v1/rvx_playlists?select=name,tracks,deleted,version", token))
                .objects()
                .associate { it.getString("name") to Row(it.getJSONArray("tracks").objects(), it.getBoolean("deleted"), it.getLong("version")) }

        fun save(
            name: String,
            tracks: List<JSONObject>,
            deleted: Boolean,
            version: Long,
        ) {
            val body =
                JSONObject()
                    .put("p_name", name)
                    .put("p_tracks", JSONArray(tracks))
                    .put("p_deleted", deleted)
                    .put("p_version", version)
            if (request("POST", "/rest/v1/rpc/rvx_save_playlist", token, body.toString()).trim() != "true") throw Conflict()
        }

        var remote = fetch()
        // First time on the new table: bring over what the previous version backed up, all of it first.
        if (remote.isEmpty()) {
            val old = runCatching { JSONArray(request("GET", "/rest/v1/playlists?select=name,tracks", token)).objects() }.getOrDefault(emptyList())
            if (old.isNotEmpty()) {
                old.distinctBy { it.getString("name") }.forEach { save(it.getString("name"), it.getJSONArray("tracks").objects(), false, 0) }
                remote = fetch()
            }
        }

        fun base(name: String) =
            state.getString("base:$name", null)?.let { saved -> JSONArray(saved).let { a -> List(a.length()) { a.getString(it) } } }

        fun remember(
            name: String,
            ids: List<String>?,
        ) {
            val edit = state.edit()
            if (ids == null) edit.remove("base:$name") else edit.putString("base:$name", JSONArray(ids).toString())
            edit.apply()
        }

        var changed = false
        val local = playlists.getAllLocalPlaylists().first().distinctBy { it.title }
        for (playlist in local) {
            val name = playlist.title
            val row = remote[name]
            val before = base(name)
            if (row?.deleted == true && before != null) {
                // Deleted on another phone.
                playlists.deleteLocalPlaylist(playlist.id, "").lastOrNull()
                remember(name, null)
                changed = true
                continue
            }
            val alive = row?.takeIf { !it.deleted }
            val ids = playlists.getPlaylistRows(playlist.id).map { it.songId }
            val thereIds = alive?.tracks?.map { it.getString("videoId") }
            val target = RvxMerge.playlist(ids, thereIds, before)
            if (target != ids) {
                apply(playlist.id, target, alive?.tracks.orEmpty(), playlists, songs)
                changed = true
            }
            if (alive == null || target != thereIds) {
                val known = alive?.tracks.orEmpty().associateBy { it.getString("videoId") }.toMutableMap()
                val missing = target.filter { it !in known }
                if (missing.isNotEmpty()) {
                    songs.getSongsByListVideoId(missing).first().forEach { known[it.videoId] = toJson(it) }
                }
                save(name, target.mapNotNull { known[it] }, false, row?.version ?: 0)
            }
            remember(name, target)
        }

        val names = local.map { it.title }.toSet()
        // Every playlist gone at once means the database was replaced, not that each was deleted.
        val wiped = local.isEmpty() && state.all.keys.count { it.startsWith("base:") } > 1
        for ((name, row) in remote) {
            if (name in names) continue
            when {
                row.deleted -> remember(name, null)
                base(name) != null && !wiped -> {
                    save(name, emptyList(), true, row.version)
                    remember(name, null)
                }
                else -> {
                    restore(name, row.tracks, playlists, songs)
                    remember(name, row.tracks.map { it.getString("videoId") })
                    changed = true
                }
            }
        }
        return changed
    }

    /** Makes the local playlist hold exactly [target], in that order. */
    private suspend fun apply(
        id: Long,
        target: List<String>,
        tracks: List<JSONObject>,
        playlists: LocalPlaylistRepository,
        songs: SongRepository,
    ) {
        // How many copies of each song are still wanted; the same song may be in a playlist twice.
        val wanted = target.groupingBy { it }.eachCount().toMutableMap()
        val rows = playlists.getPlaylistRows(id)
        val extra =
            rows.filter { row ->
                val left = wanted[row.songId] ?: 0
                if (left > 0) wanted[row.songId] = left - 1
                left == 0
            }
        if (extra.isNotEmpty()) {
            val found = songs.getSongsByListVideoId(extra.map { it.songId }.distinct()).first().associateBy { it.videoId }
            extra.forEach { row ->
                found[row.songId]?.let { playlists.removeTrackFromLocalPlaylist(id, it, row.id, "", "", "").lastOrNull() }
            }
        }
        val json = tracks.associateBy { it.getString("videoId") }
        for ((videoId, count) in wanted) {
            val track = json[videoId] ?: continue
            repeat(count) {
                val song = fromJson(track)
                songs.insertSong(song).lastOrNull()
                playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
            }
        }
        for (i in target.indices) {
            val now = playlists.getPlaylistRows(id).map { it.songId }
            if (i >= now.size) break
            if (now[i] == target[i]) continue
            val from = (i + 1 until now.size).firstOrNull { now[it] == target[i] } ?: continue
            playlists.moveItemInLocalPlaylist(id, from, i).lastOrNull()
        }
    }

    private suspend fun restore(
        name: String,
        tracks: List<JSONObject>,
        playlists: LocalPlaylistRepository,
        songs: SongRepository,
    ) {
        playlists.insertLocalPlaylist(LocalPlaylistEntity(title = name), "").lastOrNull()
        val id = playlists.getAllLocalPlaylists().first().firstOrNull { it.title == name }?.id ?: return
        for (track in tracks) {
            val song = fromJson(track)
            songs.insertSong(song).lastOrNull()
            playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
        }
    }

    fun toJson(song: SongEntity) =
        JSONObject()
            .put("videoId", song.videoId)
            .put("title", song.title)
            .put("artists", JSONArray(song.artistName.orEmpty()))
            .put("artistIds", JSONArray(song.artistId.orEmpty()))
            .put("duration", song.duration)
            .put("seconds", song.durationSeconds)
            .put("explicit", song.isExplicit)
            .put("thumbnail", song.thumbnails.orEmpty())
            .put("videoType", song.videoType)

    fun fromJson(json: JSONObject): SongEntity {
        fun list(key: String) = json.optJSONArray(key)?.let { array -> List(array.length()) { array.getString(it) } }
        return SongEntity(
            videoId = json.getString("videoId"),
            title = json.optString("title"),
            artistName = list("artists"),
            artistId = list("artistIds"),
            duration = json.optString("duration"),
            durationSeconds = json.optInt("seconds"),
            isAvailable = true,
            isExplicit = json.optBoolean("explicit"),
            likeStatus = "INDIFFERENT",
            thumbnails = json.optString("thumbnail").ifBlank { null },
            videoType = json.optString("videoType"),
            category = null,
            resultType = null,
        )
    }

    /** Access tokens expire after an hour; trade the refresh token for a new pair. */
    @Synchronized
    fun accessToken(context: Context): String {
        val prefs = account(context)
        val token = checkNotNull(prefs.getString("refresh_token", null)) { "signed out" }
        // Passes run often, so the current token is used until it is about to expire.
        prefs.getString("access_token", null)?.let { current ->
            val expires =
                runCatching { JSONObject(String(Base64.decode(current.split(".")[1], Base64.URL_SAFE))).getLong("exp") }.getOrDefault(0L)
            if (expires - System.currentTimeMillis() / 1000 > 120) return current
        }
        val json =
            JSONObject(
                request("POST", "/auth/v1/token?grant_type=refresh_token", null, JSONObject().put("refresh_token", token).toString()),
            )
        prefs
            .edit()
            .putString("access_token", json.getString("access_token"))
            .putString("refresh_token", json.getString("refresh_token"))
            .apply()
        return json.getString("access_token")
    }

    fun request(
        method: String,
        path: String,
        token: String?,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
    ): String {
        val http = URL(BASE + path).openConnection() as HttpURLConnection
        http.requestMethod = method
        http.connectTimeout = 15_000
        http.readTimeout = 45_000
        http.setRequestProperty("apikey", KEY)
        http.setRequestProperty("Content-Type", "application/json")
        token?.let { http.setRequestProperty("Authorization", "Bearer $it") }
        headers.forEach { (name, value) -> http.setRequestProperty(name, value) }
        if (body != null) {
            http.doOutput = true
            http.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = http.responseCode
        check(code in 200..299) {
            // Show the server's own reason (e.g. "playlist tidak ketemu") next to the status code.
            val reason =
                runCatching {
                    val json = JSONObject(http.errorStream.bufferedReader().use { it.readText() })
                    json.optString("error").ifBlank { json.optString("message") }
                }.getOrDefault("")
            "HTTP $code $reason".trim()
        }
        return http.inputStream.bufferedReader().use { it.readText() }
    }
}
