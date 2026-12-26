package com.maxrave.simpmusic

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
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
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.koin.core.context.GlobalContext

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
            startForeground(ID, notification(tr("Membaca playlist…", "Reading playlist…"), true), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(ID, notification(tr("Membaca playlist…", "Reading playlist…"), true))
        }
        if (link == null || running) return START_NOT_STICKY
        running = true
        status.value = tr("Membaca playlist…", "Reading playlist…")
        items.value = emptyList()
        progress.value = null
        // The player service must not end the process while this is working.
        System.setProperty("rvx.importing", "1")
        scope.launch {
            val result =
                try {
                    import(link)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    tr("Impor gagal", "Import failed") + ": ${e.message}"
                }
            finish(result)
        }
        return START_NOT_STICKY
    }

    /** Android 15 limits data sync services; stop cleanly when it says so. */
    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) = finish(tr("Impor terhenti oleh sistem, coba lagi", "The system stopped the import, try again"))

    override fun onDestroy() {
        running = false
        System.clearProperty("rvx.importing")
        scope.cancel()
        super.onDestroy()
    }

    private fun finish(message: String) {
        running = false
        status.value = message
        // It failed part way: back to the form, so the link can be tried again.
        if (progress.value?.finished == false) progress.value = null
        System.clearProperty("rvx.importing")
        stopForeground(STOP_FOREGROUND_REMOVE)
        // A short "done" notice under its own id that clears itself.
        getSystemService(NotificationManager::class.java).notify(ID + 1, notification(message, false))
        stopSelf()
        RvxSync.start(this)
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
            .setContentTitle(tr("Impor playlist", "Import playlist"))
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .apply { if (!ongoing && Build.VERSION.SDK_INT >= 26) setTimeoutAfter(8_000) }
            .build()
    }

    private suspend fun import(link: String): String {
        val response =
            withContext(Dispatchers.IO) {
                val token =
                    runCatching { RvxSync.accessToken(applicationContext) }
                        .getOrElse {
                            error(if (it.message == "signed out") tr("login Google dulu", "sign in with Google first") else tr("gagal masuk ke server", "could not reach the server") + ", ${it.message}")
                        }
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
        // The first available artwork becomes the playlist cover.
        val cover = tracks.firstNotNullOfOrNull { it.optString("art").ifBlank { null } }
        playlists.insertLocalPlaylist(LocalPlaylistEntity(title = name, thumbnail = cover), "").lastOrNull()
        val id = playlists.getAllLocalPlaylists().first().first { it.title == name }.id

        // The new playlist appears in Library straight away, and the import screen turns into it.
        progress.value = Progress(id, name, cover, tracks.size, 0, false, 0)
        RvxAccount.changed.value++
        var added = 0
        var done = 0
        val missed = mutableListOf<String>()
        // Tracks the server already resolved to a YouTube id go straight in, no searching on the phone.
        val (ready, unresolved) = tracks.partition { it.optString("videoId").isNotEmpty() }
        for (track in ready) {
            val song = direct(track)
            songs.insertSong(song).lastOrNull()
            playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
            added++
            done++
            show(song)
            progress.value = progress.value?.copy(done = done)
            if (done % 10 == 0) report("$done/${tracks.size} • ${song.title}")
        }
        // Five searches at a time; each batch is saved in playlist order so songs appear as they arrive.
        for (batch in unresolved.chunked(5)) {
            val matches =
                coroutineScope {
                    batch.map { async(Dispatchers.IO) { runCatching { withTimeoutOrNull(15_000) { match(search, it) } }.getOrNull() } }.awaitAll()
                }
            for (found in matches.filterNotNull()) {
                val song = found.toTrack().toSongEntity()
                songs.insertSong(song).lastOrNull()
                playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
                added++
                show(song)
            }
            done += batch.size
            progress.value = progress.value?.copy(done = done)
            batch.zip(matches).filter { it.second == null }.forEach { missed += "${it.first.optString("title")} - ${it.first.optString("artist")}" }
            report("$done/${tracks.size} • ${batch.last().optString("title")} - ${batch.last().optString("artist")}")
        }
        progress.value = progress.value?.copy(done = tracks.size, finished = true, missed = missed.size)
        RvxAccount.changed.value++
        val summary = tr("Selesai: $added dari ${tracks.size} lagu masuk ke “$name”", "Done: $added of ${tracks.size} songs added to “$name”")
        if (missed.isEmpty()) return summary
        return summary + "\n" + tr("Tidak ketemu versi aslinya: ", "No original version found: ") +
            missed.take(10).joinToString("; ") + if (missed.size > 10) " …" else ""
    }

    private fun show(song: SongEntity) {
        val item = Item(song.title, song.artistName?.joinToString().orEmpty(), song.thumbnails)
        items.value = items.value + item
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

    /** Looks in several wordings and takes the best result by the same singer; see [SongMatch]. */
    private suspend fun match(
        search: SearchRepository,
        track: JSONObject,
    ): SongsResult? {
        val title = track.optString("title")
        val artist = track.optString("artist")
        val seconds = (track.optLong("ms") / 1000).toInt()

        fun score(song: SongsResult) =
            SongMatch.score(title, artist, seconds, song.title.orEmpty(), song.artists.orEmpty().map { it.name }, song.durationSeconds ?: 0)

        var best: Pair<SongsResult, Int>? = null
        for (query in listOf("$title $artist", "$artist $title", title).distinct()) {
            val found =
                search
                    .getSearchDataSong(query)
                    .lastOrNull()
                    ?.data
                    .orEmpty()
                    .take(10)
                    .mapNotNull { song -> score(song)?.let { song to it } }
                    .maxByOrNull { it.second }
            if (found != null && found.second > (best?.second ?: Int.MIN_VALUE)) best = found
            // Right title, right singer, right length: no need to ask again.
            if ((best?.second ?: 0) >= 240) break
        }
        return best?.first
    }

    data class Progress(
        val playlistId: Long,
        val name: String,
        val cover: String?,
        val total: Int,
        val done: Int,
        val finished: Boolean,
        val missed: Int,
    )

    class Item(
        val title: String,
        val artist: String,
        val art: String?,
    )

    companion object {
        /** In playlist order, oldest first. */
        val items = MutableStateFlow<List<Item>>(emptyList())
        val progress = MutableStateFlow<Progress?>(null)
        private const val ID = 4711
        /** Watched by the Import screen and the button in Library. */
        val busy = RvxAccount.importing
        var running
            get() = busy.value
            private set(value) {
                busy.value = value
            }
        val status = MutableStateFlow("")

        fun cancel(context: Context) {
            running = false
            status.value = tr("Impor dibatalkan", "Import cancelled")
            // What was already added stays as a playlist.
            progress.value = null
            RvxAccount.changed.value++
            context.stopService(Intent(context, ImportService::class.java))
        }
    }
}
