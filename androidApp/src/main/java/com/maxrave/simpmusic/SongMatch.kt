package com.maxrave.simpmusic

import java.text.Normalizer
import kotlin.math.abs

/** Decides whether a search result really is the song an imported playlist asked for. */
internal object SongMatch {
    private val extras = Regex("\\(.*?\\)|\\[.*?]|\\bfeat\\b.*|\\bft\\..*| - .*remaster.*")
    private val between = Regex("[,;&/]|\\bfeat\\.?\\b|\\bft\\.|\\sx\\s|\\sand\\s|\\sdan\\s")

    // Another take on the song is not the song, unless the playlist asked for that take.
    private val versions =
        listOf("cover", "karaoke", "instrumental", "remix", "live", "sped up", "slowed", "reverb", "nightcore", "acoustic", "akustik", "8d", "tribute", "piano version")

    private fun plain(value: String) =
        Normalizer
            .normalize(value.lowercase(), Normalizer.Form.NFKD)
            .replace(Regex("\\p{M}+"), "")

    private fun words(value: String) =
        plain(value)
            .replace(extras, " ")
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotEmpty() }
            .toSet()

    private fun names(value: String) =
        plain(value)
            .replace(" - topic", "")
            .split(between)
            .map { it.filter(Char::isLetterOrDigit) }
            .filter { it.isNotEmpty() }

    private fun latin(value: String) = value.any { it in 'a'..'z' || it in 'A'..'Z' }

    /**
     * Higher is better; null when the result must not be taken. The singer has to agree: a right
     * title and length by someone else is a cover, which is worse than leaving the song out.
     */
    fun score(
        title: String,
        artist: String,
        seconds: Int,
        foundTitle: String,
        foundArtists: List<String>,
        foundSeconds: Int,
    ): Int? {
        val wanted = words(title)
        val found = words(foundTitle)
        val shared = if (wanted.isEmpty()) 0 else wanted.intersect(found).size * 100 / wanted.size
        if (shared < 60) return null

        val asked = plain("$title $artist")
        val got = plain(foundTitle)
        if (versions.any { Regex("\\b$it\\b").containsMatchIn(got) && !Regex("\\b$it\\b").containsMatchIn(asked) }) return null

        val gap = if (seconds > 0 && foundSeconds > 0) abs(foundSeconds - seconds) else 30
        val singers = names(artist)
        val others = foundArtists.flatMap { names(it) }
        val same =
            singers.any { a ->
                others.any { b -> a == b || (minOf(a.length, b.length) >= 4 && (a in b || b in a)) }
            }
        if (singers.isNotEmpty() && !same) {
            // A name written in another script cannot be compared; then only an exact title and length will do.
            val otherScript = latin(artist) != latin(foundArtists.joinToString())
            if (!otherScript || shared < 100 || gap > 2) return null
        }
        val exact = if (wanted == found) 20 else 0
        return shared + exact + (if (same) 100 else 0) + if (gap <= 3) 40 else if (gap <= 10) 20 else if (gap <= 30) 0 else -40
    }
}
