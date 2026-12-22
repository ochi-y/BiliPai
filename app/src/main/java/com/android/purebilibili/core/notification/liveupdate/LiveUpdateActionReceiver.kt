package com.android.purebilibili.core.notification.liveupdate

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationManagerCompat

internal class LiveUpdateActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            ACTION_DISMISS_LIVE_RESERVE -> {
                val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
                val tag = intent.getStringExtra(EXTRA_NOTIFICATION_TAG)
                if (notificationId != 0) {
                    NotificationManagerCompat.from(appContext).cancel(tag, notificationId)
                }
            }
        }
    }

    companion object {
        const val ACTION_DISMISS_LIVE_RESERVE =
            "com.android.purebilibili.action.LIVE_UPDATE_DISMISS_RESERVE"

        private const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val EXTRA_NOTIFICATION_TAG = "notification_tag"

        fun createDismissLiveReservePendingIntent(
            context: Context,
            notificationTag: String,
            notificationId: Int,
        ): PendingIntent {
            val intent = Intent(context, LiveUpdateActionReceiver::class.java).apply {
                action = ACTION_DISMISS_LIVE_RESERVE
                data = notificationActionUri("live-reserve", notificationTag)
                putExtra(EXTRA_NOTIFICATION_TAG, notificationTag)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            return PendingIntent.getBroadcast(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun notificationActionUri(authority: String, identity: String): Uri = Uri.Builder()
            .scheme("bilipai-notification")
            .authority(authority)
            .appendPath(identity)
            .build()
    }
}
