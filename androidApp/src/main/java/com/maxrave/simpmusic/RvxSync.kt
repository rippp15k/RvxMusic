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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Keeps local playlists backed up in the Supabase "playlists" table, matched by name.
 * A name synced before but gone locally was deleted or renamed here, so it is removed remotely.
 * A remote name never seen on this install (new phone, reinstall) is restored.
 * One pass runs at app start, when the app is left, and after an import.
 */
object RvxSync {
    const val BASE = "https://gnvrbxlsycdlapypeygs.supabase.co"
    const val KEY = "sb_publishable_ePWOloHzFEs1TGD4OUdjgg_FAXEM_pe"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    @Synchronized
    fun start(context: Context) {
        val app = context.applicationContext
        if (job?.isActive == true || account(app).getString("refresh_token", null) == null) return
        job =
            scope.launch {
                val koin = GlobalContext.get()
                val playlists = koin.get<LocalPlaylistRepository>()
                val songs = koin.get<SongRepository>()
                runCatching { sync(app, playlists, songs) }.onFailure { e -> Log.w("RvxSync", "sync failed: ${e.message}") }
                // Separate, so a missing table does not stop the playlist backup.
                runCatching { RvxCloud.sync(app, songs, accessToken(app)) }.onFailure { e -> Log.w("RvxSync", "account data: ${e.message}") }
            }
    }

    /** One full pass, waited for; throws when anything was not saved. Used before signing out. */
    fun syncNow(context: Context) {
        val app = context.applicationContext
        runBlocking(Dispatchers.IO) {
            job?.join()
            val koin = GlobalContext.get()
            val songs = koin.get<SongRepository>()
            sync(app, koin.get<LocalPlaylistRepository>(), songs)
            RvxCloud.sync(app, songs, accessToken(app))
        }
    }

    /** The account id carried inside the access token. */
    fun userId(token: String): String =
        JSONObject(String(Base64.decode(token.split(".")[1], Base64.URL_SAFE))).getString("sub")

    @Synchronized
    fun stop(context: Context) {
        job?.cancel()
        job = null
        context.getSharedPreferences("sync", Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun account(context: Context) = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    private suspend fun sync(
        context: Context,
        playlists: LocalPlaylistRepository,
        songs: SongRepository,
    ) {
        val token = accessToken(context)
        val state = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
        val known = state.getStringSet("known", emptySet()).orEmpty()
        val local = playlists.getAllLocalPlaylists().first().distinctBy { it.title }
        val names = local.map { it.title }.toSet()
        val rows = JSONArray(request("GET", "/rest/v1/playlists?select=id,name,tracks", token))
        val remote = (0 until rows.length()).map { rows.getJSONObject(it) }.associateBy { it.getString("name") }
        val synced = names.toMutableSet()

        for (playlist in local) {
            val row = remote[playlist.title]
            val baseKey = "base:${playlist.title}"
            var ids = playlist.tracks.orEmpty()
            // Songs removed on another phone since the last sync go here too.
            val base = state.getString(baseKey, null)?.let { saved -> JSONArray(saved).let { a -> List(a.length()) { a.getString(it) }.toSet() } }
            if (row != null && base != null && playlist.title in known) {
                val gone = base - idsOf(row.getJSONArray("tracks")).toSet()
                if (gone.any { it in ids }) {
                    val found = songs.getSongsByListVideoId(gone.toList()).first().associateBy { it.videoId }
                    playlists.getPlaylistRows(playlist.id).filter { it.songId in gone }.forEach { pair ->
                        found[pair.songId]?.let { playlists.removeTrackFromLocalPlaylist(playlist.id, it, pair.id, "", "", "").lastOrNull() }
                    }
                    ids = ids - gone
                }
            }
            val tracks = JSONArray()
            if (ids.isNotEmpty()) {
                val found = songs.getSongsByListVideoId(ids).first().associateBy { it.videoId }
                ids.mapNotNull { found[it] }.forEach { tracks.put(toJson(it)) }
            }
            // Never synced on this install (new phone, or a restore cut short): merge the cloud
            // songs in first, so a shorter local copy cannot replace the backup.
            if (row != null && playlist.title !in known) {
                val cloud = row.getJSONArray("tracks")
                val have = ids.toSet()
                for (i in 0 until cloud.length()) {
                    val json = cloud.getJSONObject(i)
                    if (json.getString("videoId") in have) continue
                    val song = fromJson(json)
                    songs.insertSong(song).lastOrNull()
                    playlists.addTrackToLocalPlaylist(playlist.id, song, "", "", "").lastOrNull()
                    tracks.put(json)
                }
            } else if (row != null && base != null) {
                // Songs added on another phone since the last sync come here.
                val cloud = row.getJSONArray("tracks")
                val have = ids.toSet()
                for (i in 0 until cloud.length()) {
                    val json = cloud.getJSONObject(i)
                    val id = json.getString("videoId")
                    if (id in have || id in base) continue
                    val song = fromJson(json)
                    songs.insertSong(song).lastOrNull()
                    playlists.addTrackToLocalPlaylist(playlist.id, song, "", "", "").lastOrNull()
                    tracks.put(json)
                }
            }
            val body = JSONObject().put("name", playlist.title).put("tracks", tracks)
            if (row == null) {
                request("POST", "/rest/v1/playlists", token, body.toString())
            } else if (idsOf(row.getJSONArray("tracks")) != idsOf(tracks)) {
                // HttpURLConnection has no PATCH, so replace the row: add the new one, then drop the old.
                request("POST", "/rest/v1/playlists", token, body.toString())
                request("DELETE", "/rest/v1/playlists?id=eq.${row.getString("id")}", token)
            }
            state.edit().putString(baseKey, JSONArray(idsOf(tracks)).toString()).apply()
        }

        for ((name, row) in remote) {
            if (name in names) continue
            if (name in known) {
                request("DELETE", "/rest/v1/playlists?id=eq.${row.getString("id")}", token)
            } else {
                restore(name, row.getJSONArray("tracks"), playlists, songs)
                synced += name
            }
        }
        state.edit().putStringSet("known", synced).apply()
    }

    private suspend fun restore(
        name: String,
        tracks: JSONArray,
        playlists: LocalPlaylistRepository,
        songs: SongRepository,
    ) {
        playlists.insertLocalPlaylist(LocalPlaylistEntity(title = name), "").lastOrNull()
        val id = playlists.getAllLocalPlaylists().first().firstOrNull { it.title == name }?.id ?: return
        for (i in 0 until tracks.length()) {
            val song = fromJson(tracks.getJSONObject(i))
            songs.insertSong(song).lastOrNull()
            playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
        }
    }

    private fun idsOf(tracks: JSONArray) = (0 until tracks.length()).map { tracks.getJSONObject(it).getString("videoId") }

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
