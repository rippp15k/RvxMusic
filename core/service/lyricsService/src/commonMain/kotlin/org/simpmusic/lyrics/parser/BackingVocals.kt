package org.simpmusic.lyrics.parser

private val BACKING = Regex("""<span\s[^>]*ttm:role="x-bg"[^>]*>""")
private val SPAN_TAG = Regex("""<span[\s>][^>]*>|</span>""")

/**
 * A TTML line keeps its backing vocals inside a wrapper span. The wrapper is taken off and the words
 * put in brackets, so they are shown, and shown as backing vocals.
 */
internal fun bracketBackingVocals(line: String): String {
    var text = line
    while (true) {
        val open = BACKING.find(text) ?: return text
        var depth = 1
        var close: MatchResult? = null
        for (tag in SPAN_TAG.findAll(text, open.range.last + 1)) {
            if (tag.value == "</span>") depth-- else if (!tag.value.endsWith("/>")) depth++
            if (depth == 0) {
                close = tag
                break
            }
        }
        val end = close ?: return text
        var inner = text.substring(open.range.last + 1, end.range.first)
        if ('(' !in inner) {
            // Just inside the first and last timed words, or around the plain text.
            val first = inner.indexOf('>')
            val last = inner.lastIndexOf("</span>")
            inner =
                if (first >= 0 && last > first) {
                    inner.substring(0, first + 1) + "(" + inner.substring(first + 1, last) + ")" + inner.substring(last)
                } else {
                    "($inner)"
                }
        }
        // The space keeps them from being glued onto the last word of the line.
        val before = text.substring(0, open.range.first)
        val gap = if (before.isEmpty() || before.last().isWhitespace()) "" else " "
        text = before + gap + inner + text.substring(end.range.last + 1)
    }
}
