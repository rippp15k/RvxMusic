package com.maxrave.simpmusic

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom

/** First-run screen: sign in with Google through Supabase (OAuth PKCE), or skip. */
class WelcomeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density

        fun text(value: String, size: Float, color: Int) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, (16 * dp).toInt())
            }

        val login =
            Button(this).apply {
                text = "Masuk dengan Google"
                isAllCaps = false
                textSize = 16f
                setTextColor(Color.WHITE)
                minHeight = (56 * dp).toInt()
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1A0406"))
                    setStroke((2 * dp).toInt(), Color.parseColor("#FA2D48"))
                    cornerRadius = 28 * dp
                }
                // Official Google "G" asset, shown once res/drawable-nodpi/google_g.png exists.
                val logo = resources.getIdentifier("google_g", "drawable", packageName)
                if (logo != 0) {
                    val icon = getDrawable(logo)!!.apply { setBounds(0, 0, (24 * dp).toInt(), (24 * dp).toInt()) }
                    setCompoundDrawables(icon, null, null, null)
                    setPadding((24 * dp).toInt(), 0, (24 * dp).toInt(), 0)
                }
                setOnClickListener { openGoogle() }
            }
        val skip =
            Button(this).apply {
                text = "Lewati"
                isAllCaps = false
                setTextColor(Color.parseColor("#FA2D48"))
                background = null
                minHeight = (48 * dp).toInt()
                setOnClickListener { confirmSkip() }
            }

        fun art(id: Int) =
            ImageView(this).apply {
                setImageResource(id)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
            }

        val margin = (24 * dp).toInt()
        val column =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                addView(art(R.drawable.welcome_art), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(text("Masuk supaya playlist kamu bisa disimpan di akunmu.", 15f, Color.LTGRAY))
                addView(
                    login,
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(margin, 0, margin, 0) },
                )
                addView(skip, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(art(R.drawable.welcome_bars), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                isFillViewport = true
                setBackgroundColor(Color.BLACK)
                addView(column)
            },
        )
        handleRedirect(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleRedirect(intent)
    }

    private fun confirmSkip() {
        AlertDialog
            .Builder(this)
            .setTitle("Lewati login?")
            .setMessage(
                "Playlist hanya tersimpan di HP ini. Kalau aplikasi dihapus, data dibersihkan, " +
                    "atau kamu ganti HP, playlist bisa hilang.",
            ).setNegativeButton("Kembali", null)
            .setPositiveButton("Tetap lewati") { _, _ -> done() }
            .show()
    }

    private fun openGoogle() {
        val flags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        val verifier = Base64.encodeToString(ByteArray(48).also { SecureRandom().nextBytes(it) }, flags)
        val challenge =
            Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()), flags)
        prefs(this).edit().putString("verifier", verifier).apply()
        val url =
            Uri
                .parse("$SUPABASE_URL/auth/v1/authorize")
                .buildUpon()
                .appendQueryParameter("provider", "google")
                .appendQueryParameter("redirect_to", REDIRECT)
                .appendQueryParameter("code_challenge", challenge)
                .appendQueryParameter("code_challenge_method", "s256")
                .build()
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
            .onFailure { toast("Tidak ada browser di HP ini") }
    }

    private fun handleRedirect(intent: Intent?) {
        val data = intent?.data ?: return
        if (!data.toString().startsWith(REDIRECT)) return
        val code = data.getQueryParameter("code")
        val verifier = prefs(this).getString("verifier", null)
        if (code == null || verifier == null) {
            toast("Login dibatalkan")
            return
        }
        Thread {
            val result =
                runCatching {
                    val body = JSONObject().put("auth_code", code).put("code_verifier", verifier).toString()
                    val http = URL("$SUPABASE_URL/auth/v1/token?grant_type=pkce").openConnection() as HttpURLConnection
                    http.requestMethod = "POST"
                    http.connectTimeout = 15_000
                    http.readTimeout = 15_000
                    http.doOutput = true
                    http.setRequestProperty("apikey", SUPABASE_KEY)
                    http.setRequestProperty("Content-Type", "application/json")
                    http.outputStream.use { it.write(body.toByteArray()) }
                    check(http.responseCode == 200) { "HTTP ${http.responseCode}" }
                    JSONObject(http.inputStream.bufferedReader().use { it.readText() })
                }
            runOnUiThread {
                result
                    .onSuccess {
                        prefs(this)
                            .edit()
                            .remove("verifier")
                            .putString("access_token", it.getString("access_token"))
                            .putString("refresh_token", it.getString("refresh_token"))
                            .apply()
                        publish(this)
                        toast("Berhasil masuk")
                        done()
                    }.onFailure { toast("Login gagal, coba lagi (${it.message})") }
            }
        }.start()
    }

    private fun done() {
        prefs(this).edit().putBoolean(SEEN, true).apply()
        finish()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        // Both are public values by design; table access is protected by row level security.
        private const val SUPABASE_URL = "https://gnvrbxlsycdlapypeygs.supabase.co"
        private const val SUPABASE_KEY = "sb_publishable_ePWOloHzFEs1TGD4OUdjgg_FAXEM_pe"
        private const val REDIRECT = "com.rvx.music://login-callback"
        private const val SEEN = "welcome_done"

        private fun prefs(context: Context) = context.getSharedPreferences("account", Context.MODE_PRIVATE)

        /** Publishes the signed-in name, read from the stored Supabase token, to the shared UI. */
        fun publish(context: Context) {
            val token = prefs(context).getString("access_token", null)
            RvxAccount.name.value =
                token?.let {
                    runCatching {
                        val payload = String(Base64.decode(it.split(".")[1], Base64.URL_SAFE))
                        val json = JSONObject(payload)
                        json
                            .optJSONObject("user_metadata")
                            ?.optString("full_name")
                            .orEmpty()
                            .ifBlank { json.optString("email", "Akun Google") }
                    }.getOrNull()
                }
        }

        fun bind(context: Context) {
            val app = context.applicationContext
            RvxAccount.signIn = {
                app.startActivity(Intent(app, WelcomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            RvxAccount.signOut = {
                prefs(app).edit().remove("access_token").remove("refresh_token").apply()
                publish(app)
            }
            publish(app)
        }

        fun shouldShow(context: Context) = !prefs(context).getBoolean(SEEN, false)
    }
}
