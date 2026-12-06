package com.example.msginbox

import android.content.Context
import android.content.Intent

/** 新着が変わったときに、画面・ウィジェット・まとめ通知をまとめて更新する */
object Updates {
    const val ACTION_UPDATED = "com.example.msginbox.UPDATED"

    fun changed(ctx: Context) {
        ctx.sendBroadcast(Intent(ACTION_UPDATED).setPackage(ctx.packageName))
        PeekWidget.updateAll(ctx)
        SummaryNotifier.update(ctx)
    }

    fun firstLine(s: String, max: Int = 60): String =
        s.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(max) ?: ""
}
