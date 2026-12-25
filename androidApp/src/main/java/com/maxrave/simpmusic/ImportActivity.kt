package com.maxrave.simpmusic

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

/** Paste a playlist link and watch the songs drop in, newest on top. */
class ImportActivity : Activity() {
    private val scope = MainScope()
    private val rows = HashMap<ImportService.Item, View>()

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
        val button =
            Button(this).apply {
                isAllCaps = false
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                stateListAnimator = null
            }
        val status = label("", 14f, "#B8B8BE")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        button.setOnClickListener {
            if (ImportService.running) {
                ImportService.cancel(this)
                button.text = tr("Impor", "Import")
                button.background = rounded("#FA2D48", 26)
                return@setOnClickListener
            }
            val link = input.text.toString().trim()
            if (!link.startsWith("https://")) {
                status.text = tr("Tempel link playlist yang diawali https://", "Paste a playlist link that starts with https://")
                return@setOnClickListener
            }
            list.removeAllViews()
            rows.clear()
            startForegroundService(Intent(this, ImportService::class.java).putExtra("link", link))
        }

        fun refreshButton(running: Boolean) {
            button.text = if (running) tr("Batalkan", "Cancel") else tr("Impor", "Import")
            button.background = rounded(if (running) "#2A2A2E" else "#FA2D48", 26)
        }
        refreshButton(ImportService.running)

        val column =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(20), px(24), px(20), px(12))
                addView(label(tr("Impor playlist", "Import playlist"), 30f, "#FFFFFF").apply { typeface = Typeface.DEFAULT_BOLD })
                addView(label("Spotify · Apple Music · YouTube Music · SoundCloud · Yandex", 13f, "#B8B8BE"), spaced(6))
                addView(input, spaced(20))
                addView(button, spaced(12, px(52)))
                addView(status, spaced(14))
                addView(ScrollView(this@ImportActivity).apply { addView(list) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            }
        // The insets go on an outer frame, so they do not replace the column's own padding.
        setContentView(
            FrameLayout(this).apply {
                fitsSystemWindows = true
                setBackgroundColor(Color.parseColor("#0B0B0C"))
                addView(column, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            },
        )

        scope.launch {
            ImportService.status.collect {
                status.text = it
                // "running" flips just before or after the status does.
                button.post { refreshButton(ImportService.running) }
            }
        }
        scope.launch {
            ImportService.items.collect { items ->
                refreshButton(ImportService.running)
                // Oldest first, so that each new one is inserted above and slides down into place.
                items.asReversed().filter { it !in rows }.forEach { item ->
                    val row = songRow(item)
                    rows[item] = row
                    list.addView(row, 0)
                    row.alpha = 0f
                    row.translationY = -px(24).toFloat()
                    row.animate().alpha(1f).translationY(0f).setDuration(260).start()
                }
            }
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
                                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })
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
