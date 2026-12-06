package com.example.msginbox

import android.content.Context
import android.widget.Toast

/** LINE / Instagram アプリを開く（トーク画面ではなくアプリのトップが開く） */
fun openSourceApp(ctx: Context, pkg: String) {
    val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
    if (intent != null) {
        ctx.startActivity(intent)
    } else {
        Toast.makeText(ctx, "アプリが見つかりません", Toast.LENGTH_SHORT).show()
    }
}
