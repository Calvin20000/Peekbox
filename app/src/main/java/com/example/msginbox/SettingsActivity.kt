package com.example.msginbox

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    private lateinit var strict: MaterialSwitch
    private lateinit var allowOnly: MaterialSwitch
    private lateinit var allow: EditText
    private lateinit var block: EditText
    private lateinit var keywords: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        strict = findViewById(R.id.sw_strict)
        allowOnly = findViewById(R.id.sw_allow_only)
        allow = findViewById(R.id.et_allow)
        block = findViewById(R.id.et_block)
        keywords = findViewById(R.id.et_keywords)

        strict.isChecked = Prefs.strict(this)
        allowOnly.isChecked = Prefs.allowOnly(this)
        allow.setText(Prefs.allowText(this))
        block.setText(Prefs.blockText(this))
        keywords.setText(Prefs.keywordText(this))

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            Prefs.save(
                this, strict.isChecked, allowOnly.isChecked,
                allow.text.toString(), block.text.toString(), keywords.text.toString(),
            )
            Toast.makeText(this, "保存しました（これから届く通知に適用）", Toast.LENGTH_SHORT).show()
            finish()
        }

        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("除外する送信者とキーワードを初期値に戻しますか？\n（「常に残す」はそのままです）")
                .setPositiveButton("初期値に戻す") { _, _ ->
                    block.setText(Prefs.DEFAULT_BLOCK)
                    keywords.setText(Prefs.DEFAULT_KEYWORDS)
                }
                .setNegativeButton("キャンセル", null)
                .show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
