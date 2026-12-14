package com.example.applimiter

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object Notifier {

    private const val CHANNEL_ID = "limit_alerts"

    /** Cảnh báo còn khoảng 1 phút. */
    fun warning(context: Context, pkg: String, appName: String) {
        post(
            context,
            pkg.hashCode(),
            "Sắp hết giờ: $appName",
            "Bạn chỉ còn khoảng 1 phút dùng $appName hôm nay."
        )
    }

    /** Thông báo hết giờ (thay thế cảnh báo cũ vì cùng id). */
    fun timeUp(context: Context, pkg: String, appName: String, limitMinutes: Int) {
        post(
            context,
            pkg.hashCode(),
            "Hết giờ: $appName",
            "Bạn đã dùng đủ $limitMinutes phút hôm nay. Đặt điện thoại xuống nhé!"
        )
    }

    private fun post(context: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Cảnh báo hết giờ", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        nm.notify(id, notification)
    }
}
