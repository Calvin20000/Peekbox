package com.example.msginbox

import android.app.Notification

/** 通知から取り出した1件分のメッセージ */
data class Incoming(
    val app: String,
    val channel: String?,
    val category: String?,
    val isMessagingStyle: Boolean,
    val conversation: String?,
    val sender: String,
    val text: String,
)

object FilterEngine {
    const val LINE = "jp.naver.line.android"
    const val INSTAGRAM = "com.instagram.android"
    const val GMAIL = "com.google.android.gm"
    val TARGETS = setOf(LINE, INSTAGRAM, GMAIL)

    fun label(app: String) = when (app) {
        LINE -> "LINE"
        INSTAGRAM -> "Instagram"
        GMAIL -> "Gmail"
        else -> app
    }

    fun color(app: String) = when (app) {
        LINE -> "#06C755"
        INSTAGRAM -> "#E1306C"
        GMAIL -> "#EA4335"
        else -> "#757575"
    }

    /** 「=名前」は完全一致、それ以外は部分一致（大文字小文字は区別しない） */
    fun matches(entry: String, value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        val e = entry.trim()
        if (e.isEmpty()) return false
        return if (e.startsWith("=")) {
            value.trim().equals(e.substring(1).trim(), ignoreCase = true)
        } else {
            value.contains(e, ignoreCase = true)
        }
    }

    /** 残すなら null、除外するならその理由を返す */
    fun check(m: Incoming, cfg: FilterConfig): String? {
        // 1. 通知の種類：メッセージ以外（おすすめ・いいね・VOOM等）を除外
        if (cfg.strictType && !looksLikeMessage(m)) return "メッセージ以外の通知"

        // 通知の補足欄に入るアプリ名（「LINE」など）は送信者として扱わない
        val conv = m.conversation?.takeUnless { isAppName(it) }
        val names = listOfNotNull(m.sender, conv)

        // 2. 「常に残す」の人は以降の判定をスキップ（送信者名・グループ名で判定）
        val isFriend = cfg.allow.any { a -> names.any { matches(a, it) } }
        if (isFriend) return null

        // 3. ホワイトリスト方式
        if (cfg.allowOnly) return "「常に残す」にない送信者"

        // 4. 送信者で除外（送信者名だけで判定）
        cfg.blockSenders.firstOrNull { b -> matches(b, m.sender) }
            ?.let { return "除外する送信者: $it" }

        // 5. キーワードで除外（本文。Gmailは件名も本文に含まれる）
        cfg.keywords.firstOrNull { k -> matches(k, m.text) }
            ?.let { return "除外キーワード: $it" }

        return null
    }

    private fun isAppName(s: String): Boolean {
        val t = s.trim()
        return t.equals("LINE", ignoreCase = true) ||
            t.equals("Instagram", ignoreCase = true) ||
            t.equals("Gmail", ignoreCase = true)
    }

    fun looksLikeMessage(m: Incoming): Boolean {
        if (m.app == GMAIL) return true // Gmailの通知はメールの着信のみ
        if (m.isMessagingStyle) return true
        if (m.category == Notification.CATEGORY_MESSAGE) return true
        if (m.category == Notification.CATEGORY_EMAIL) return true
        val ch = m.channel?.lowercase() ?: ""
        return when (m.app) {
            INSTAGRAM -> ch.contains("direct") || ch.contains("dm") || ch.contains("message")
            LINE -> ch.contains("message") || ch.contains("chat") || ch.contains("talk")
            else -> false
        }
    }
}
