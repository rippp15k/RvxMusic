package com.maxrave.simpmusic

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.SearchRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import kotlin.math.abs

/** Imports a public playlist link: the server lists its songs, each is matched by search here. */
class ImportActivity : Activity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        fun px(value: Int) = (value * dp).toInt()

        fun rounded(color: String) =
            GradientDrawable().apply {
                setColor(Color.parseColor(color))
                cornerRadius = 14 * dp
            }

        fun label(value: String, size: Float, color: String) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(Color.parseColor(color))
                setPadding(0, 0, 0, px(16))
            }

        val input =
            EditText(this).apply {
                hint = "https://open.spotify.com/playlist/…"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                background = rounded("#1E1E21")
                setPadding(px(16), px(14), px(16), px(14))
            }
        val status = label("", 14f, "#B8B8BE")
        val button =
            Button(this).apply {
                text = "Impor"
                isAllCaps = false
                textSize = 16f
                setTextColor(Color.WHITE)
                background = rounded("#FA2D48")
                minHeight = px(52)
            }
        button.setOnClickListener {
            val link = input.text.toString().trim()
            if (!link.startsWith("https://")) {
                status.text = "Tempel link playlist yang diawali https://"
                return@setOnClickListener
            }
            button.isEnabled = false
            button.alpha = 0.5f
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            status.text = "Membaca playlist…"
            scope.launch {
                runCatching { import(link) { status.text = it } }
                    .onSuccess { status.text = it }
                    .onFailure { status.text = it.message ?: "Impor gagal, coba lagi" }
                button.isEnabled = true
                button.alpha = 1f
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                fitsSystemWindows = true
                setBackgroundColor(Color.parseColor("#0B0B0C"))
                setPadding(px(24), 0, px(24), 0)
                addView(label("Impor playlist", 28f, "#FFFFFF"))
                addView(label("Spotify, Apple Music, YouTube Music, SoundCloud, atau Yandex. Playlist harus publik.", 14f, "#B8B8BE"))
                addView(input, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = px(16) })
                addView(status)
                addView(button, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            },
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun import(
        link: String,
        progress: (String) -> Unit,
    ): String {
        val response =
            withContext(Dispatchers.IO) {
                val token =
                    runCatching { RvxSync.accessToken(applicationContext) }
                        .getOrElse { error("Login Google dulu untuk mengimpor") }
                JSONObject(
                    RvxSync.request("POST", "/functions/v1/import-playlist", token, JSONObject().put("url", link).toString()),
                )
            }
        val tracks = response.getJSONArray("tracks")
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
        for (i in 0 until tracks.length()) {
            val track = tracks.getJSONObject(i)
            progress("Mencocokkan lagu ${i + 1} dari ${tracks.length()}…")
            val seconds = (track.optLong("ms") / 1000).toInt()
            val found =
                search
                    .getSearchDataSong("${track.optString("title")} ${track.optString("artist")}")
                    .lastOrNull()
                    ?.data
                    .orEmpty()
            // Prefer a result of about the same length, to avoid remixes and extended cuts.
            val match =
                found.take(5).firstOrNull { abs((it.durationSeconds ?: 0) - seconds) <= 7 }
                    ?: found.firstOrNull()
                    ?: continue
            val song = match.toTrack().toSongEntity()
            songs.insertSong(song).lastOrNull()
            playlists.addTrackToLocalPlaylist(id, song, "", "", "").lastOrNull()
            added++
        }
        return "Selesai: $added dari ${tracks.length()} lagu masuk ke “$name”."
    }
}
