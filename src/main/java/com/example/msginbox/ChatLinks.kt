package com.example.msginbox

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.widget.Toast

/**
 * 通知をタップしたときの「開き先」（該当トーク・メール）を覚えておく。
 * メモリ上だけに保持するため、スマホの再起動などで消えた場合はアプリのトップを開く。
 */
object ChatLinks {
    private const val MAX = 300

    private val map = object : LinkedHashMap<String, PendingIntent>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PendingIntent>?) =
            size > MAX
    }

    fun convKey(app: String, conv: String?, sender: String) = "$app|${conv ?: sender}"

    @Synchronized
    fun put(key: String, pi: PendingIntent?) {
        if (pi != null) map[key] = pi
    }

    @Synchronized
    fun find(m: Msg): PendingIntent? = map[m.dkey] ?: map[convKey(m.app, m.conv, m.sender)]

    /** 該当のトーク・メールを開く。開けたら true */
    fun open(ctx: Context, m: Msg): Boolean {
        val pi = find(m)
        if (pi != null) {
            try {
                val opts = if (Build.VERSION.SDK_INT >= 34) {
                    @Suppress("DEPRECATION")
                    ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                } else {
                    null
                }
                pi.send(ctx, 0, null, null, null, null, opts)
                return true
            } catch (e: Exception) {
                // 通知のリンクが無効になっている → アプリのトップを開く
            }
        }
        Toast.makeText(ctx, "トークを直接開けないため、アプリを開きます", Toast.LENGTH_SHORT).show()
        openSourceApp(ctx, m.app)
        return false
    }
}
