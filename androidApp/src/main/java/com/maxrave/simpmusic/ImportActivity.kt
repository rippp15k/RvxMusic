package com.maxrave.simpmusic

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Imports a public playlist link: the server lists its songs, each is matched by search here. */
class ImportActivity : Activity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        fun px(value: Int) = (value * dp).toInt()

        fun rounded(color: String) =
            GradientDrawable().apply {
                setColor(Color.parseColor(color))
                cornerRadius = 14 * dp
            }

        fun label(value: String, size: Float, color: String) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(Color.parseColor(color))
                setPadding(0, 0, 0, px(16))
            }

        val input =
            EditText(this).apply {
                hint = "https://open.spotify.com/playlist/…"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                background = rounded("#1E1E21")
                setPadding(px(16), px(14), px(16), px(14))
            }
        val status = label("", 14f, "#B8B8BE")
        val button =
            Button(this).apply {
                text = "Impor"
                isAllCaps = false
                textSize = 16f
                setTextColor(Color.WHITE)
                background = rounded("#FA2D48")
                minHeight = px(52)
            }
        button.setOnClickListener {
            val link = input.text.toString().trim()
            if (!link.startsWith("https://")) {
                status.text = "Tempel link playlist yang diawali https://"
                return@setOnClickListener
            }
            startForegroundService(Intent(this, ImportService::class.java).putExtra("link", link))
        }
        scope.launch {
            ImportService.status.collect {
                status.text = if (ImportService.running) "$it\nBoleh ditutup, impor tetap jalan." else it
                button.isEnabled = !ImportService.running
                button.alpha = if (ImportService.running) 0.5f else 1f
            }
        }

        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                fitsSystemWindows = true
                setBackgroundColor(Color.parseColor("#0B0B0C"))
                setPadding(px(24), 0, px(24), 0)
                addView(label("Impor playlist", 28f, "#FFFFFF"))
                addView(label("Spotify, Apple Music, YouTube Music, SoundCloud, atau Yandex. Playlist harus publik.", 14f, "#B8B8BE"))
                addView(input, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = px(16) })
                addView(status)
                addView(button, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            },
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
