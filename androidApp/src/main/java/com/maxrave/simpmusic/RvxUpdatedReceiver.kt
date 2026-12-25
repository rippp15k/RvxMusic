package com.maxrave.simpmusic

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** An update closes the app; this says it went through and opens it again with one tap. */
class RvxUpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("rvx_update", "Update", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val notification =
            NotificationCompat
                .Builder(context, "rvx_update")
                .setSmallIcon(R.drawable.mono)
                .setContentTitle(tr("RvxMusic sudah di-update", "RvxMusic was updated"))
                .setContentText(tr("Versi ${BuildConfig.VERSION_NAME.substringBeforeLast('.')}.${BuildConfig.RVX_BUILD}. Ketuk buat buka.", "Tap to open."))
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true)
                .build()
        runCatching { manager.notify(7401, notification) }
    }
}
