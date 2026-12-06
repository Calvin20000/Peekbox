package com.example.msginbox

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var db: MessageDb
    private lateinit var adapter: MsgAdapter
    private lateinit var list: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var permissionCard: View

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = MessageDb.get(this)

        emptyView = findViewById(R.id.empty)
        permissionCard = findViewById(R.id.permission_card)
        findViewById<Button>(R.id.btn_grant).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        adapter = MsgAdapter(
            showReason = false,
            onClick = { markRead(it) },
            onLongClick = { openChat(it) },
        )
        list = findViewById(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        db.purgeOld(30)

        // まとめ通知を出すための許可（Android 13以降）
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Updates.changed(this)
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, receiver,
            IntentFilter(Updates.ACTION_UPDATED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        refresh()
    }

    override fun onStop() {
        unregisterReceiver(receiver)
        super.onStop()
    }

    private fun refresh() {
        val granted = NotificationManagerCompat.getEnabledListenerPackages(this)
            .contains(packageName)
        permissionCard.visibility = if (granted) View.GONE else View.VISIBLE

        val items = db.list(MessageDb.NEW)
        adapter.submit(items)
        emptyView.visibility = if (items.isEmpty() && granted) View.VISIBLE else View.GONE
        title = if (items.isEmpty()) getString(R.string.app_name)
        else "${getString(R.string.app_name)}（${items.size}）"
    }

    private fun markRead(msg: Msg) {
        db.setStatus(msg.id, MessageDb.READ)
        Updates.changed(this)
        refresh()
        Snackbar.make(list, "確認済みにしました", Snackbar.LENGTH_LONG)
            .setAction("元に戻す") {
                db.setStatus(msg.id, MessageDb.NEW)
                Updates.changed(this)
                refresh()
            }
            .show()
    }

    /** 長押し：該当のトーク・メールを開く（開くと相手側に既読が付く） */
    private fun openChat(msg: Msg) {
        ChatLinks.open(this, msg)
        db.setStatus(msg.id, MessageDb.READ)
        Updates.changed(this)
        refresh()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_all_read -> {
                AlertDialog.Builder(this)
                    .setMessage("新着をすべて確認済みにしますか？")
                    .setPositiveButton("すべて確認済み") { _, _ ->
                        db.markAllRead()
                        Updates.changed(this)
                        refresh()
                    }
                    .setNegativeButton("キャンセル", null)
                    .show()
            }
            R.id.action_excluded -> startActivity(Intent(this, ExcludedActivity::class.java))
            R.id.action_settings -> startActivity(Intent(this, SettingsActivity::class.java))
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }
}
