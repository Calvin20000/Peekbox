package com.example.msginbox

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** 「新着3件」のような静かなまとめ通知を1つだけ出す */
object SummaryNotifier {
    private const val CHANNEL = "summary"
    private const val ID = 1

    @SuppressLint("MissingPermission")
    fun update(ctx: Context) {
        val nm = NotificationManagerCompat.from(ctx)
        val db = MessageDb.get(ctx)
        val count = db.countNew()
        if (!Prefs.summary(ctx) || count == 0) {
            nm.cancel(ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        nm.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("新着のまとめ")
                .setDescription("Peekboxの新着件数を静かにお知らせします")
                .setShowBadge(true)
                .build()
        )

        val latest = db.list(MessageDb.NEW, 3)
        val lines = latest.map { "${it.sender}：${Updates.firstLine(it.body)}" }
        val style = NotificationCompat.InboxStyle()
        lines.forEach { style.addLine(it) }
        if (count > 3) style.setSummaryText("ほか${count - 3}件")

        val pi = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_peek)
            .setContentTitle("新着 ${count}件")
            .setContentText(lines.firstOrNull() ?: "")
            .setStyle(style)
            .setNumber(count)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        try {
            nm.notify(ID, n)
        } catch (e: SecurityException) {
            // 通知の許可がない場合は何もしない
        }
    }
}
