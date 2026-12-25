package com.maxrave.simpmusic

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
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
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

private const val LATEST = "https://api.github.com/repos/rippp15k/RvxMusic/releases/latest"
private const val APK = "https://github.com/rippp15k/RvxMusic/releases/latest/download/RvxMusic-universal.apk"
private const val CHANGELOG = "https://raw.githubusercontent.com/rippp15k/RvxMusic/main/CHANGELOG.md"
private const val CHANGELOG_PAGE = "https://github.com/rippp15k/RvxMusic/blob/main/CHANGELOG.md"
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
        }
    // Set while a download runs; "Later" then reads "Cancel" and stops it.
    var running: AtomicBoolean? = null
    later.setOnClickListener {
        val job = running
        if (job == null) {
            dialog.dismiss()
        } else {
            job.set(true)
        }
    }
    dialog.setOnDismissListener { running?.set(true) }

    fun idle() {
        running = null
        update.isEnabled = true
        update.alpha = 1f
        later.text = tr("Nanti", "Later")
        bar.isIndeterminate = false
    }
    // Kept once downloaded, so closing the installer does not mean downloading again.
    var downloaded: File? = null
    update.setOnClickListener {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            status.text = tr("Izinkan RvxMusic memasang update, lalu kembali dan ketuk lagi.", "Allow RvxMusic to install updates, then come back and tap again.")
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return@setOnClickListener
        }
        downloaded?.takeIf { it.exists() }?.let {
            if (!openInstaller(it)) status.text = tr("Pemasang tidak bisa dibuka.", "Could not open the installer.")
            return@setOnClickListener
        }
        update.isEnabled = false
        update.alpha = 0.5f
        later.text = tr("Batal", "Cancel")
        bar.progress = 0
        bar.isIndeterminate = false
        bar.visibility = View.VISIBLE
        status.text = tr("Mengunduh update...", "Downloading update...")
        val cancelled = AtomicBoolean(false)
        running = cancelled
        download(bar, status, cancelled) { result ->
            when {
                cancelled.get() -> {
                    idle()
                    bar.visibility = View.GONE
                    status.text = tr("Update dibatalkan.", "Update cancelled.")
                }
                result != null -> {
                    idle()
                    bar.visibility = View.GONE
                    status.text = tr("Update gagal. Cek internet lalu coba lagi.", "Update failed. Check your connection and try again.")
                }
                else -> {
                    idle()
                    bar.visibility = View.GONE
                    downloaded = File(cacheDir, "update.apk")
                    update.text = tr("Pasang sekarang", "Install now")
                    status.text = tr("Unduhan selesai. Lanjut di layar pemasang.", "Downloaded. Continue on the installer screen.")
                    openInstaller(File(cacheDir, "update.apk"))
                }
            }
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

/** [done] gets null once the file is complete, or the failure. */
private fun Activity.download(
    bar: ProgressBar,
    status: TextView,
    cancelled: AtomicBoolean,
    done: (Throwable?) -> Unit,
) {
    Thread {
        val file = File(cacheDir, "update.apk")
        val failure =
            runCatching {
                val http = open(APK)
                check(http.responseCode == 200) { "HTTP ${http.responseCode}" }
                val total = http.contentLengthLong
                http.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        var shown = -1
                        while (!cancelled.get()) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            val percent = if (total > 0) (copied * 100 / total).toInt() else 0
                            if (percent != shown) {
                                shown = percent
                                val size = "%.1f / %.1f MB".format(copied / 1048576f, total / 1048576f)
                                runOnUiThread {
                                    if (!cancelled.get()) {
                                        bar.progress = percent
                                        status.text = tr("Mengunduh update...", "Downloading update...") + " $percent%  ($size)"
                                    }
                                }
                            }
                        }
                        // A connection that ends early must not reach the installer as a whole file.
                        check(cancelled.get() || total <= 0 || copied == total) { "incomplete download" }
                    }
                }
            }.exceptionOrNull()
        if (cancelled.get()) file.delete()
        runOnUiThread { done(failure) }
    }.start()
}

/** Opens the phone's own installer, which shows the confirmation, the progress and the result. */
private fun Activity.openInstaller(file: File): Boolean =
    runCatching {
        val uri = FileProvider.getUriForFile(this, "$packageName.FileProvider", file)
        startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }.isSuccess
