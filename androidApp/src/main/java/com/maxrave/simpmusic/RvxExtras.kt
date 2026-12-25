package com.maxrave.simpmusic

import android.content.Context
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import com.maxrave.domain.RvxGuest
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.SongRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Indonesian text, or English when that language was chosen. */
internal fun tr(
    id: String,
    en: String,
) = if (AppCompatDelegate.getApplicationLocales().toLanguageTags().startsWith("en")) en else id

/** Lyric lines into Indonesian through Google's public translate endpoint. Only the text is sent. */
internal suspend fun translateToIndonesian(lines: List<String>): List<String>? =
    withContext(Dispatchers.IO) {
        RvxTranslate.status.value = tr("Menerjemahkan lirik…", "Translating lyrics…")
        try {
            val result = MutableList(lines.size) { "" }
            val real = lines.indices.filter { lines[it].any(Char::isLetter) }
            for (chunk in real.chunked(30)) {
                val text = chunk.map { lines[it].replace('\n', ' ') }
                var (translated, source) = requestTranslation(text.joinToString("\n"))
                // Indonesian and Malay are left alone. Detection is per chunk, so one such chunk does not stop the rest.
                if (source == "id" || source == "ms") continue
                var parts = translated.trimEnd('\n').split("\n")
                // The endpoint now and then merges lines; asking one at a time keeps them aligned.
                if (parts.size != text.size) parts = text.map { requestTranslation(it).first.replace('\n', ' ') }
                chunk.forEachIndexed { i, index ->
                    val line = parts[i].trim()
                    if (!line.equals(lines[index].trim(), ignoreCase = true)) result[index] = line
                }
            }
            if (result.all { it.isBlank() }) {
                RvxTranslate.status.value = null
                null
            } else {
                RvxTranslate.status.value = null
                result
            }
        } catch (e: CancellationException) {
            RvxTranslate.status.value = null
            throw e
        } catch (e: Exception) {
            Log.w("RvxTranslate", "failed: ${e.message}")
            RvxTranslate.status.value = tr("Terjemahan gagal", "Translation failed") + " (${e.message?.take(60)})"
            null
        }
    }

/** The translated text and the language Google heard it in. */
private fun requestTranslation(text: String): Pair<String, String> {
    val http =
        URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=id&dt=t")
            .openConnection() as HttpURLConnection
    http.requestMethod = "POST"
    http.connectTimeout = 10_000
    http.readTimeout = 15_000
    http.doOutput = true
    http.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
    http.outputStream.use { it.write(("q=" + URLEncoder.encode(text, "UTF-8")).toByteArray()) }
    check(http.responseCode == 200) { "HTTP ${http.responseCode}" }
    val json = JSONArray(http.inputStream.bufferedReader().use { it.readText() })
    val parts = json.getJSONArray(0)
    return (0 until parts.length()).joinToString("") { parts.getJSONArray(it).getString(0) } to json.optString(2)
}

/** Names allowed from the guest cookie service. Anything tied to an account is left out. */
private val GUEST_NAMES = setOf("YSC", "GPS", "VISITOR_INFO1_LIVE", "VISITOR_PRIVACY_METADATA", "PREF", "SOCS", "CONSENT")

/** Asks the guest cookie service once per start; does nothing when the build has no address for it. */
internal fun loadGuestCookie() {
    val address = BuildConfig.RVX_COOKIE_URL
    if (!address.startsWith("https://")) return
    Thread {
        runCatching {
            val http = URL(address).openConnection() as HttpURLConnection
            http.connectTimeout = 10_000
            http.readTimeout = 10_000
            val cookie = JSONObject(http.inputStream.bufferedReader().use { it.readText() }).getString("cookie")
            RvxGuest.cookie =
                cookie
                    .split(";")
                    .map { it.trim() }
                    .filter { it.substringBefore('=') in GUEST_NAMES && '=' in it && it.none { c -> c < ' ' } }
                    .joinToString("; ")
                    .ifBlank { null }
        }.onFailure { Log.w("RvxGuest", "no guest cookie: ${it.message}") }
    }.start()
}

/** Gives older playlists without a cover the artwork of their first song. */
internal suspend fun fillPlaylistCovers(context: Context) {
    runCatching {
        val koin = GlobalContext.get()
        val playlists = koin.get<LocalPlaylistRepository>()
        val songs = koin.get<SongRepository>()
        val prefs = context.getSharedPreferences("covers", Context.MODE_PRIVATE)
        if (prefs.getBoolean("done", false)) return
        for (playlist in playlists.getAllLocalPlaylists().first()) {
            val first = playlist.tracks?.firstOrNull()
            if (playlist.thumbnail != null || first == null) continue
            val art = songs.getSongsByListVideoId(listOf(first)).first().firstOrNull()?.thumbnails ?: continue
            playlists.updateThumbnailLocalPlaylist(playlist.id, art, "").first { it !is com.maxrave.domain.utils.LocalResource.Loading }
        }
        prefs.edit().putBoolean("done", true).apply()
    }.onFailure { Log.w("RvxCovers", "failed: ${it.message}") }
}
