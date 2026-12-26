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
            val text = real.map { lines[it].replace('\n', ' ') }
            // Google first; when it refuses (429 is its "too many requests"), MyMemory is asked instead
            // and Google is left alone for a while.
            var parts: List<String>? = null
            if (System.currentTimeMillis() >= googleBlockedUntil) {
                parts =
                    runCatching { text.chunked(30).flatMap { google(it) } }
                        .onFailure {
                            Log.w("RvxTranslate", "google: ${it.message}")
                            if (it.message == "HTTP 429") googleBlockedUntil = System.currentTimeMillis() + 10 * 60_000L
                        }.getOrNull()
            }
            (parts ?: myMemory(text)).forEachIndexed { i, translated ->
                val line = translated.trim()
                val index = real[i]
                if (!line.equals(lines[index].trim(), ignoreCase = true)) result[index] = line
            }
            if (result.all { it.isBlank() }) {
                RvxTranslate.status.value = tr("Lirik ini sudah bahasa Indonesia", "These lyrics are already Indonesian")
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

private var googleBlockedUntil = 0L

/** One line back for each line given; Indonesian and Malay come back unchanged. */
private fun google(lines: List<String>): List<String> {
    val (translated, source) = requestTranslation(lines.joinToString("\n"))
    if (source == "id" || source == "ms") return lines
    val parts = translated.trimEnd('\n').split("\n")
    if (parts.size == lines.size) return parts
    // Lines got merged: halving costs far fewer requests than asking line by line.
    if (lines.size == 1) return listOf(translated.replace('\n', ' '))
    val half = lines.size / 2
    return google(lines.take(half)) + google(lines.drop(half))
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
    // The default Android agent is the first to be rate limited.
    http.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
    http.outputStream.use { it.write(("q=" + URLEncoder.encode(text, "UTF-8")).toByteArray()) }
    check(http.responseCode == 200) { "HTTP ${http.responseCode}" }
    val json = JSONArray(http.inputStream.bufferedReader().use { it.readText() })
    val parts = json.getJSONArray(0)
    return (0 until parts.length()).joinToString("") { parts.getJSONArray(it).getString(0) } to json.optString(2)
}

/** English to Indonesian through MyMemory: free, at most 500 bytes a request and a small daily allowance. */
private fun myMemory(lines: List<String>): List<String> {
    val groups = mutableListOf<MutableList<String>>()
    var size = 0
    for (line in lines) {
        val bytes = line.toByteArray().size + 1
        if (groups.isEmpty() || size + bytes > 450) {
            groups.add(mutableListOf())
            size = 0
        }
        groups.last().add(line)
        size += bytes
    }
    return groups.flatMap { group ->
        val parts = askMyMemory(group.joinToString("\n")).split("\n")
        if (parts.size == group.size) parts else group.map { askMyMemory(it) }
    }
}

private fun askMyMemory(text: String): String {
    val http =
        URL("https://api.mymemory.translated.net/get?langpair=en%7Cid&q=" + URLEncoder.encode(text.take(450), "UTF-8"))
            .openConnection() as HttpURLConnection
    http.connectTimeout = 10_000
    http.readTimeout = 15_000
    check(http.responseCode == 200) { "MyMemory HTTP ${http.responseCode}" }
    val json = JSONObject(http.inputStream.bufferedReader().use { it.readText() })
    check(json.optInt("responseStatus") == 200) { "MyMemory ${json.optString("responseStatus")}" }
    return json.getJSONObject("responseData").getString("translatedText")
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
