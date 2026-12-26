package com.maxrave.simpmusic

/**
 * The pure rules behind the word-by-word lyrics: an estimate for sources that only time whole lines,
 * and the check that two sources are timing the same recording.
 */
object RvxLyricTiming {
    private val MARKER = Regex("<\\d{2}:\\d{2}\\.\\d{2,3}>")

    /**
     * [text] with a time on every word, shared out by word length. The line is taken to be sung at a
     * steady pace and to end by [nextStartMs], so this is close but not exact.
     */
    fun estimate(
        text: String,
        startMs: Long,
        endMs: Long,
        nextStartMs: Long?,
    ): String {
        val spaced = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        // Chinese and Japanese have no spaces; they sweep one character at a time.
        val words = spaced.flatMap { word -> if (word.any(::unspaced)) word.map(Char::toString) else listOf(word) }
        if (words.isEmpty()) return stamp(startMs) + text
        val letters = words.sumOf { it.length + 1 }
        // A long pause after the line is silence, not slow singing.
        val sung = 400L + letters * 90L
        val room =
            listOfNotNull(nextStartMs?.minus(startMs), (endMs - startMs).takeIf { it > 0 })
                .filter { it > 0 }
                .minOrNull()
        // Better a touch early than trailing the singer.
        val length = if (room == null) sung else minOf(room * 85 / 100, sung * 6 / 5)
        var before = 0
        val out = StringBuilder()
        words.forEachIndexed { index, word ->
            if (index > 0 && !(unspaced(word.first()) && unspaced(words[index - 1].last()))) out.append(' ')
            out.append(stamp(startMs + length * before / letters)).append(word)
            before += word.length + 1
        }
        return out.toString()
    }

    /** Lines as (start time, text). True when most of [ours] is in [theirs] with the same words at nearly the same time. */
    fun sameRecording(
        ours: List<Pair<Long, String>>,
        theirs: List<Pair<Long, String>>,
    ): Boolean {
        fun words(text: String) =
            text
                .replace(MARKER, " ")
                .lowercase()
                .split(Regex("[^\\p{L}\\p{N}']+"))
                .filter { it.isNotEmpty() }
                .toSet()
        val other = theirs.map { it.first to words(it.second) }.filter { it.second.isNotEmpty() }
        val mine = ours.map { it.first to words(it.second) }.filter { it.second.isNotEmpty() }
        if (mine.isEmpty() || other.isEmpty()) return false
        val matched =
            mine.count { (start, set) ->
                other.any { (at, there) ->
                    kotlin.math.abs(at - start) <= 1500 && set.count { it in there } * 2 >= set.size
                }
            }
        return matched * 10 >= mine.size * 7
    }

    private fun unspaced(c: Char) = c in '\u3040'..'\u30ff' || c in '\u4e00'..'\u9fff'

    private fun stamp(ms: Long): String {
        val centis = ms / 10
        fun two(value: Long) = value.toString().padStart(2, '0')
        return "<${two(centis / 6000)}:${two(centis / 100 % 60)}.${two(centis % 100)}>"
    }
}
