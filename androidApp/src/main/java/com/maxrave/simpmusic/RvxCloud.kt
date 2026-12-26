package com.maxrave.simpmusic

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.repository.SongRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.datetime.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext

/**
 * Liked songs, play history, streak and settings, kept in one row per account (table "user_data").
 * What this install synced before and no longer has was removed here; everything else is merged.
 */
internal object RvxCloud {
    private const val HISTORY = 300

    // Only these leave the phone. Anything holding a cookie, token, password or API key is not listed.
    private val SETTINGS =
        listOf(
            "quality", "download_quality", "video_download_quality", "video_quality",
            "normalize_volume", "skip_silent", "save_state_of_playback", "save_recent_song",
            "crossfade_enabled", "crossfade_duration", "crossfade_dj_mode", "crossfade_skip_album",
            "lyrics_provider", "lyrics_sources", "lyrics_prefer_word_sync", "lyrics_style", "lyrics_offset_ms", "romanization_languages",
            "translation_language", "sponsor_block_enabled", "endless_queue", "radio_audio_only", "skip_ai_artists",
            "skip_disliked_songs", "pause_when_muted", "resume_long_tracks", "playback_speed", "pitch",
            "equalizer_enabled", "equalizer_type", "equalizer_bands", "equalizer_preamp", "equalizer_autoeq_profile",
            "theme_mode", "theme_color_source", "custom_theme_color", "now_playing_style", "liquid_glass",
            "explicit_content_enabled",
        )

    suspend fun sync(
        context: Context,
        songs: SongRepository,
        token: String,
    ) {
        val state = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
        // A failed read throws here, so nothing is ever overwritten from a half-known cloud copy.
        val rows = JSONArray(RvxSync.request("GET", "/rest/v1/user_data?select=data", token))
        val cloud = if (rows.length() > 0) rows.getJSONObject(0).getJSONObject("data") else JSONObject()

        // History first, so a restored song gets its listening time before anything else creates its row.
        // A cloud entry whose song is gone here although it was synced before was cleared on this phone.
        val knownHistory = state.getStringSet("history", emptySet()).orEmpty()
        val history = LinkedHashMap<String, JSONObject>()
        (songs.getAllSongs(HISTORY).first() + songs.getMostPlayedSongs().first())
            .filter { it.totalPlayTime > 0 }
            .forEach { history[it.videoId] = historyJson(it) }
        cloud.optJSONArray("history")?.objects()?.forEach { json ->
            val id = json.getString("videoId")
            val here = history[id]
            when {
                here != null -> if (json.optLong("playTime") > here.optLong("playTime")) here.put("playTime", json.optLong("playTime"))
                songs.getSongById(id).first() != null -> history[id] = json
                id !in knownHistory -> {
                    songs.insertSong(RvxSync.fromJson(json).copy(totalPlayTime = json.optLong("playTime"))).lastOrNull()
                    runCatching { LocalDateTime.parse(json.getString("at")) }.getOrNull()?.let { songs.updateSongInLibrary(it, id).lastOrNull() }
                    history[id] = json
                }
            }
        }
        val recent = history.values.sortedByDescending { it.optString("at") }.take(HISTORY)

        // Liked songs
        var local = songs.getLikedSongs().first()
        val known = state.getStringSet("liked", emptySet()).orEmpty()
        // Synced before and no longer in the account: unliked on another phone.
        cloud.optJSONArray("liked")?.objects()?.map { it.getString("videoId") }?.toSet()?.let { inAccount ->
            val gone = local.map { it.videoId }.filter { it in known && it !in inAccount }.toSet()
            gone.forEach { songs.updateLikeStatus(it, 0) }
            local = local.filterNot { it.videoId in gone }
        }
        val here = local.map { it.videoId }.toSet()
        // Liked here at the last sync and not any more means it was removed on this phone.
        val restored = cloud.optJSONArray("liked")?.objects().orEmpty().filter { it.getString("videoId").let { id -> id !in here && id !in known } }
        // Oldest first, so the newest like ends up on top again.
        restored.asReversed().forEach { json ->
            songs.insertSong(RvxSync.fromJson(json)).lastOrNull()
            songs.updateLikeStatus(json.getString("videoId"), 1)
        }
        val liked = local.map { RvxSync.toJson(it) } + restored

        // Streak: the larger count of each day
        val days = RvxStreak.days.value.toMutableMap()
        cloud.optJSONObject("streak")?.let { json ->
            json.keys().forEach { day -> days[day.toLong()] = maxOf(days[day.toLong()] ?: 0, json.getInt(day)) }
        }
        RvxStreak.days.value = days
        RvxStreak.save(days)

        // Settings: a phone signing in takes the account's, afterwards this phone's are saved.
        val store = GlobalContext.get().get<DataStore<Preferences>>()
        val saved = cloud.optJSONObject("settings")
        if (saved != null && !state.getBoolean("settings", false)) apply(store, saved)
        val settings = read(store)

        val data =
            JSONObject()
                .put("liked", JSONArray(liked))
                .put("history", JSONArray(recent))
                .put("streak", JSONObject(days.mapKeys { it.key.toString() }))
                .put("settings", settings)
        RvxSync.request(
            "POST",
            "/rest/v1/user_data?on_conflict=id",
            token,
            JSONObject().put("id", RvxSync.userId(token)).put("data", data).toString(),
            mapOf("Prefer" to "resolution=merge-duplicates"),
        )
        state
            .edit()
            .putStringSet("liked", liked.map { it.getString("videoId") }.toSet())
            .putStringSet("history", recent.map { it.getString("videoId") }.toSet())
            .putBoolean("settings", true)
            .apply()
    }

    private fun historyJson(song: SongEntity) = RvxSync.toJson(song).put("playTime", song.totalPlayTime).put("at", song.inLibrary.toString())

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

    private suspend fun read(store: DataStore<Preferences>): JSONObject {
        val json = JSONObject()
        store.data.first().asMap().forEach { (key, value) ->
            if (key.name !in SETTINGS) return@forEach
            val type =
                when (value) {
                    is String -> "s"
                    is Boolean -> "b"
                    is Int -> "i"
                    is Long -> "l"
                    is Float -> "f"
                    else -> return@forEach
                }
            json.put(key.name, JSONObject().put("t", type).put("v", value.toString()))
        }
        return json
    }

    private suspend fun apply(
        store: DataStore<Preferences>,
        json: JSONObject,
    ) {
        store.edit { prefs ->
            json.keys().asSequence().filter { it in SETTINGS }.forEach { name ->
                val entry = json.getJSONObject(name)
                val value = entry.getString("v")
                runCatching {
                    when (entry.getString("t")) {
                        "s" -> prefs[stringPreferencesKey(name)] = value
                        "b" -> prefs[booleanPreferencesKey(name)] = value.toBoolean()
                        "i" -> prefs[intPreferencesKey(name)] = value.toInt()
                        "l" -> prefs[longPreferencesKey(name)] = value.toLong()
                        "f" -> prefs[floatPreferencesKey(name)] = value.toFloat()
                    }
                }
            }
        }
    }
}
