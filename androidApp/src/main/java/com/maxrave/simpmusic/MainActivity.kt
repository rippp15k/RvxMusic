package com.maxrave.simpmusic

import com.maxrave.domain.data.model.lyrics.LyricsSource
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.first
import com.maxrave.domain.repository.LocalPlaylistRepository
import org.koin.core.context.GlobalContext
import kotlinx.coroutines.Dispatchers
import com.maxrave.simpmusic.RvxStreak
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.maxrave.simpmusic.RvxRecent
import com.maxrave.simpmusic.RvxTranslate
import org.json.JSONArray
import org.json.JSONObject
import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.eygraber.uri.toKmpUriOrNull
import com.maxrave.common.FIRST_TIME_MIGRATION
import com.maxrave.common.SELECTED_LANGUAGE
import com.maxrave.common.STATUS_DONE
import com.maxrave.common.SUPPORTED_LANGUAGE
import com.maxrave.common.SUPPORTED_LOCATION
import com.maxrave.domain.data.model.intent.GenericIntent
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.ToastType
import com.maxrave.domain.repository.LibrarySyncPhoneRepository
import com.maxrave.logger.Logger
import com.maxrave.media3.di.setServiceActivitySession
import com.maxrave.simpmusic.service.test.notification.NotifyWork
import com.maxrave.simpmusic.utils.ComposeResUtils
import com.maxrave.simpmusic.utils.VersionManager
import com.maxrave.simpmusic.viewModel.SharedViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module
import org.simpmusic.crashlytics.pushPlayerError
import pub.devrel.easypermissions.EasyPermissions
import java.util.Locale
import java.util.concurrent.TimeUnit

// Process-wide, so a recreated activity (rotation, theme change) does not count as opening the app.
private var lastLibrarySyncAt = 0L

// Process-wide. SharedViewModel now lives as long as the process, so its init counts only the
// first activity as an app open; later ones (reopened, rotated, theme/language) are counted in
// onCreate, as the old per-activity rebuild did. Main thread only.
private var activityCount = 0

@Suppress("DEPRECATION")
class MainActivity : AppCompatActivity() {
    private val isFirstActivity = ++activityCount == 1
    val viewModel: SharedViewModel by inject()
    val mediaPlayerHandler by inject<MediaPlayerHandler>()
    val dataStoreManager: DataStoreManager by inject()
    private val librarySync: LibrarySyncPhoneRepository by inject()

