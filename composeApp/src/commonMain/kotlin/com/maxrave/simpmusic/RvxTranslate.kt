package com.maxrave.simpmusic

/** Machine translation of lyric lines into Indonesian. The platform app fills it in. */
object RvxTranslate {
    /** Same number of lines back, or null when the text is not English or the request failed. */
    var translate: (suspend (List<String>) -> List<String>?)? = null
}
