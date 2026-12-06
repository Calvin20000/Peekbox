package com.example.msginbox

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar

/** 宣伝として除外された通知の一覧。誤って除外されたものを新着に戻せる */
class ExcludedActivity : AppCompatActivity() {

    private lateinit var db: MessageDb
    private lateinit var adapter: MsgAdapter
    private lateinit var list: RecyclerView
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_excluded)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        db = MessageDb.get(this)
        emptyView = findViewById(R.id.empty)

        adapter = MsgAdapter(
            showReason = true,
            onClick = { showActions(it) },
            onLongClick = { showActions(it) },
        )
        list = findViewById(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        refresh()
    }

    private fun refresh() {
        val items = db.list(MessageDb.EXCLUDED)
        adapter.submit(items)
        emptyView.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showActions(m: Msg) {
        val options = arrayOf(
            "新着に戻す",
            "新着に戻して「${m.sender}」を常に残す",
        )
        AlertDialog.Builder(this)
            .setTitle(m.sender)
            .setItems(options) { _, which ->
                db.setStatus(m.id, MessageDb.NEW)
                if (which == 1) Prefs.addAllow(this, m.sender)
                Updates.changed(this)
                refresh()
                val msg = if (which == 1) "新着に戻し、「常に残す」に追加しました" else "新着に戻しました"
                Snackbar.make(list, msg, Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.excluded, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_clear) {
            AlertDialog.Builder(this)
                .setMessage("除外ログをすべて消去しますか？")
                .setPositiveButton("消去") { _, _ ->
                    db.clearExcluded()
                    refresh()
                }
                .setNegativeButton("キャンセル", null)
                .show()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
