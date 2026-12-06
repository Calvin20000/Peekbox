package com.example.msginbox

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

/**
 * LINE / Instagram / Gmail の通知を受け取り、フィルターにかけて保存する。
 * アプリ本体を開かないので、LINEに既読は付かない。
 */
class InboxListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val app = sbn.packageName
        if (app !in FilterEngine.TARGETS) return

        val cfg = Prefs.load(this)
        if (app !in cfg.enabledApps) return

        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return

        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val db = MessageDb.get(this)
        var changed = false

        val style = try {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        } catch (e: Exception) {
            null
        }

        if (style != null && style.messages.isNotEmpty()) {
            // チャット形式の通知：1通ずつ取り出す（過去分の再通知は重複判定で無視）
            val conv = style.conversationTitle?.toString()
            val hasOthers = style.messages.any { it.person != null }
            for (msg in style.messages) {
                val text = msg.text?.toString()?.takeIf { it.isNotBlank() } ?: continue
                if (msg.person == null && hasOthers) continue // 自分が送ったメッセージ
                val sender = msg.person?.name?.toString() ?: title ?: "(不明)"
                val time = if (msg.timestamp > 0) msg.timestamp else sbn.postTime
                val m = Incoming(app, n.channelId, n.category, true, conv, sender, text)
                if (store(db, m, time, cfg, n)) changed = true
            }
        } else {
            // 通常の通知（Gmailは タイトル＝差出人、本文＝件名＋冒頭）
            val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            if (title.isNullOrBlank() && text.isNullOrBlank()) return
            val conv = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            val time = if (n.`when` > 0) n.`when` else sbn.postTime
            val m = Incoming(app, n.channelId, n.category, false, conv, title ?: "(不明)", text ?: "")
            if (store(db, m, time, cfg, n)) changed = true
        }

        if (changed) Updates.changed(this)
    }

    private fun store(
        db: MessageDb, m: Incoming, time: Long, cfg: FilterConfig, n: Notification,
    ): Boolean {
        val key = listOf(m.app, m.conversation ?: "", m.sender, m.text, time.toString())
            .joinToString("\u0001")
        // 長押しでトークを直接開くために、通知のリンクを覚えておく
        ChatLinks.put(key, n.contentIntent)
        ChatLinks.put(ChatLinks.convKey(m.app, m.conversation, m.sender), n.contentIntent)

        val reason = FilterEngine.check(m, cfg)
        return db.insert(key, m, time, reason)
    }
}
