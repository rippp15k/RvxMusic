package com.maxrave.simpmusic

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatDelegate
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom

/** First-run screen: sign in with Google through Supabase (native Google ID token), or skip. */
class WelcomeActivity : Activity() {
    private fun t(
        id: String,
        en: String,
    ) = if (AppCompatDelegate.getApplicationLocales().toLanguageTags().startsWith("en")) en else id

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
                text = t("Masuk dengan Google", "Sign in with Google")
                isAllCaps = false
                textSize = 16f
                setTextColor(Color.parseColor("#1F1F1F"))
                typeface = Typeface.DEFAULT_BOLD
                minHeight = (52 * dp).toInt()
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 26 * dp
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
                text = t("Lewati", "Skip")
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = null
                minHeight = (48 * dp).toInt()
                setOnClickListener { confirmSkip() }
            }

        fun left(view: TextView) = view.apply { gravity = Gravity.START }

        // Calm, type-led layout: mark at the top, message and actions within thumb reach.
        val column =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((28 * dp).toInt(), (32 * dp).toInt(), (28 * dp).toInt(), (20 * dp).toInt())
                addView(
                    ImageView(this@WelcomeActivity).apply { setImageDrawable(applicationInfo.loadIcon(packageManager)) },
                    LinearLayout.LayoutParams((56 * dp).toInt(), (56 * dp).toInt()),
                )
                addView(View(this@WelcomeActivity), LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
                addView(left(text(t("Musik kamu,\ndi satu tempat.", "Your music,\nin one place."), 34f, Color.WHITE)))
                addView(
                    left(
                        text(
                            t("Masuk supaya playlist kamu tersimpan.", "Sign in to keep your playlists."),
                            15f,
                            Color.parseColor("#B8B8BE"),
                        ),
                    ),
                )
                addView(login, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(skip, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        // Insets go on an outer frame, so they do not replace the column's own padding.
        setContentView(
            FrameLayout(this).apply {
                fitsSystemWindows = true
                setBackgroundColor(Color.parseColor("#0B0B0C"))
                addView(column, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            },
        )
    }

    private fun confirmSkip() {
        AlertDialog
            .Builder(this)
            .setTitle(t("Lewati login?", "Skip sign-in?"))
            .setMessage(
                t(
"Playlist hanya tersimpan di HP ini. Kalau aplikasi dihapus, data dibersihkan, " +
                    "atau kamu ganti HP, playlist bisa hilang.", "Playlists stay on this phone only and can be lost if the app is removed or you change phones."),
            ).setNegativeButton(t("Kembali", "Back"), null)
            .setPositiveButton(t("Tetap lewati", "Skip anyway")) { _, _ -> done() }
            .show()
    }

    /** Google's native account picker, then the ID token is exchanged for a Supabase session. */
    private fun openGoogle() {
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val hashed =
            MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
        val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).setNonce(hashed).build()
        CredentialManager.create(this).getCredentialAsync(
            this,
            GetCredentialRequest.Builder().addCredentialOption(option).build(),
            null,
            mainExecutor,
            object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onResult(result: GetCredentialResponse) {
                    val credential = result.credential
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        exchange(GoogleIdTokenCredential.createFrom(credential.data).idToken, raw)
                    } else {
                        toast(t("Login gagal, coba lagi", "Sign-in failed, try again"))
                    }
                }

                override fun onError(e: GetCredentialException) {
                    toast(t("Login batal atau gagal", "Sign-in cancelled or failed") + ": ${e.message}")
                }
            },
        )
    }

    private fun exchange(idToken: String, nonce: String) {
        Thread {
            val result =
                runCatching {
                    val body =
                        JSONObject().put("provider", "google").put("id_token", idToken).put("nonce", nonce).toString()
                    val http = URL("$SUPABASE_URL/auth/v1/token?grant_type=id_token").openConnection() as HttpURLConnection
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
                    .onSuccess { session ->
                        val id = session.optJSONObject("user")?.optString("id").orEmpty()
                        val owner = prefs(this).getString("owner", null)
                        if (owner != null && id != owner) {
                            // Signing in would copy what is on this phone into a different account.
                            android.app.AlertDialog
                                .Builder(this)
                                .setTitle(t("Akun berbeda", "Different account"))
                                .setMessage(t("HP ini berisi data dari akun lain (playlist, lagu disukai, riwayat). Kalau lanjut, data itu ikut masuk ke akun ini.", "This phone holds another account's playlists, likes and history. Continuing copies them into this account."))
                                .setNegativeButton(t("Batal", "Cancel"), null)
                                .setPositiveButton(t("Lanjut", "Continue")) { _, _ -> finishSignIn(session, id) }
                                .show()
                        } else {
                            finishSignIn(session, id)
                        }
                    }.onFailure { toast(t("Login gagal, coba lagi", "Sign-in failed, try again") + " (${it.message})") }
            }
        }.start()
    }

    private fun finishSignIn(
        it: JSONObject,
        id: String,
    ) {
        prefs(this)
            .edit()
            .putString("owner", id)
            .putString("access_token", it.getString("access_token"))
            .putString("refresh_token", it.getString("refresh_token"))
            .putString("google_avatar", it.optJSONObject("user")?.optJSONObject("user_metadata")?.optString("avatar_url"))
            .apply()
        publish(this)
        // MainActivity starts watching when it comes back to the front.
        RvxSync.start(this)
        loadName(applicationContext)
        toast(t("Berhasil masuk", "Signed in"))
        done()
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
        private const val WEB_CLIENT_ID = "97705656050-c9o4smpdvmhpciv7u9pqt2g0eckciavq.apps.googleusercontent.com"
        private const val SEEN = "welcome_done"

        private fun prefs(context: Context) = context.getSharedPreferences("account", Context.MODE_PRIVATE)

        /** Publishes the signed-in name, read from the stored Supabase token, to the shared UI. */
        fun publish(context: Context) {
            val token = prefs(context).getString("access_token", null)
            val chosen = prefs(context).getString("display_name", null)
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
                            .let { google -> chosen ?: google }
                    }.getOrNull()
                }
        }

        /** A phone that just signed in has no profile name stored yet. */
        fun loadName(app: Context) {
            if (prefs(app).getString("refresh_token", null) == null || prefs(app).getString("display_name", null) != null) return
            Thread {
                runCatching {
                    val rows = org.json.JSONArray(RvxSync.request("GET", "/rest/v1/profiles?select=display_name", RvxSync.accessToken(app)))
                    val name = rows.getJSONObject(0).getString("display_name")
                    if (name.isNotBlank()) {
                        prefs(app).edit().putString("display_name", name).apply()
                        RvxAccount.name.value = name
                    }
                }
            }.start()
        }

        fun bind(context: Context) {
            val app = context.applicationContext
            RvxAccount.signIn = {
                app.startActivity(Intent(app, WelcomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            RvxAccount.signOut = {
                RvxSync.stop(app)
                prefs(app).edit().remove("access_token").remove("refresh_token").remove("display_name").remove("google_avatar").apply()
                publish(app)
            }
            RvxAccount.openProfile = {
                app.startActivity(Intent(app, ProfileActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            prefs(app).getString("access_token", null)?.let { token ->
                runCatching { prefs(app).edit().putString("owner", RvxSync.userId(token)).apply() }
            }
            publish(app)
            RvxSync.start(app)
            loadName(app)
        }

        fun shouldShow(context: Context) = !prefs(context).getBoolean(SEEN, false)
    }
}
