package com.maxrave.simpmusic

import android.app.Activity
import android.graphics.Bitmap
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import android.text.TextWatcher
import android.text.Editable
import android.net.Uri
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

/** Paste a playlist link, then watch the new playlist fill up one song at a time. */
class ImportActivity : Activity() {
    private val scope = MainScope()
    private var shown = 0
    private var resumed = false
    private var startedHere = false

    private fun px(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(
        color: String,
        radius: Int,
    ) = GradientDrawable().apply {
        setColor(Color.parseColor(color))
        cornerRadius = px(radius).toFloat()
    }

    private fun label(
        value: String,
        size: Float,
        color: String,
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(Color.parseColor(color))
    }

    private fun spaced(
        top: Int,
        height: Int = WRAP_CONTENT,
    ) = LinearLayout.LayoutParams(MATCH_PARENT, height).apply { topMargin = px(top) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val input =
            EditText(this).apply {
                hint = tr("Tempel link playlist", "Paste a playlist link")
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                setSingleLine()
                textSize = 16f
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                background = rounded("#1E1E21", 14)
                setPadding(px(16), px(15), px(16), px(15))
            }
        // A button that sinks when pressed, and spins while the import runs.
        val spinner =
            ProgressBar(this).apply {
                indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
                visibility = View.GONE
            }
        val caption =
            label("", 16f, "#FFFFFF").apply { typeface = Typeface.DEFAULT_BOLD }
        val button =
            LinearLayout(this).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                addView(spinner, LinearLayout.LayoutParams(px(20), px(20)).apply { marginEnd = px(10) })
                addView(caption)
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN ->
                            view
                                .animate()
                                .scaleX(0.95f)
                                .scaleY(0.95f)
                                .setDuration(90)
                                .start()
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            view
                                .animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setInterpolator(OvershootInterpolator(3f))
                                .setDuration(220)
                                .start()
                    }
                    // The click and ripple still happen as usual.
                    false
                }
            }
        val cancel =
            label(tr("Batalkan", "Cancel"), 15f, "#B8B8BE").apply {
                gravity = Gravity.CENTER
                setPadding(0, px(12), 0, px(12))
                visibility = View.GONE
            }
        val status = label("", 14f, "#B8B8BE")

        // Under the button: whose link was pasted, with that service's own site icon.
        val sourceIcon = ImageView(this)
        val sourceText = label("", 13f, "#B8B8BE")
        val source =
            LinearLayout(this).apply {
                gravity = Gravity.CENTER
                visibility = View.GONE
                addView(sourceIcon, LinearLayout.LayoutParams(px(16), px(16)).apply { marginEnd = px(7) })
                addView(sourceText)
            }
        var shownSource: String? = null

        fun showSource(link: String) {
            val found = sourceOf(link)
            if (found?.second == shownSource) return
            shownSource = found?.second
            source.visibility = if (found == null) View.GONE else View.VISIBLE
            if (found == null) return
            val (name, domain) = found
            sourceText.text = tr("Link dari $name", "Link from $name")
            sourceIcon.setImageDrawable(null)
            loadImage(sourceIcon, "https://www.google.com/s2/favicons?sz=64&domain=$domain")
            source.alpha = 0f
            source.translationY = -px(6).toFloat()
            source.animate().alpha(1f).translationY(0f).setDuration(220).start()
        }
        input.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

                override fun afterTextChanged(s: Editable?) = showSource(s?.toString().orEmpty())
            },
        )

        // Once the playlist exists the screen becomes that playlist, and songs drop in one by one.
        val title = label("", 22f, "#FFFFFF").apply { typeface = Typeface.DEFAULT_BOLD; maxLines = 2 }
        val count = label("", 13f, "#B8B8BE")
        val bar =
            ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 1000
                progressTintList = ColorStateList.valueOf(Color.parseColor("#FA2D48"))
                progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3A3E"))
            }
        val artwork =
            ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = rounded("#2A2A2E", 12)
                clipToOutline = true
            }
        val header =
            LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                visibility = View.GONE
                addView(artwork, LinearLayout.LayoutParams(px(88), px(88)))
                addView(
                    LinearLayout(this@ImportActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(px(16), 0, 0, 0)
                        addView(title)
                        addView(count, spaced(4))
                        addView(bar, spaced(8, px(6)))
                    },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f),
                )
            }
        val open =
            label(tr("Buka playlist", "Open playlist"), 16f, "#FFFFFF").apply {
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                isClickable = true
                background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), rounded("#FA2D48", 26), null)
                visibility = View.GONE
                setOnClickListener { openPlaylist() }
            }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }

        fun showRunning(running: Boolean) {
            spinner.visibility = if (running) View.VISIBLE else View.GONE
            caption.text = if (running) tr("Sedang mengimpor…", "Importing…") else tr("Impor", "Import")
            button.background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), rounded(if (running) "#8F1D2E" else "#FA2D48", 26), null)
            button.isEnabled = !running
            input.isEnabled = !running
            cancel.visibility = if (running) View.VISIBLE else View.GONE
        }

        button.setOnClickListener {
            val link = input.text.toString().trim()
            if (!link.startsWith("https://")) {
                status.text = tr("Tempel link playlist yang diawali https://", "Paste a playlist link that starts with https://")
                return@setOnClickListener
            }
            button.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            // Shown at once; the service takes a moment to start.
            showRunning(true)
            list.removeAllViews()
            shown = 0
            startedHere = true
            startForegroundService(Intent(this, ImportService::class.java).putExtra("link", link))
        }
        cancel.setOnClickListener {
            ImportService.cancel(this)
            showRunning(false)
        }

        val column =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(20), px(24), px(20), px(12))
                addView(label(tr("Impor playlist", "Import playlist"), 30f, "#FFFFFF").apply { typeface = Typeface.DEFAULT_BOLD })
                addView(label("Spotify · Apple Music · YouTube Music · SoundCloud · Yandex", 13f, "#B8B8BE"), spaced(6))
                addView(input, spaced(20))
                addView(button, spaced(12, px(52)))
                addView(source, spaced(10))
                addView(header, spaced(14))
                addView(open, spaced(12, px(48)))
                addView(cancel, spaced(2))
                addView(status, spaced(10))
                addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            }
        // The insets go on an outer frame, so they do not replace the column's own padding.
        setContentView(
            FrameLayout(this).apply {
                fitsSystemWindows = true
                setBackgroundColor(Color.parseColor("#0B0B0C"))
                addView(column, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            },
        )

        scope.launch { ImportService.status.collect { status.text = it } }
        scope.launch { ImportService.busy.collect { showRunning(it) } }
        var shownCover: String? = null
        scope.launch {
            ImportService.progress.collect { progress ->
                header.visibility = if (progress == null) View.GONE else View.VISIBLE
                // The form makes room for the playlist.
                val form = if (progress == null) View.VISIBLE else View.GONE
                input.visibility = form
                button.visibility = if (progress == null || !progress.finished) View.VISIBLE else View.GONE
                if (progress == null) {
                    open.visibility = View.GONE
                    return@collect
                }
                title.text = progress.name
                count.text = tr("${progress.done} dari ${progress.total} lagu", "${progress.done} of ${progress.total} songs")
                bar.setProgress(progress.done * 1000 / progress.total.coerceAtLeast(1), true)
                if (progress.cover != shownCover) {
                    shownCover = progress.cover
                    progress.cover?.let { loadImage(artwork, it) }
                }
                open.visibility = if (progress.finished) View.VISIBLE else View.GONE
                if (progress.finished) source.visibility = View.GONE
            }
        }
        // An import that already ended and was seen does not come back.
        if (!ImportService.running && ImportService.progress.value?.finished == true) {
            ImportService.progress.value = null
            ImportService.items.value = emptyList()
            ImportService.status.value = ""
        }
        // Songs that were already in when the screen opens are shown at once; new ones drop in one by one.
        ImportService.items.value.forEach { list.addView(songRow(it)) }
        shown = ImportService.items.value.size
        startedHere = ImportService.running
        scope.launch {
            while (isActive) {
                val items = ImportService.items.value
                if (shown < items.size) {
                    val row = songRow(items[shown])
                    list.addView(row)
                    shown++
                    row.alpha = 0f
                    row.translationY = px(20).toFloat()
                    row.animate().alpha(1f).translationY(0f).setDuration(240).start()
                    scroll.post { scroll.smoothScrollTo(0, list.height) }
                    // Faster when many are waiting, so a long playlist does not take forever to draw.
                    delay(if (items.size - shown > 25) 35L else 110L)
                } else {
                    val progress = ImportService.progress.value
                    // Everything is in and on screen: go to the playlist, unless there is a list of misses to read.
                    if (startedHere && resumed && progress != null && progress.finished && progress.missed == 0) {
                        startedHere = false
                        delay(900)
                        if (resumed) openPlaylist()
                    }
                    delay(150)
                }
            }
        }
    }

    private fun openPlaylist() {
        val id = ImportService.progress.value?.playlistId ?: return
        // Cleared, so that the next visit starts with an empty form.
        ImportService.progress.value = null
        ImportService.items.value = emptyList()
        ImportService.status.value = ""
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(Uri.parse("simpmusic://library?playlist=$id"))
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    /** The service's name and site, or null for a link from somewhere else. */
    private fun sourceOf(link: String): Pair<String, String>? {
        val host = Uri.parse(link.trim()).host?.lowercase() ?: return null
        fun on(domain: String) = host == domain || host.endsWith(".$domain")
        return when {
            on("spotify.com") || on("spotify.link") -> "Spotify" to "open.spotify.com"
            on("music.apple.com") -> "Apple Music" to "music.apple.com"
            on("youtube.com") || on("youtu.be") -> "YouTube Music" to "music.youtube.com"
            on("soundcloud.com") -> "SoundCloud" to "soundcloud.com"
            host.startsWith("music.yandex.") -> "Yandex Music" to "music.yandex.ru"
            else -> null
        }
    }

    private fun loadImage(
        view: ImageView,
        url: String,
    ) {
        view.tag = url
        scope.launch {
            val bitmap =
                withContext(Dispatchers.IO) {
                    runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()
                }
            if (view.tag == url) bitmap?.let(view::setImageBitmap)
        }
    }

    private fun songRow(item: ImportService.Item): View {
        val cover =
            ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = rounded("#2A2A2E", 8)
                clipToOutline = true
            }
        item.art?.let { url ->
            scope.launch {
                val bitmap =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            URL(url).openStream().use {
                                // Small and 16 bit: a long playlist keeps hundreds of these.
                                BitmapFactory.decodeStream(
                                    it,
                                    null,
                                    BitmapFactory.Options().apply {
                                        inSampleSize = 4
                                        inPreferredConfig = Bitmap.Config.RGB_565
                                    },
                                )
                            }
                        }.getOrNull()
                    }
                bitmap?.let(cover::setImageBitmap)
            }
        }

        fun line(
            value: String,
            size: Float,
            color: String,
        ) = label(value, size, color).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(8), 0, px(8))
            addView(cover, LinearLayout.LayoutParams(px(52), px(52)))
            addView(
                LinearLayout(this@ImportActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(px(14), 0, 0, 0)
                    addView(line(item.title, 16f, "#FFFFFF"))
                    addView(line(item.artist, 13f, "#B8B8BE"))
                },
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f),
            )
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
