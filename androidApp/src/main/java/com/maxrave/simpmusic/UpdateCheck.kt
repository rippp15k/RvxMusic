package com.maxrave.simpmusic

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val LATEST = "https://api.github.com/repos/rippp15k/RvxMusic/releases/latest"
private const val PAGE = "https://github.com/rippp15k/RvxMusic/releases/latest/download/RvxMusic-universal.apk"

/** Offers a newer "build-N" release. Silent when offline or when this is not a CI build. */
fun Activity.checkRvxUpdate() {
    if (BuildConfig.RVX_BUILD <= 0) return
    Thread {
        val latest =
            runCatching {
                val http = URL(LATEST).openConnection() as HttpURLConnection
                http.connectTimeout = 10_000
                http.readTimeout = 10_000
                val body = http.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body).getString("tag_name").removePrefix("build-").toInt()
            }.getOrNull() ?: return@Thread
        if (latest <= BuildConfig.RVX_BUILD) return@Thread
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            AlertDialog
                .Builder(this)
                .setTitle("Update tersedia")
                .setMessage("RvxMusic build $latest sudah rilis.")
                .setNegativeButton("Nanti", null)
                .setPositiveButton("Unduh") { _, _ ->
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PAGE))) }
                }.show()
        }
    }.start()
}
