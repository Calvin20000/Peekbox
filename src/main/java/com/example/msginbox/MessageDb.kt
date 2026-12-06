package com.example.msginbox

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Msg(
    val id: Long,
    val dkey: String,
    val app: String,
    val conv: String?,
    val sender: String,
    val body: String,
    val time: Long,
    val status: Int,
    val reason: String?,
    val channel: String?,
)

class MessageDb private constructor(ctx: Context) :
    SQLiteOpenHelper(ctx, "inbox.db", null, 1) {

    companion object {
        const val NEW = 0
        const val READ = 1
        const val EXCLUDED = 2

        @Volatile private var inst: MessageDb? = null
        fun get(ctx: Context): MessageDb =
            inst ?: synchronized(this) {
                inst ?: MessageDb(ctx.applicationContext).also { inst = it }
            }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE msg(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                dkey TEXT NOT NULL UNIQUE,
                app TEXT NOT NULL,
                conv TEXT,
                sender TEXT NOT NULL,
                body TEXT NOT NULL,
                time INTEGER NOT NULL,
                status INTEGER NOT NULL,
                reason TEXT,
                channel TEXT
            )"""
        )
        db.execSQL("CREATE INDEX idx_status_time ON msg(status, time)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    /** 新規なら true。同じメッセージ（再通知）は無視して false */
    fun insert(key: String, m: Incoming, time: Long, reason: String?): Boolean {
        val cv = ContentValues().apply {
            put("dkey", key)
            put("app", m.app)
            put("conv", m.conversation)
            put("sender", m.sender)
            put("body", m.text)
            put("time", time)
            put("status", if (reason == null) NEW else EXCLUDED)
            put("reason", reason)
            put("channel", m.channel)
        }
        return writableDatabase.insertWithOnConflict(
            "msg", null, cv, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    fun list(status: Int, limit: Int = 500): List<Msg> {
        val out = mutableListOf<Msg>()
        readableDatabase.rawQuery(
            "SELECT id, dkey, app, conv, sender, body, time, status, reason, channel " +
                "FROM msg WHERE status = ? ORDER BY time DESC LIMIT $limit",
            arrayOf(status.toString())
        ).use { c ->
            while (c.moveToNext()) {
                out += Msg(
                    id = c.getLong(0),
                    dkey = c.getString(1),
                    app = c.getString(2),
                    conv = if (c.isNull(3)) null else c.getString(3),
                    sender = c.getString(4),
                    body = c.getString(5),
                    time = c.getLong(6),
                    status = c.getInt(7),
                    reason = if (c.isNull(8)) null else c.getString(8),
                    channel = if (c.isNull(9)) null else c.getString(9),
                )
            }
        }
        return out
    }

    fun countNew(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM msg WHERE status = $NEW", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    fun setStatus(id: Long, status: Int) {
        writableDatabase.execSQL(
            "UPDATE msg SET status = ? WHERE id = ?", arrayOf<Any>(status, id)
        )
    }

    fun markAllRead() {
        writableDatabase.execSQL("UPDATE msg SET status = $READ WHERE status = $NEW")
    }

    fun clearExcluded() {
        writableDatabase.execSQL("DELETE FROM msg WHERE status = $EXCLUDED")
    }

    /** 確認済み・除外済みで古いものを削除（新着は消さない） */
    fun purgeOld(days: Int) {
        val limit = System.currentTimeMillis() - days * 24L * 60 * 60 * 1000
        writableDatabase.execSQL(
            "DELETE FROM msg WHERE status != $NEW AND time < ?", arrayOf<Any>(limit)
        )
    }
}
