package com.maxrave.simpmusic

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Photo, name and username of the signed-in account (table "profiles"), and sign-out. */
class ProfileActivity : Activity() {
    private lateinit var photo: ImageView
    private lateinit var name: EditText
    private lateinit var username: EditText
    private lateinit var status: TextView
    private lateinit var save: Button
    private var avatarUrl: String? = null
    private var newPhoto: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        fun px(value: Int) = (value * dp).toInt()

        fun label(value: String) =
            TextView(this).apply {
                text = value
                textSize = 13f
                setTextColor(Color.parseColor("#B8B8BE"))
                setPadding(0, px(18), 0, px(6))
            }

        fun field(max: Int) =
            EditText(this).apply {
                setTextColor(Color.WHITE)
                textSize = 16f
                isSingleLine = true
                filters = arrayOf(InputFilter.LengthFilter(max))
                setPadding(px(16), px(14), px(16), px(14))
                background = GradientDrawable().apply { setColor(Color.parseColor("#1C1C1F")); cornerRadius = 14 * dp }
            }

        photo =
            ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(Color.parseColor("#2A2A2E"))
                outlineProvider =
                    object : ViewOutlineProvider() {
                        override fun getOutline(
                            view: View,
                            outline: Outline,
                        ) = outline.setOval(0, 0, view.width, view.height)
                    }
                clipToOutline = true
                setOnClickListener {
                    startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), PICK)
                }
            }
        name = field(50)
        username = field(20)
        status = label("")
        save =
            Button(this).apply {
                text = tr("Simpan", "Save")
                isAllCaps = false
                textSize = 16f
                setTextColor(Color.BLACK)
                minHeight = px(52)
                background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 26 * dp }
                setOnClickListener { store() }
                isEnabled = false
            }
        val signOut =
            Button(this).apply {
                text = tr("Keluar", "Sign out")
                isAllCaps = false
                setTextColor(Color.parseColor("#FF6B6B"))
                background = null
                minHeight = px(48)
                setOnClickListener { confirmSignOut() }
            }

        val column =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(24), px(32), px(24), px(24))
                addView(photo, LinearLayout.LayoutParams(px(112), px(112)).apply { gravity = Gravity.CENTER_HORIZONTAL })
                addView(label(tr("Ketuk foto untuk mengganti", "Tap the photo to change it")).apply { gravity = Gravity.CENTER })
                addView(label(tr("Nama", "Name")))
                addView(name, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(label(tr("Username (huruf kecil, angka, titik, garis bawah)", "Username (lowercase, digits, dot, underscore)")))
                addView(username, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(status)
                addView(save, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(signOut, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                setBackgroundColor(Color.parseColor("#0B0B0C"))
                addView(column)
            },
        )
        load()
    }

    private fun load() {
        status.text = tr("Memuat…", "Loading…")
        Thread {
            val result =
                runCatching {
                    val token = RvxSync.accessToken(applicationContext)
                    val rows = JSONArray(RvxSync.request("GET", "/rest/v1/profiles?select=display_name,username,avatar_url", token))
                    if (rows.length() > 0) rows.getJSONObject(0) else JSONObject()
                }
            runOnUiThread {
                result
                    .onSuccess {
                        val account = getSharedPreferences("account", MODE_PRIVATE)
                        fun value(key: String) = if (it.isNull(key)) "" else it.optString(key)
                        name.setText(value("display_name").ifBlank { RvxAccount.name.value.orEmpty() })
                        username.setText(value("username"))
                        avatarUrl = value("avatar_url").ifBlank { account.getString("google_avatar", null) }
                        avatarUrl?.let(::show)
                        status.text = ""
                        save.isEnabled = true
                    }.onFailure { status.text = explain(it) }
            }
        }.start()
    }

    private fun show(address: String) {
        Thread {
            val bitmap =
                runCatching { URL(address).openStream().use(BitmapFactory::decodeStream) }.getOrNull() ?: return@Thread
            runOnUiThread { if (newPhoto == null) photo.setImageBitmap(bitmap) }
        }.start()
    }

    @Deprecated("The plain Activity has no other result callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        val uri = data?.data
        if (requestCode != PICK || resultCode != RESULT_OK || uri == null) return
        runCatching {
            // Decoded small first, so a huge photo does not run the phone out of memory.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply { inSampleSize = (minOf(bounds.outWidth, bounds.outHeight) / 512).coerceAtLeast(1) }
            val full = contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }!!
            val side = minOf(full.width, full.height)
            val square = Bitmap.createBitmap(full, (full.width - side) / 2, (full.height - side) / 2, side, side)
            val small = Bitmap.createScaledBitmap(square, 512, 512, true)
            newPhoto = ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
            photo.setImageBitmap(small)
        }.onFailure { status.text = tr("Foto tidak bisa dibuka", "Could not open that photo") }
    }

    private fun store() {
        val shown = name.text.toString().trim()
        val handle = username.text.toString().trim().lowercase()
        if (shown.isEmpty()) {
            status.text = tr("Nama tidak boleh kosong", "Name cannot be empty")
            return
        }
        if (handle.isNotEmpty() && !Regex("[a-z0-9_.]{3,20}").matches(handle)) {
            status.text = tr("Username 3–20 karakter: a-z, 0-9, titik, garis bawah", "Username: 3–20 of a-z, 0-9, dot, underscore")
            return
        }
        save.isEnabled = false
        status.text = tr("Menyimpan…", "Saving…")
        val bytes = newPhoto
        Thread {
            val result =
                runCatching {
                    val token = RvxSync.accessToken(applicationContext)
                    val id = RvxSync.userId(token)
                    var url = avatarUrl
                    if (bytes != null) url = upload(token, id, bytes)
                    val body =
                        JSONObject()
                            .put("id", id)
                            .put("display_name", shown)
                            .put("username", handle.ifEmpty { JSONObject.NULL })
                            .put("avatar_url", url ?: JSONObject.NULL)
                    RvxSync.request("POST", "/rest/v1/profiles?on_conflict=id", token, body.toString(), mapOf("Prefer" to "resolution=merge-duplicates"))
                    url
                }
            runOnUiThread {
                save.isEnabled = true
                result
                    .onSuccess {
                        avatarUrl = it
                        newPhoto = null
                        getSharedPreferences("account", MODE_PRIVATE).edit().putString("display_name", shown).apply()
                        RvxAccount.name.value = shown
                        status.text = tr("Tersimpan", "Saved")
                    }.onFailure { status.text = explain(it) }
            }
        }.start()
    }

    private fun upload(
        token: String,
        id: String,
        bytes: ByteArray,
    ): String {
        val http = URL("${RvxSync.BASE}/storage/v1/object/avatars/$id/avatar.jpg").openConnection() as HttpURLConnection
        http.requestMethod = "POST"
        http.connectTimeout = 15_000
        http.readTimeout = 45_000
        http.doOutput = true
        http.setRequestProperty("apikey", RvxSync.KEY)
        http.setRequestProperty("Authorization", "Bearer $token")
        http.setRequestProperty("Content-Type", "image/jpeg")
        http.setRequestProperty("x-upsert", "true")
        http.outputStream.use { it.write(bytes) }
        check(http.responseCode in 200..299) { "upload HTTP ${http.responseCode}" }
        // The address stays the same, so the time is added to get past cached copies.
        return "${RvxSync.BASE}/storage/v1/object/public/avatars/$id/avatar.jpg?v=${System.currentTimeMillis()}"
    }

    private fun explain(error: Throwable): String {
        val message = error.message.orEmpty()
        return when {
            "409" in message || "duplicate" in message -> tr("Username sudah dipakai", "That username is taken")
            "404" in message -> tr("Tabel profil belum dibuat di Supabase (jalankan rvx_akun.sql)", "The profile table is not set up yet (run rvx_akun.sql)")
            else -> tr("Gagal", "Failed") + " ($message)"
        }
    }

    private fun confirmSignOut() {
        AlertDialog
            .Builder(this)
            .setTitle(tr("Keluar dari akun?", "Sign out?"))
            .setMessage(tr("Data disimpan dulu ke akun, lalu muncul lagi saat kamu masuk.", "Your data is saved to the account first and comes back when you sign in."))
            .setNegativeButton(tr("Batal", "Cancel"), null)
            .setPositiveButton(tr("Keluar", "Sign out")) { _, _ ->
                status.text = tr("Menyimpan data…", "Saving your data…")
                Thread {
                    val saved = runCatching { RvxSync.syncNow(applicationContext) }
                    runOnUiThread {
                        if (saved.isSuccess) {
                            signOut()
                        } else {
                            AlertDialog
                                .Builder(this)
                                .setMessage(tr("Data terbaru belum tersimpan (cek internet). Tetap keluar?", "The latest data is not saved yet (check your connection). Sign out anyway?"))
                                .setNegativeButton(tr("Batal", "Cancel"), null)
                                .setPositiveButton(tr("Keluar", "Sign out")) { _, _ -> signOut() }
                                .show()
                        }
                    }
                }.start()
            }.show()
    }

    private fun signOut() {
        RvxAccount.signOut()
        finish()
    }

    private companion object {
        const val PICK = 1
    }
}
