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
    val TARGETS = setOf(LINE, INSTAGRAM)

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

        val names = listOfNotNull(m.sender, m.conversation)

        // 2. 「常に残す」の人は以降の判定をスキップ
        val isFriend = cfg.allow.any { a -> names.any { matches(a, it) } }
        if (isFriend) return null

        // 3. ホワイトリスト方式
        if (cfg.allowOnly) return "「常に残す」にない送信者"

        // 4. 送信者で除外
        cfg.blockSenders.firstOrNull { b -> names.any { matches(b, it) } }
            ?.let { return "除外する送信者: $it" }

        // 5. キーワードで除外
        cfg.keywords.firstOrNull { k -> matches(k, m.text) }
            ?.let { return "除外キーワード: $it" }

        return null
    }

    fun looksLikeMessage(m: Incoming): Boolean {
        if (m.isMessagingStyle) return true
        if (m.category == Notification.CATEGORY_MESSAGE) return true
        val ch = m.channel?.lowercase() ?: ""
        return when (m.app) {
            INSTAGRAM -> ch.contains("direct") || ch.contains("dm") || ch.contains("message")
            LINE -> ch.contains("message") || ch.contains("chat") || ch.contains("talk")
            else -> false
        }
    }
}