    private var mBound = false
    private var shouldUnbind = false
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
//                mediaPlayerHandler.setActivitySession(this@MainActivity, MainActivity::class.java, service)
                setServiceActivitySession(this@MainActivity, MainActivity::class.java, service)
                Logger.w("MainActivity", "onServiceConnected: ")
                mBound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Logger.w("MainActivity", "onServiceDisconnected: ")
                mBound = false
            }
        }

    override fun onStart() {
        System.setProperty("rvx.visible", "1")
        super.onStart()
        startMusicService()
        // Every return to the screen asks; the pass itself runs at most once a day.
        viewModel.runSmartDownloadsIfDue()
        syncLibraryIfDue()
        // Live both ways with the account while the app is on screen.
        RvxSync.watch(this)
    }

    // ponytail: a fixed 5-minute gap between app-open rounds, since a computer that is off costs a
    // LAN sweep each time; WorkManager covers the rest every 15 minutes, and "Sync now" ignores it.
    private fun syncLibraryIfDue() {
        val now = SystemClock.elapsedRealtime()
        if (lastLibrarySyncAt != 0L && now - lastLibrarySyncAt < 5 * 60_000L) return
        lastLibrarySyncAt = now
        lifecycleScope.launch { librarySync.syncNow() }
    }

    override fun onStop() {
        System.setProperty("rvx.visible", "0")
        super.onStop()
        RvxSync.unwatch()
        // Back up what changed during this visit; an import syncs itself when it finishes.
        if (!ImportService.running) RvxSync.start(this)
        if (shouldUnbind) {
            unbindService(serviceConnection)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Logger.d("MainActivity", "onNewIntent: $intent")
        viewModel.setIntent(
            GenericIntent(
                action = intent.action,
                data = (intent.data ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull(),
                type = intent.type,
            ),
        )
    }

    /** First run: pick the language, then offer the account screen. */
    private fun chooseLanguageThenWelcome() {
        val prefs = getSharedPreferences("language", MODE_PRIVATE)

        fun welcome() {
            if (WelcomeActivity.shouldShow(this)) startActivity(Intent(this, WelcomeActivity::class.java))
        }
        if (prefs.getBoolean("chosen", false)) {
            welcome()
            return
        }
        android.app.AlertDialog
            .Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Pilih bahasa / Choose language")
            .setCancelable(false)
            .setItems(arrayOf("Bahasa Indonesia", "English")) { _, which ->
                val code = if (which == 0) "id-ID" else "en-US"
                prefs.edit().putBoolean("chosen", true).apply()
                putString(SELECTED_LANGUAGE, code)
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
                welcome()
            }.show()
    }

    /** Once: BetterLyrics is asked first and SimpMusic Lyrics near the end. The list can still be changed in Settings. */
    private fun preferBetterLyrics() {
        val prefs = applicationContext.getSharedPreferences("lyrics", MODE_PRIVATE)
        if (prefs.getBoolean("better_first", false)) return
        lifecycleScope.launch(Dispatchers.IO) {
            val settings = GlobalContext.get().get<DataStoreManager>()
            val list = settings.lyricsSources.first().toMutableList()
            val better = list.indexOfFirst { it.source == LyricsSource.BETTER_LYRICS }
            if (better >= 0) list.add(0, list.removeAt(better).copy(enabled = true))
            val simp = list.indexOfFirst { it.source == LyricsSource.SIMPMUSIC }
            if (simp >= 0) {
                val moved = list.removeAt(simp)
                val youtube = list.indexOfFirst { it.source == LyricsSource.YOUTUBE }
                list.add(if (youtube >= 0) youtube else list.size, moved)
            }
            settings.setLyricsSources(list)
            prefs.edit().putBoolean("better_first", true).apply()
        }
    }

    /** Counts the seconds played each day, for the streak on Home. */
    private fun keepStreak() {
        val prefs = applicationContext.getSharedPreferences("streak", MODE_PRIVATE)
        RvxStreak.now = {
            val time = System.currentTimeMillis()
            val local = time + TimeZone.getDefault().getOffset(time)
            (local / 86_400_000L) to ((local / 3_600_000L) % 24).toInt()
        }
        RvxStreak.days.value =
            runCatching {
                val json = JSONObject(prefs.getString("days", "{}").orEmpty())
                json.keys().asSequence().associate { it.toLong() to json.getInt(it) }
            }.getOrDefault(emptyMap())
        RvxStreak.save = { days ->
            prefs.edit().putString("days", JSONObject(days.mapKeys { it.key.toString() }).toString()).apply()
        }
        lifecycleScope.launch {
            mediaPlayerHandler.controlState.map { it.isPlaying }.distinctUntilChanged().collectLatest { playing ->
                while (playing) {
                    delay(15_000)
                    RvxStreak.add(15)
                }
            }
        }
    }

    /** Remembers the playlists and albums that were played, for the shortcuts on Home. */
    private fun keepRecent() {
        val prefs = applicationContext.getSharedPreferences("recent", MODE_PRIVATE)
        RvxRecent.items.value =
            runCatching {
                val array = JSONArray(prefs.getString("items", "[]"))
                List(array.length()) {
                    val json = array.getJSONObject(it)
                    RvxRecent.Item(json.getString("id"), json.getString("name"), json.optString("art").ifBlank { null })
                }
            }.getOrDefault(emptyList())
        RvxRecent.save = { items ->
            val array = JSONArray()
            items.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name).put("art", it.art.orEmpty())) }
            prefs.edit().putString("items", array.toString()).apply()
        }
        RvxRecent.counts.value =
            runCatching {
                val json = JSONObject(prefs.getString("counts", "{}").orEmpty())
                json.keys().asSequence().associateWith { json.getInt(it) }
            }.getOrDefault(emptyMap())
        RvxRecent.saveCounts = { prefs.edit().putString("counts", JSONObject(it).toString()).apply() }
        lifecycleScope.launch { mediaPlayerHandler.queueData.collect { RvxRecent.record(it?.data) } }
        keepStreak()
        preferBetterLyrics()
        // Playlists linked to YouTube Music by an older version are cut loose; they stay on the phone.
        lifecycleScope.launch(Dispatchers.IO) {
            val playlists = GlobalContext.get().get<LocalPlaylistRepository>()
            playlists.getAllLocalPlaylists().first().filter { it.youtubePlaylistId != null }.forEach {
                playlists.unsyncLocalPlaylist(it.id, "").lastOrNull()
            }
        }
    }

    @ExperimentalFoundationApi
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WelcomeActivity.bind(this)
        RvxAccount.importPlaylist = {
            applicationContext.startActivity(
                Intent(applicationContext, ImportActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        val power = applicationContext.getSharedPreferences("power", MODE_PRIVATE)
        RvxPower.saver.value = power.getBoolean("saver", false)
        RvxPower.save = { power.edit().putBoolean("saver", it).apply() }
        keepRecent()
        RvxTranslate.translate = ::translateToIndonesian
        val lyricPrefs = applicationContext.getSharedPreferences("lyrics", MODE_PRIVATE)
        RvxTranslate.enabled.value = lyricPrefs.getBoolean("translate", true)
        RvxTranslate.saveEnabled = { lyricPrefs.edit().putBoolean("translate", it).apply() }
        if (savedInstanceState == null) {
            loadGuestCookie()
            lifecycleScope.launch { fillPlaylistCovers(applicationContext) }
        }
        if (savedInstanceState == null) chooseLanguageThenWelcome()
        if (savedInstanceState == null) checkRvxUpdate()
        loadKoinModules(
            module {
                single<AppCompatActivity> { this@MainActivity }
            },
        )
        // viewModelModule is loaded once, by the Application. Reloading it here built a new
        // SharedViewModel per activity while the old one's collectors kept running, so every track
        // fetched lyrics, canvas and the AI translation once per leftover instance.
        if (!isFirstActivity) viewModel.countAppOpen()
        VersionManager.initialize()
        checkForUpdate()
        if (viewModel.recreateActivity.value || viewModel.isServiceRunning) {
            viewModel.activityRecreateDone()
        } else {
            startMusicService()
        }
        Logger.d("MainActivity", "onCreate: ")
        val data = (intent?.data ?: intent?.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull()
        if (data != null) {
            viewModel.setIntent(
                GenericIntent(
                    action = intent.action,
                    data = data,
                    type = intent.type,
                ),
            )
        }
        Logger.d("Italy", "Key: ${Locale.ITALY.toLanguageTag()}")

        // Check if the migration has already been done or not
        if (getString(FIRST_TIME_MIGRATION) != STATUS_DONE) {
            Logger.d("Locale Key", "onCreate: ${Locale.getDefault().toLanguageTag()}")
            if (SUPPORTED_LANGUAGE.codes.contains(Locale.getDefault().toLanguageTag())) {
                Logger.d(
                    "Contains",
                    "onCreate: ${
                        SUPPORTED_LANGUAGE.codes.contains(
                            Locale.getDefault().toLanguageTag(),
                        )
                    }",
                )
                putString(SELECTED_LANGUAGE, Locale.getDefault().toLanguageTag())
                if (SUPPORTED_LOCATION.items.contains(Locale.getDefault().country)) {
                    putString("location", Locale.getDefault().country)
                } else {
                    putString("location", "US")
                }
            } else {
                putString(SELECTED_LANGUAGE, "en-US")
            }
            // Fetch the selected language from wherever it was stored. In this case its SharedPref
            getString(SELECTED_LANGUAGE)?.let {
                Logger.d("Locale Key", "getString: $it")
                // Set this locale using the AndroidX library that will handle the storage itself
                val localeList = LocaleListCompat.forLanguageTags(it)
                AppCompatDelegate.setApplicationLocales(localeList)
                // Set the migration flag to ensure that this is executed only once
                putString(FIRST_TIME_MIGRATION, STATUS_DONE)
            }
        }
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() !=
            getString(
                SELECTED_LANGUAGE,
            )
        ) {
            Logger.d(
                "Locale Key",
                "onCreate: ${AppCompatDelegate.getApplicationLocales().toLanguageTags()}",
            )
            putString(SELECTED_LANGUAGE, AppCompatDelegate.getApplicationLocales().toLanguageTags())
        }

        enableEdgeToEdge(
            navigationBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
            statusBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
        )
        viewModel.checkIsRestoring()
        val request =
            PeriodicWorkRequestBuilder<NotifyWork>(
                12L,
                TimeUnit.HOURS,
            ).addTag("Worker Test")
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "Artist Worker",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        WorkManager.getInstance(this).cancelUniqueWork("Blog RSS Worker")

        if (!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val doNotAsk = getString("notification_permission_do_not_ask")
                if (doNotAsk != "true") {
                    val wasAsked = getString("notification_permission_asked")
                    if (wasAsked != "true") {
                        // First time: request system permission
                        EasyPermissions.requestPermissions(
                            this,
                            runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.NOTIFICATION_REQUEST) },
                            1,
                            Manifest.permission.POST_NOTIFICATIONS,
                        )
                        putString("notification_permission_asked", "true")
                    } else {
                        // Already asked before: show custom dialog with "Don't show again"
                        viewModel.showNotificationPermissionDialog()
                    }
                }
            }
        }
        viewModel.getLocation()

        setContent {
            App(viewModel)
        }
    }

    override fun onDestroy() {
        val shouldStopMusicService = viewModel.shouldStopMusicService()
        Logger.w("MainActivity", "onDestroy: Should stop service $shouldStopMusicService")

        // Always unbind service if it was bound to prevent MusicBinder leak
        if (shouldStopMusicService && shouldUnbind && isFinishing) {
            viewModel.isServiceRunning = false
        }
        super.onDestroy()
        Logger.d("MainActivity", "onDestroy: ")
    }

    override fun onRestart() {
        super.onRestart()
        viewModel.activityRecreate()
    }

    private fun startMusicService() {
//        mediaPlayerHandler.startMediaService(this, serviceConnection)
        com.maxrave.media3.di
            .startService(this@MainActivity, serviceConnection)
        mediaPlayerHandler.pushPlayerError = { it ->
            pushPlayerError(it)
        }
        mediaPlayerHandler.showToast = { type ->
            viewModel.makeToast(
                when (type) {
                    is ToastType.ExplicitContent -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.EXPLICIT_CONTENT_BLOCKED) }
                    }

                    is ToastType.PlayerError -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.TIME_OUT_ERROR, type.error) }
                    }

                    is ToastType.SponsorBlockSkip -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.SPONSOR_BLOCK_SKIP, type.category) }
                    }
                },
            )
        }
        viewModel.isServiceRunning = true
        shouldUnbind = true
        Logger.d("Service", "Service started")
    }

    private fun checkForUpdate() {
        if (viewModel.shouldCheckForUpdate()) {
            viewModel.checkForUpdate()
        }
    }

    private fun putString(
        key: String,
        value: String,
    ) {
        viewModel.putString(key, value)
    }

    private fun getString(key: String): String? = viewModel.getString(key)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.activityRecreate()
    }
}