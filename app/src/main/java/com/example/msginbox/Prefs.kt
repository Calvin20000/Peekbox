package com.example.msginbox

import android.content.Context

data class FilterConfig(
    val strictType: Boolean,
    val allowOnly: Boolean,
    val allow: List<String>,
    val blockSenders: List<String>,
    val keywords: List<String>,
)

object Prefs {
    private const val NAME = "filters"
    private const val K_STRICT = "strict_type"
    private const val K_ALLOW_ONLY = "allow_only"
    private const val K_ALLOW = "allow_list"
    private const val K_BLOCK = "block_senders"
    private const val K_KEYWORDS = "block_keywords"

    val DEFAULT_BLOCK = listOf(
        "=LINE",
        "LINEポイント", "LINEショッピング", "LINE NEWS", "LINEニュース",
        "LINEギフト", "LINEクーポン", "LINEスタンプ", "LINEマンガ",
        "LINE MUSIC", "LINEトラベル", "LINEチラシ", "LINEヤフー",
        "Yahoo!ショッピング", "LINE公式",
    ).joinToString("\n")

    val DEFAULT_KEYWORDS = listOf(
        "クーポン", "セール", "キャンペーン", "プレゼント", "抽選",
        "割引", "%OFF", "％OFF", "お得", "期間限定", "新商品",
        "ポイント還元", "ご来店", "配信停止", "【PR】", "[PR]", "［PR］",
    ).joinToString("\n")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    private fun lines(s: String?): List<String> =
        (s ?: "").split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    fun loadRaw(ctx: Context): Map<String, String> {
        val p = prefs(ctx)
        return mapOf(
            K_ALLOW to (p.getString(K_ALLOW, "") ?: ""),
            K_BLOCK to (p.getString(K_BLOCK, DEFAULT_BLOCK) ?: DEFAULT_BLOCK),
            K_KEYWORDS to (p.getString(K_KEYWORDS, DEFAULT_KEYWORDS) ?: DEFAULT_KEYWORDS),
        )
    }

    fun load(ctx: Context): FilterConfig {
        val p = prefs(ctx)
        val raw = loadRaw(ctx)
        return FilterConfig(
            strictType = p.getBoolean(K_STRICT, true),
            allowOnly = p.getBoolean(K_ALLOW_ONLY, false),
            allow = lines(raw[K_ALLOW]),
            blockSenders = lines(raw[K_BLOCK]),
            keywords = lines(raw[K_KEYWORDS]),
        )
    }

    fun strict(ctx: Context) = prefs(ctx).getBoolean(K_STRICT, true)
    fun allowOnly(ctx: Context) = prefs(ctx).getBoolean(K_ALLOW_ONLY, false)
    fun allowText(ctx: Context) = loadRaw(ctx)[K_ALLOW] ?: ""
    fun blockText(ctx: Context) = loadRaw(ctx)[K_BLOCK] ?: ""
    fun keywordText(ctx: Context) = loadRaw(ctx)[K_KEYWORDS] ?: ""

    fun save(
        ctx: Context, strict: Boolean, allowOnly: Boolean,
        allow: String, block: String, keywords: String,
    ) {
        prefs(ctx).edit()
            .putBoolean(K_STRICT, strict)
            .putBoolean(K_ALLOW_ONLY, allowOnly)
            .putString(K_ALLOW, allow.trim())
            .putString(K_BLOCK, block.trim())
            .putString(K_KEYWORDS, keywords.trim())
            .apply()
    }

    /** 「常に残す」に1人追加（重複は追加しない） */
    fun addAllow(ctx: Context, name: String) {
        val current = lines(allowText(ctx))
        if (current.any { it.equals(name, ignoreCase = true) || it.equals("=$name", true) }) return
        val updated = (current + "=$name").joinToString("\n")
        prefs(ctx).edit().putString(K_ALLOW, updated).apply()
    }
}
