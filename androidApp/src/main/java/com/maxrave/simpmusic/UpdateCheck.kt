package com.maxrave.simpmusic

import android.app.Activity
import android.app.Dialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val LATEST = "https://api.github.com/repos/rippp15k/RvxMusic/releases/latest"
private const val APK = "https://github.com/rippp15k/RvxMusic/releases/latest/download/RvxMusic-universal.apk"
private const val CHANGELOG = "https://raw.githubusercontent.com/rippp15k/RvxMusic/main/CHANGELOG.md"
private const val CHANGELOG_PAGE = "https://github.com/rippp15k/RvxMusic/blob/main/CHANGELOG.md"
private const val ACTION = "com.rvx.music.INSTALL_STATUS"
private const val RED = "#FA2D48"

/** Offers a newer "build-N" release and installs it from inside the app. */
fun Activity.checkRvxUpdate() {
    if (BuildConfig.RVX_BUILD <= 0) return
    Thread {
        val latest =
            runCatching {
                val body = open(LATEST).inputStream.bufferedReader().use { it.readText() }
                JSONObject(body).getString("tag_name").removePrefix("build-").toInt()
            }.getOrNull() ?: return@Thread
        if (latest <= BuildConfig.RVX_BUILD) return@Thread
        // Entries of the newest section, shown as plain bullets.
        val notes =
            runCatching {
                open(CHANGELOG)
                    .inputStream
                    .bufferedReader()
                    .use { it.readText() }
                    .substringAfter("\n## ")
                    .substringBefore("\n## ")
                    .lines()
                    .filter { it.startsWith("- ") }
                    .joinToString("\n") { "•  " + it.removePrefix("- ") }
            }.getOrDefault("")
        runOnUiThread { if (!isFinishing && !isDestroyed) showUpdate(latest, notes) }
    }.start()
}

private fun open(url: String) =
    (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
    }

private fun Activity.showUpdate(
    build: Int,
    notes: String,
) {
    val dp = resources.displayMetrics.density
    fun px(value: Int) = (value * dp).toInt()

    fun rounded(color: String, radius: Int) =
        GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = radius * dp
        }

    fun label(value: String, size: Float, color: String) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.parseColor(color))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(8))
        }

    val dialog = Dialog(this)
    val version = "${BuildConfig.VERSION_NAME.substringBeforeLast('.')}.$build"
    val status = label(tr("Versi", "Version") + " ${BuildConfig.VERSION_NAME}  →  $version", 14f, "#B8B8BE")
    val changes =
        label(notes.ifBlank { tr("Catatan perubahan tidak bisa dimuat.", "Could not load the change notes.") }, 14f, "#F4F4F5").apply {
            gravity = Gravity.START
            setLineSpacing(px(4).toFloat(), 1f)
            setPadding(px(16), px(12), px(16), px(12))
        }
    val scroll =
        ScrollView(this).apply {
            background = rounded("#222226", 16)
            addView(changes)
        }
    val full =
        label(tr("Lihat changelog lengkap ↗", "Full changelog ↗"), 14f, RED).apply {
            minHeight = px(44)
            setOnClickListener {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CHANGELOG_PAGE))) }
            }
        }
    val bar =
        ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(Color.parseColor(RED))
            visibility = View.GONE
        }
    val update =
        Button(this).apply {
            text = tr("Update sekarang", "Update now")
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            background = rounded(RED, 26)
            minHeight = px(52)
        }
    val later =
        Button(this).apply {
            text = tr("Nanti", "Later")
            isAllCaps = false
            setTextColor(Color.parseColor("#B8B8BE"))
            background = null
            minHeight = px(48)
            setOnClickListener { dialog.dismiss() }
        }
    update.setOnClickListener {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            status.text = tr("Izinkan RvxMusic memasang update, lalu kembali dan ketuk lagi.", "Allow RvxMusic to install updates, then come back and tap again.")
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return@setOnClickListener
        }
        update.isEnabled = false
        update.alpha = 0.5f
        bar.visibility = View.VISIBLE
        status.text = tr("Mengunduh update...", "Downloading update...")
        download(bar, status) {
            update.isEnabled = true
            update.alpha = 1f
        }
    }

    val card =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(24), px(28), px(24), px(16))
            background = rounded("#161618", 28)
            addView(label(tr("Update tersedia", "Update available"), 22f, "#FFFFFF"))
            addView(status)
            val notesHeight = (resources.displayMetrics.heightPixels * 0.28f).toInt()
            addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, notesHeight).apply { bottomMargin = px(4) })
            addView(full, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(bar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = px(12) })
            addView(update, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(later, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
    dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
    dialog.setContentView(card)
    dialog.setCanceledOnTouchOutside(false)
    dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    dialog.show()
    dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.88f).toInt(), WRAP_CONTENT)
}

private fun Activity.download(bar: ProgressBar, status: TextView, done: () -> Unit) {
    Thread {
        val result =
            runCatching {
                val file = File(cacheDir, "update.apk")
                val http = open(APK)
                check(http.responseCode == 200) { "HTTP ${http.responseCode}" }
                val total = http.contentLengthLong
                http.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        var shown = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            val percent = if (total > 0) (copied * 100 / total).toInt() else 0
                            if (percent != shown) {
                                shown = percent
                                runOnUiThread {
                                    bar.progress = percent
                                    status.text = tr("Mengunduh update...", "Downloading update...") + " $percent%"
                                }
                            }
                        }
                    }
                }
                install(applicationContext, file)
            }
        runOnUiThread {
            done()
            status.text =
                if (result.isSuccess) {
                    tr("Konfirmasi pemasangan di layar.", "Confirm the installation on screen.")
                } else {
                    tr("Update gagal. Cek internet lalu coba lagi.", "Update failed. Check your connection and try again.")
                }
        }
    }.start()
}

/** Android always asks the user to confirm before an app updates itself. */
private fun install(context: Context, file: File) {
    val receiver =
        object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val state = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                if (state == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    @Suppress("DEPRECATION")
                    val confirm = (intent.extras as Bundle).getParcelable<Intent>(Intent.EXTRA_INTENT)
                    confirm?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                } else {
                    runCatching { c.unregisterReceiver(this) }
                }
            }
        }
    if (Build.VERSION.SDK_INT >= 33) {
        context.registerReceiver(receiver, IntentFilter(ACTION), Context.RECEIVER_NOT_EXPORTED)
    } else {
        context.registerReceiver(receiver, IntentFilter(ACTION))
    }
    val installer = context.packageManager.packageInstaller
    val id = installer.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
    installer.openSession(id).use { session ->
        session.openWrite("base.apk", 0, file.length()).use { out ->
            file.inputStream().use { it.copyTo(out) }
            session.fsync(out)
        }
        val flags =
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val callback = PendingIntent.getBroadcast(context, id, Intent(ACTION).setPackage(context.packageName), flags)
        session.commit(callback.intentSender)
    }
}
