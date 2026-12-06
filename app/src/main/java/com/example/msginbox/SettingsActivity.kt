package com.example.msginbox

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    private lateinit var appLine: MaterialSwitch
    private lateinit var appInsta: MaterialSwitch
    private lateinit var appGmail: MaterialSwitch
    private lateinit var summary: MaterialSwitch
    private lateinit var strict: MaterialSwitch
    private lateinit var allowOnly: MaterialSwitch
    private lateinit var allow: EditText
    private lateinit var block: EditText
    private lateinit var keywords: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        appLine = findViewById(R.id.sw_app_line)
        appInsta = findViewById(R.id.sw_app_insta)
        appGmail = findViewById(R.id.sw_app_gmail)
        summary = findViewById(R.id.sw_summary)
        strict = findViewById(R.id.sw_strict)
        allowOnly = findViewById(R.id.sw_allow_only)
        allow = findViewById(R.id.et_allow)
        block = findViewById(R.id.et_block)
        keywords = findViewById(R.id.et_keywords)

        appLine.isChecked = Prefs.appEnabled(this, FilterEngine.LINE)
        appInsta.isChecked = Prefs.appEnabled(this, FilterEngine.INSTAGRAM)
        appGmail.isChecked = Prefs.appEnabled(this, FilterEngine.GMAIL)
        summary.isChecked = Prefs.summary(this)
        strict.isChecked = Prefs.strict(this)
        allowOnly.isChecked = Prefs.allowOnly(this)
        allow.setText(Prefs.allowText(this))
        block.setText(Prefs.blockText(this))
        keywords.setText(Prefs.keywordText(this))

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            Prefs.save(
                this,
                apps = mapOf(
                    FilterEngine.LINE to appLine.isChecked,
                    FilterEngine.INSTAGRAM to appInsta.isChecked,
                    FilterEngine.GMAIL to appGmail.isChecked,
                ),
                summary = summary.isChecked,
                strict = strict.isChecked,
                allowOnly = allowOnly.isChecked,
                allow = allow.text.toString(),
                block = block.text.toString(),
                keywords = keywords.text.toString(),
            )
            Updates.changed(this)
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
