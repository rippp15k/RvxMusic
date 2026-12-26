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

    /** Returns true when something on this phone was changed. */
    suspend fun sync(
        context: Context,
        songs: SongRepository,
        token: String,
    ): Boolean {
        val state = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
        // A failed read throws here, so nothing is ever overwritten from a half-known cloud copy.
        val rows = JSONArray(RvxSync.request("GET", "/rest/v1/user_data?select=data,version", token))
        val row = if (rows.length() > 0) rows.getJSONObject(0) else null
        val cloud = row?.getJSONObject("data") ?: JSONObject()
        val version = row?.getLong("version") ?: 0L
        var changed = false

        // History first, so a restored song gets its listening time before anything else creates its row.
        // A cloud entry whose song is gone here although it was synced before was cleared on this phone.
        val knownHistory = state.getStringSet("history", emptySet()).orEmpty()
        val mine = LinkedHashMap<String, JSONObject>()
        (songs.getAllSongs(HISTORY).first() + songs.getMostPlayedSongs().first())
            .filter { it.totalPlayTime > 0 }
            .forEach { mine[it.videoId] = historyJson(it) }
        val history = LinkedHashMap<String, JSONObject>()
        cloud.optJSONArray("history")?.objects()?.forEach { json ->
            val id = json.getString("videoId")
            val here = mine.remove(id)
            when {
                // The later time and the longer listening win, whichever side they are on.
                here != null -> {
                    if (here.optLong("playTime") > json.optLong("playTime")) json.put("playTime", here.optLong("playTime"))
                    if (here.optString("at") > json.optString("at")) json.put("at", here.optString("at"))
                    history[id] = json
                }
                songs.getSongById(id).first() != null -> history[id] = json
                id !in knownHistory -> {
                    songs.insertSong(RvxSync.fromJson(json).copy(totalPlayTime = json.optLong("playTime"))).lastOrNull()
                    runCatching { LocalDateTime.parse(json.getString("at")) }.getOrNull()?.let { songs.updateSongInLibrary(it, id).lastOrNull() }
                    history[id] = json
                    changed = true
                }
            }
        }
        history.putAll(mine)
        val recent =
            history.values
                .sortedWith(compareByDescending<JSONObject> { it.optString("at") }.thenBy { it.optString("videoId") })
                .take(HISTORY)

        // Liked songs
        var local = songs.getLikedSongs().first()
        val known = state.getStringSet("liked", emptySet()).orEmpty()
        val account = cloud.optJSONArray("liked")?.objects().orEmpty()
        val inAccount = account.map { it.getString("videoId") }.toSet()
        if (cloud.has("liked")) {
            // Synced before and no longer in the account: unliked on another phone.
            val gone = local.map { it.videoId }.filter { it in known && it !in inAccount }.toSet()
            gone.forEach {
                songs.updateLikeStatus(it, 0)
                changed = true
            }
            local = local.filterNot { it.videoId in gone }
        }
        val here = local.map { it.videoId }.toSet()
        // Oldest first, so the newest like ends up on top again.
        account.filter { it.getString("videoId").let { id -> id !in here && id !in known } }.asReversed().forEach { json ->
            songs.insertSong(RvxSync.fromJson(json)).lastOrNull()
            songs.updateLikeStatus(json.getString("videoId"), 1)
            changed = true
        }
        // The account keeps its order; likes it has not seen go on top; unliked here drop out.
        val liked =
            local.filter { it.videoId !in inAccount }.map { RvxSync.toJson(it) } +
                account.filter { it.getString("videoId").let { id -> id in here || id !in known } }

        // Streak: the larger count of each day
        val days = RvxStreak.days.value.toMutableMap()
        cloud.optJSONObject("streak")?.let { json ->
            json.keys().forEach { day -> days[day.toLong()] = maxOf(days[day.toLong()] ?: 0, json.getInt(day)) }
        }
        if (days != RvxStreak.days.value) {
            RvxStreak.days.value = days
            RvxStreak.save(days)
            changed = true
        }

        // Settings: whichever side changed since the last sync wins.
        val store = GlobalContext.get().get<DataStore<Preferences>>()
        val phone = read(store)
        val saved = cloud.optJSONObject("settings") ?: JSONObject()
        val before = JSONObject(state.getString("settingsBase", "{}").orEmpty())

        fun entry(
            json: JSONObject,
            name: String,
        ) = json.optJSONObject(name)?.let { it.getString("t") to it.getString("v") }

        val settings = JSONObject()
        val incoming = JSONObject()
        SETTINGS.forEach { name ->
            val mineValue = entry(phone, name)
            val merged = RvxMerge.value(mineValue, entry(saved, name), entry(before, name)) ?: return@forEach
            val json = JSONObject().put("t", merged.first).put("v", merged.second)
            settings.put(name, json)
            if (merged != mineValue) incoming.put(name, json)
        }
        if (incoming.length() > 0) {
            apply(store, incoming)
            changed = true
        }

        val data =
            JSONObject()
                .put("liked", JSONArray(liked))
                .put("history", JSONArray(recent))
                .put("streak", JSONObject(days.mapKeys { it.key.toString() }))
                .put("settings", settings)
        // Written only when it differs, or two phones would keep waking each other.
        if (canonical(data) != canonical(cloud)) {
            val body = JSONObject().put("p_data", data).put("p_version", version)
            if (RvxSync.request("POST", "/rest/v1/rpc/rvx_save_data", token, body.toString()).trim() != "true") throw RvxSync.Conflict()
        }
        state
            .edit()
            .putStringSet("liked", liked.map { it.getString("videoId") }.toSet())
            .putStringSet("history", recent.map { it.getString("videoId") }.toSet())
            .putString("settingsBase", settings.toString())
            .apply()
        return changed
    }

    /** The same text for the same content, whatever order the keys arrive in. */
    private fun canonical(value: Any?): String =
        when (value) {
            is JSONObject -> value.keys().asSequence().sorted().joinToString(",", "{", "}") { "$it:${canonical(value.get(it))}" }
            is JSONArray -> (0 until value.length()).joinToString(",", "[", "]") { canonical(value.get(it)) }
            else -> JSONObject.quote(value.toString())
        }

    suspend fun settingsHash() = canonical(read(GlobalContext.get().get<DataStore<Preferences>>())).hashCode()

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
