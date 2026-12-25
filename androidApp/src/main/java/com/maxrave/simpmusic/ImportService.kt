package com.maxrave.simpmusic

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.searchResult.songs.SongsResult
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.SearchRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import kotlin.math.abs

/** Runs a playlist import in a foreground service, so it survives leaving or swiping away the app. */
class ImportService : Service() {
    private val scope = MainScope()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val link = intent?.getStringExtra("link")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, notification("Membaca playlist…", true), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(ID, notification("Membaca playlist…", true))
        }
        if (link == null || running) return START_NOT_STICKY
        running = true
        // The player service must not end the process while this is working.
        System.setProperty("rvx.importing", "1")
        scope.launch {
            val result =
                try {
                    import(link)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "Impor gagal: ${e.message}"
                }
            finish(result)
        }
        return START_NOT_STICKY
    }

    /** Android 15 limits data sync services; stop cleanly when it says so. */
    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) = finish("Impor terhenti oleh sistem, coba lagi")

    override fun onDestroy() {
        running = false
        System.clearProperty("rvx.importing")
        scope.cancel()
        super.onDestroy()
    }

    private fun finish(message: String) {
        status.value = message
        running = false
        System.clearProperty("rvx.importing")
        stopForeground(STOP_FOREGROUND_DETACH)
        getSystemService(NotificationManager::class.java).notify(ID, notification(message, false))
        stopSelf()
    }

    private fun report(message: String) {
        status.value = message
        getSystemService(NotificationManager::class.java).notify(ID, notification(message, true))
    }

    private fun notification(
        text: String,
        ongoing: Boolean,
    ): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("import", "Impor playlist", NotificationManager.IMPORTANCE_LOW))
        }
        val open =
            PendingIntent.getActivity(this, 0, Intent(this, ImportActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val builder =
            if (Build.VERSION.SDK_INT >= 26) {
                Notification.Builder(this, "import")
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
        return builder
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Impor playlist")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .build()
    }

    private suspend fun import(link: String): String {
        val response =
            withContext(Dispatchers.IO) {
                val token =
                    runCatching { RvxSync.accessToken(applicationContext) }
                        .getOrElse { error("login Google dulu") }
                JSONObject(
                    RvxSync.request("POST", "/functions/v1/import-playlist", token, JSONObject().put("url", link).toString()),
                )
            }
        val array = response.getJSONArray("tracks")
        val tracks = List(array.length()) { array.getJSONObject(it) }
        val koin = GlobalContext.get()
        val search = koin.get<SearchRepository>()
        val songs = koin.get<SongRepository>()
        val playlists = koin.get<LocalPlaylistRepository>()

        val taken = playlists.getAllLocalPlaylists().first().map { it.title }.toSet()
        val base = response.optString("name").ifBlank { "Playlist impor" }
        var name = base
        var copy = 2
        while (name in taken) name = "$base ($copy)".also { copy++ }
        playlists.insertLocalPlaylist(LocalPlaylistEntity(title = name), "").lastOrNull()
        val id = playlists.getAllLocalPlaylists().first().first { it.title == name }.id

        var added = 0
        var done = 0
        // Tracks the server already resolved to a YouTube id go straight in, no searching on the phone.
        val (ready, unresolved) = tracks.partition { it.optString("videoId").isNotEmpty() }
        for (track in ready) {
            val song = direct(track)
            songs.insertSong(song).lastOrNull()
            playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
            added++
            done++
            if (done % 10 == 0) report("$done/${tracks.size} • ${song.title}")
        }
        // Five searches at a time; each batch is saved in playlist order so songs appear as they arrive.
        for (batch in unresolved.chunked(5)) {
            val matches =
                coroutineScope {
                    batch.map { async(Dispatchers.IO) { runCatching { match(search, it) }.getOrNull() } }.awaitAll()
                }
            for (found in matches.filterNotNull()) {
                val song = found.toTrack().toSongEntity()
                songs.insertSong(song).lastOrNull()
                playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
                added++
            }
            done += batch.size
            report("$done/${tracks.size} • ${batch.last().optString("title")} - ${batch.last().optString("artist")}")
        }
        return "Selesai: $added dari ${tracks.size} lagu masuk ke “$name”"
    }

    private fun direct(track: JSONObject): SongEntity {
        val seconds = (track.optLong("ms") / 1000).toInt()
        val videoId = track.getString("videoId")
        return SongEntity(
            videoId = videoId,
            title = track.optString("title"),
            artistName = listOf(track.optString("artist")),
            artistId = null,
            duration = "%d:%02d".format(seconds / 60, seconds % 60),
            durationSeconds = seconds,
            isAvailable = true,
            isExplicit = false,
            likeStatus = "INDIFFERENT",
            thumbnails = track.optString("art").ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            videoType = "MUSIC_VIDEO_TYPE_ATV",
            category = null,
            resultType = null,
        )
    }

    private fun words(value: String) =
        value
            .lowercase()
            .replace(Regex("\\(.*?\\)|\\[.*?]|feat\\..*| - .*remaster.*"), " ")
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotEmpty() }
            .toSet()

    /** Scores candidates on title, artist and length; tries the title alone if the first search misses. */
    private suspend fun match(
        search: SearchRepository,
        track: JSONObject,
    ): SongsResult? {
        val title = track.optString("title")
        val artist = track.optString("artist")
        val seconds = (track.optLong("ms") / 1000).toInt()
        val wanted = words(title)
        val singers = words(artist)

        fun score(song: SongsResult): Int {
            val titleHit = if (wanted.isEmpty()) 0 else words(song.title.orEmpty()).intersect(wanted).size * 60 / wanted.size
            val artistHit = if (words(song.artists?.joinToString(" ") { it.name }.orEmpty()).any { it in singers }) 30 else 0
            val gap = abs((song.durationSeconds ?: 0) - seconds)
            return titleHit + artistHit + if (gap <= 3) 20 else if (gap <= 10) 10 else 0
        }

        for (query in listOf("$title $artist", title)) {
            val best =
                search
                    .getSearchDataSong(query)
                    .lastOrNull()
                    ?.data
                    .orEmpty()
                    .take(8)
                    .maxByOrNull(::score)
            if (best != null && score(best) >= 50) return best
        }
        return null
    }

    companion object {
        private const val ID = 4711
        var running = false
            private set
        val status = MutableStateFlow("")
    }
}
